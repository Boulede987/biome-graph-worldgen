"""Generate the mod's relief datapack files from vanilla 1.21.1 worldgen JSON.

Each relief is a self-contained density: vanilla's overworld final density (caves removed) with its
continentalness, erosion and ridges inputs remapped into the relief's ranges. Writes, under
mod/src/main/resources/data:
- biomegraphworldgen/worldgen/density_function/relief/<name>.json and relief/<name>/...: the relief
  and its own copies of the vanilla functions that read its remapped inputs;
- biomegraphworldgen/worldgen/density_function/vanilla/... and worldgen/noise/vanilla/...: frozen
  copies of the vanilla functions and noises the reliefs share, so another pack changing vanilla's
  own does not change a relief;
- relief/flat.json and relief/flat_ocean.json;
- minecraft/worldgen/noise_settings/overworld.json: vanilla's, with the interpolated relief blend as
  density and the noise range raised for stretched peaks;
- minecraft/dimension_type/overworld.json: vanilla's, with the build height raised.

Usage: python tools/generate_relief_data.py <vanilla client jar holding data/minecraft/worldgen>
The NeoForge build provides one at mod/build/jars/extra/client/1.21.1/client-extra.jar.
"""

import json
import sys
import zipfile
from dataclasses import dataclass
from pathlib import Path

REPO = Path(__file__).resolve().parent.parent
DATA = REPO / "mod" / "src" / "main" / "resources" / "data"
OWN_WORLDGEN = DATA / "biomegraphworldgen" / "worldgen"
NOISE_SETTINGS = DATA / "minecraft" / "worldgen" / "noise_settings" / "overworld.json"
DIMENSION_TYPE = DATA / "minecraft" / "dimension_type" / "overworld.json"
VANILLA_WORLDGEN = "data/minecraft/worldgen/"
VANILLA_NAMESPACE = "minecraft:"
OWN_NAMESPACE = "biomegraphworldgen:"
SHARED_FOLDER = "vanilla"
RELIEF_TYPE = "biomegraphworldgen:relief"
BLEND_TYPE = "biomegraphworldgen:relief_blend"
INPUTS = {"continents": "overworld/continents", "erosion": "overworld/erosion", "ridges": "overworld/ridges"}
CAVE_CHOICE_INPUT = "overworld/sloped_cheese"
# Vanilla's sharp summits: a relief without them keeps only the rolling form below.
JAGGEDNESS = "overworld/jaggedness"
# Types whose "argument" names a noise, not a density function.
SHIFT_TYPES = {"minecraft:shift_a", "minecraft:shift_b", "minecraft:shift"}
BLEND_BLOCKS = 24
# Mountains meeting each other mix their finished terrain; a wider blend softens the step.
MOUNTAIN_BLEND_BLOCKS = 64
PEAKS_RISE_BLOCKS = 96
SLOPES_RISE_BLOCKS = 64
PLATEAU_RISE_BLOCKS = 64
# Vertical stretch about the base height: peaks taller than vanilla's; slopes keep vanilla's height,
# about half the stretched peaks above sea level.
PEAKS_HEIGHT_SCALE = 1.8
SLOPES_HEIGHT_SCALE = 1.0
# Base heights: where a rising neighbour starts from. Plains rolls around y 66 in vanilla.
PLAINS_BASE_HEIGHT = 66
FLAT_BASE_HEIGHT = 63
FLAT_OCEAN_BASE_HEIGHT = 50
# A rising relief is never risen from; its base height is only the pivot of its height scale.
RISING_BASE_HEIGHT = 63
# y where the gradient crosses 0: land surface at y 63, ocean floor at y 50.
FLAT_LAND_TOP_Y = 191
FLAT_OCEAN_TOP_Y = 165
GRADIENT_BOTTOM_Y = -64
GRADIENT_BOTTOM_DENSITY = 1.0
GRADIENT_TOP_DENSITY = -1.0
# Vanilla puts the preliminary surface, above which surface blocks are laid, at the highest y where
# initial_density_without_jaggedness passes 0.390625. A relief's own density levels off near 0.3 under
# some plains and never passes it, leaving whole chunks bare stone; doubled, it passes where the
# terrain density reaches 0.195, a few blocks under the surface.
PRELIMINARY_SURFACE_GAIN = 2.0
# Build height y -64 to 1023: room for builds on high mountains and floating islands, short of the
# 2032 other mods use, to keep worlds small.
BUILD_HEIGHT = 1088
# Terrain noise only up to y 447: every block of noise range costs every chunk, flat ones included.
# Vanilla's top slide ends a relief's own terrain at y 256, so peaks stretched 1.8 about y 63 stop
# near y 410.
NOISE_HEIGHT = 512


@dataclass(frozen=True)
class Relief:
    """Each input held in a range (low, high) of vanilla's field."""

    name: str
    inputs: dict[str, tuple[float, float]]
    blend_blocks: int
    base_height: int
    rise_blocks: int = 0
    height_scale: float = 1.0
    jagged: bool = True


# Ranges from vanilla OverworldBiomeBuilder. Plains: inland, erosion indices 3 to 4, a mid-weirdness
# slice. Peaks: far inland, erosion indices 0 to 1, ridges over one side of weirdness (valley, low,
# mid, high, peak), so summits alternate with valleys; held from the mid slice up, the summits
# plateaued at the build height. Slopes: mid inland, erosion indices 1 to 2, the same ridges, without
# the sharp summits. Plateau: far inland, erosion index 2, the mid and high slices, where
# vanilla places meadows. Crag highlands: mid to far inland, erosion and weirdness held high, a steep
# even massif kept as a fantasy relief no shipped biome uses.
RELIEFS = [
    Relief("plains", {"continents": (-0.11, 0.3), "erosion": (-0.2225, 0.45), "ridges": (0.3, 0.4)}, BLEND_BLOCKS, PLAINS_BASE_HEIGHT),
    Relief("peaks", {"continents": (0.3, 1.0), "erosion": (-1.0, -0.375), "ridges": (0.0, 1.0)}, MOUNTAIN_BLEND_BLOCKS, RISING_BASE_HEIGHT, PEAKS_RISE_BLOCKS, PEAKS_HEIGHT_SCALE),
    Relief("slopes", {"continents": (0.03, 0.55), "erosion": (-0.78, -0.2225), "ridges": (0.0, 1.0)}, MOUNTAIN_BLEND_BLOCKS, RISING_BASE_HEIGHT, SLOPES_RISE_BLOCKS, SLOPES_HEIGHT_SCALE, jagged=False),
    Relief("plateau", {"continents": (0.3, 1.0), "erosion": (-0.375, -0.2225), "ridges": (0.2667, 0.5667)}, MOUNTAIN_BLEND_BLOCKS, RISING_BASE_HEIGHT, PLATEAU_RISE_BLOCKS, jagged=False),
    Relief("crag_highlands", {"continents": (0.03, 1.0), "erosion": (-1.0, -0.375), "ridges": (0.4, 0.9333)}, MOUNTAIN_BLEND_BLOCKS, RISING_BASE_HEIGHT, PEAKS_RISE_BLOCKS),
]


class Vanilla:
    """Vanilla's density functions and noises by path, and the shared copies made of them."""

    def __init__(self, jar):
        self.jar = jar
        self.density_paths = self.paths("density_function/")
        self.noise_paths = self.paths("noise/")
        self.reads_inputs = {}
        self.shared_density = {}
        self.shared_noise = {}

    def paths(self, folder):
        prefix = VANILLA_WORLDGEN + folder
        return {name[len(prefix):-len(".json")] for name in self.jar.namelist() if name.startswith(prefix) and name.endswith(".json")}

    def read(self, name):
        return json.loads(self.jar.read(VANILLA_WORLDGEN + name).decode("utf-8"))

    def density(self, path):
        return self.read("density_function/" + path + ".json")

    def depends_on_inputs(self, path):
        """Whether the vanilla function reads continentalness, erosion or ridges, directly or through others."""
        if path in INPUTS.values():
            return True
        if path not in self.reads_inputs:
            self.reads_inputs[path] = False
            self.reads_inputs[path] = any(self.depends_on_inputs(named) for named in named_densities(self.density(path), self.density_paths))
        return self.reads_inputs[path]

    def shared_copy(self, path):
        if path not in self.shared_density:
            self.shared_density[path] = None
            self.shared_density[path] = ReliefCopy(self, None).rewritten(self.density(path))
        return OWN_NAMESPACE + SHARED_FOLDER + "/" + path

    def shared_noise_copy(self, path):
        if path not in self.noise_paths:
            raise ValueError("noise " + path + " is not in the vanilla jar")
        self.shared_noise.setdefault(path, self.read("noise/" + path + ".json"))
        return OWN_NAMESPACE + SHARED_FOLDER + "/" + path


def names_noise(parent, key):
    return key == "noise" or (parent.get("type") in SHIFT_TYPES and key == "argument")


def named_densities(node, density_paths):
    """The vanilla density function paths a node names, noises excluded."""
    if isinstance(node, dict):
        for key, value in node.items():
            if isinstance(value, str):
                path = value.removeprefix(VANILLA_NAMESPACE)
                if key != "type" and not names_noise(node, key) and path in density_paths:
                    yield path
            else:
                yield from named_densities(value, density_paths)
    elif isinstance(node, list):
        for value in node:
            if isinstance(value, str) and value.removeprefix(VANILLA_NAMESPACE) in density_paths:
                yield value.removeprefix(VANILLA_NAMESPACE)
            else:
                yield from named_densities(value, density_paths)


class ReliefCopy:
    """One relief's own copies of the vanilla functions that read its inputs; everything else is shared."""

    def __init__(self, vanilla, relief):
        self.vanilla = vanilla
        self.relief = relief
        self.own = {}

    def rewritten(self, node):
        if isinstance(node, dict):
            return {key: self.rewritten_value(node, key, value) for key, value in node.items()}
        if isinstance(node, list):
            return [self.rewritten_name(value) if isinstance(value, str) else self.rewritten(value) for value in node]
        return self.rewritten_name(node) if isinstance(node, str) else node

    def rewritten_value(self, parent, key, value):
        if not isinstance(value, str):
            return self.rewritten(value)
        if key == "type":
            return value
        if names_noise(parent, key):
            return self.vanilla.shared_noise_copy(value.removeprefix(VANILLA_NAMESPACE))
        return self.rewritten_name(value)

    def rewritten_name(self, name):
        path = name.removeprefix(VANILLA_NAMESPACE)
        if path not in self.vanilla.density_paths:
            if name.startswith(VANILLA_NAMESPACE):
                raise ValueError("vanilla density function " + name + " is not in the jar")
            return name
        if self.relief is not None and self.vanilla.depends_on_inputs(path):
            return self.own_copy(path)
        return self.vanilla.shared_copy(path)

    def own_copy(self, path):
        if path not in self.own:
            self.own[path] = None
            self.own[path] = self.own_content(path)
        return OWN_NAMESPACE + "relief/" + self.relief.name + "/" + path

    def own_content(self, path):
        if path in INPUTS.values():
            return self.input_field(path)
        if path == JAGGEDNESS and not self.relief.jagged:
            return {"type": "minecraft:constant", "argument": 0.0}
        return self.rewritten(self.vanilla.density(path))

    def input_field(self, path):
        name = next(input_name for input_name, input_path in INPUTS.items() if input_path == path)
        low, high = self.relief.inputs[name]
        return {"type": "minecraft:add", "argument1": (low + high) / 2,
                "argument2": {"type": "minecraft:mul", "argument1": (high - low) / 2, "argument2": self.vanilla.shared_copy(path)}}


def without_caves(node):
    if isinstance(node, dict):
        if node.get("type") == "minecraft:range_choice" and node.get("input", "").removeprefix(VANILLA_NAMESPACE) == CAVE_CHOICE_INPUT:
            return VANILLA_NAMESPACE + CAVE_CHOICE_INPUT
        return {key: without_caves(value) for key, value in node.items()}
    if isinstance(node, list):
        return [without_caves(value) for value in node]
    return node


def terrain_density(settings):
    final = settings["noise_router"]["final_density"]
    if final["type"] != "minecraft:min":
        raise ValueError("vanilla final_density is " + final["type"] + ", expected the noodle-cave min")
    density = without_caves(final["argument1"])
    if "caves" in json.dumps(density):
        raise ValueError("a cave reference is left in the terrain density")
    return density


def relief_file(density, blend_blocks, base_height, rise_blocks=0, height_scale=1.0):
    content = {"type": RELIEF_TYPE, "blend_blocks": blend_blocks, "base_height": base_height}
    if rise_blocks > 0:
        content["rise_blocks"] = rise_blocks
    if height_scale != 1.0:
        content["height_scale"] = height_scale
    content["density"] = density
    return content


def flat_relief(top_y, base_height):
    gradient = {"type": "minecraft:y_clamped_gradient", "from_y": GRADIENT_BOTTOM_Y, "to_y": top_y,
                "from_value": GRADIENT_BOTTOM_DENSITY, "to_value": GRADIENT_TOP_DENSITY}
    return relief_file(gradient, BLEND_BLOCKS, base_height)


def relief_noise_settings(settings):
    """Interpolated, so cell corners are computed once each; a rising relief samples its density at a squashed height there."""
    changed = json.loads(json.dumps(settings))
    blend = {"type": "minecraft:interpolated", "argument": {"type": BLEND_TYPE}}
    changed["noise_router"]["final_density"] = blend
    changed["noise_router"]["initial_density_without_jaggedness"] = {"type": "minecraft:mul", "argument1": PRELIMINARY_SURFACE_GAIN, "argument2": blend}
    changed["aquifers_enabled"] = False
    changed["noise"]["height"] = NOISE_HEIGHT
    return changed


def raised_dimension_type(dimension_type):
    changed = dict(dimension_type)
    changed["height"] = BUILD_HEIGHT
    changed["logical_height"] = BUILD_HEIGHT
    return changed


class Output:
    """The files written; generated folders keep only those, so a dropped relief leaves nothing behind."""

    def __init__(self):
        self.written = set()

    def write(self, path, content):
        path.parent.mkdir(parents=True, exist_ok=True)
        with open(path, "w", encoding="utf-8", newline="\n") as file:
            json.dump(content, file, indent=2)
            file.write("\n")
        self.written.add(path.resolve())

    def remove_stale(self, folder):
        for stale in [path for path in folder.rglob("*.json") if path.resolve() not in self.written]:
            stale.unlink()
            print("removed stale " + stale.relative_to(REPO).as_posix())


def own_copies(vanilla, relief, terrain):
    """The relief's density and its own copies, checked to have lost vanilla's summits when asked."""
    copy = ReliefCopy(vanilla, relief)
    density = copy.rewritten(terrain)
    if not relief.jagged and JAGGEDNESS not in copy.own:
        raise ValueError("relief " + relief.name + " is to lose its summits, but " + JAGGEDNESS + " does not read its inputs, so it was not copied")
    return density, copy.own


def main(jar_path):
    relief_folder = OWN_WORLDGEN / "density_function" / "relief"
    shared_density_folder = OWN_WORLDGEN / "density_function" / SHARED_FOLDER
    shared_noise_folder = OWN_WORLDGEN / "noise" / SHARED_FOLDER
    output = Output()
    with zipfile.ZipFile(jar_path) as jar:
        vanilla = Vanilla(jar)
        settings = vanilla.read("noise_settings/overworld.json")
        dimension_type = json.loads(jar.read("data/minecraft/dimension_type/overworld.json").decode("utf-8"))
        terrain = terrain_density(settings)
        for relief in RELIEFS:
            density, own = own_copies(vanilla, relief, terrain)
            output.write(relief_folder / (relief.name + ".json"), relief_file(density, relief.blend_blocks, relief.base_height, relief.rise_blocks, relief.height_scale))
            for path, content in own.items():
                output.write(relief_folder / relief.name / (path + ".json"), content)
    for path, content in vanilla.shared_density.items():
        output.write(shared_density_folder / (path + ".json"), content)
    for path, content in vanilla.shared_noise.items():
        output.write(shared_noise_folder / (path + ".json"), content)
    output.write(relief_folder / "flat.json", flat_relief(FLAT_LAND_TOP_Y, FLAT_BASE_HEIGHT))
    output.write(relief_folder / "flat_ocean.json", flat_relief(FLAT_OCEAN_TOP_Y, FLAT_OCEAN_BASE_HEIGHT))
    output.write(NOISE_SETTINGS, relief_noise_settings(settings))
    output.write(DIMENSION_TYPE, raised_dimension_type(dimension_type))
    for folder in (relief_folder, shared_density_folder, shared_noise_folder):
        output.remove_stale(folder)


if __name__ == "__main__":
    if len(sys.argv) != 2:
        sys.exit("usage: python tools/generate_relief_data.py <vanilla client jar>")
    main(sys.argv[1])
