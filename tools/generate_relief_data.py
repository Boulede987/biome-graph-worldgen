"""Generate the mod's relief datapack files from vanilla 1.21.1 worldgen JSON.

Writes, under mod/src/main/resources/data:
- biomegraphworldgen/worldgen/density_function/relief/plains.json and relief/plains/*: vanilla's
  overworld final density with its climate fields remapped into the ranges vanilla places plains in,
  caves removed;
- relief/flat.json and relief/flat_ocean.json;
- minecraft/worldgen/noise_settings/overworld.json: vanilla's, with the relief blend as density.

Usage: python tools/generate_relief_data.py <vanilla client jar holding data/minecraft/worldgen>
The NeoForge build provides one at mod/build/jars/extra/client/1.21.1/client-extra.jar.
"""

import json
import sys
import zipfile
from pathlib import Path

REPO = Path(__file__).resolve().parent.parent
DATA = REPO / "mod" / "src" / "main" / "resources" / "data"
RELIEF_FOLDER = DATA / "biomegraphworldgen" / "worldgen" / "density_function" / "relief"
NOISE_SETTINGS = DATA / "minecraft" / "worldgen" / "noise_settings" / "overworld.json"
VANILLA_DENSITY = "data/minecraft/worldgen/density_function/overworld/"
VANILLA_NOISE_SETTINGS = "data/minecraft/worldgen/noise_settings/overworld.json"
VANILLA_PREFIX = "minecraft:overworld/"
PLAINS_PREFIX = "biomegraphworldgen:relief/plains/"
RELIEF_TYPE = "biomegraphworldgen:relief"
BLEND_TYPE = "biomegraphworldgen:relief_blend"
BLEND_BLOCKS = 24

# Vanilla OverworldBiomeBuilder places plains at inland continentalness and erosion indices 3 to 4;
# the ridges slice is chosen, mid-weirdness.
PLAINS_RANGES = {
    "continents": (-0.11, 0.3),
    "erosion": (-0.2225, 0.45),
    "ridges": (0.3, 0.4),
}
# Functions that read the remapped climate fields, so plains needs its own copy of each.
PLAINS_CHAIN = ["offset", "factor", "jaggedness", "depth", "sloped_cheese", "ridges_folded"]

# y where the gradient crosses 0: land surface at y 63, ocean floor at y 50.
FLAT_LAND_TOP_Y = 191
FLAT_OCEAN_TOP_Y = 165
GRADIENT_BOTTOM_Y = -64


def remapped_field(name, low, high):
    """Vanilla's field, from [-1, 1] squeezed into [low, high]."""
    return {
        "type": "minecraft:add",
        "argument1": (low + high) / 2,
        "argument2": {"type": "minecraft:mul", "argument1": (high - low) / 2, "argument2": VANILLA_PREFIX + name},
    }


def to_plains_references(node):
    if isinstance(node, str):
        name = node.removeprefix(VANILLA_PREFIX)
        return PLAINS_PREFIX + name if node.startswith(VANILLA_PREFIX) and (name in PLAINS_RANGES or name in PLAINS_CHAIN) else node
    if isinstance(node, dict):
        return {key: to_plains_references(value) for key, value in node.items()}
    if isinstance(node, list):
        return [to_plains_references(value) for value in node]
    return node


def without_caves(node):
    """The cave range choice gives way to plain sloped cheese."""
    if isinstance(node, dict):
        if node.get("type") == "minecraft:range_choice" and node.get("input") == VANILLA_PREFIX + "sloped_cheese":
            return PLAINS_PREFIX + "sloped_cheese"
        return {key: without_caves(value) for key, value in node.items()}
    if isinstance(node, list):
        return [without_caves(value) for value in node]
    return node


def plains_density(vanilla_settings):
    final = vanilla_settings["noise_router"]["final_density"]
    if final["type"] != "minecraft:min":
        raise ValueError("vanilla final_density is " + final["type"] + ", expected the noodle-cave min")
    density = without_caves(final["argument1"])
    if "caves" in json.dumps(density):
        raise ValueError("a cave reference is left in the plains density")
    return density


def flat_relief(top_y):
    gradient = {"type": "minecraft:y_clamped_gradient", "from_y": GRADIENT_BOTTOM_Y, "to_y": top_y, "from_value": 1.0, "to_value": -1.0}
    return {"type": RELIEF_TYPE, "blend_blocks": BLEND_BLOCKS, "density": gradient}


def relief_noise_settings(vanilla_settings):
    settings = json.loads(json.dumps(vanilla_settings))
    blend = {"type": BLEND_TYPE}
    settings["noise_router"]["final_density"] = blend
    settings["noise_router"]["initial_density_without_jaggedness"] = blend
    settings["aquifers_enabled"] = False
    return settings


def write(path, content):
    path.parent.mkdir(parents=True, exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as file:
        json.dump(content, file, indent=2)
        file.write("\n")


def read_json(jar, name):
    return json.loads(jar.read(name).decode("utf-8"))


def main(jar_path):
    with zipfile.ZipFile(jar_path) as jar:
        vanilla_settings = read_json(jar, VANILLA_NOISE_SETTINGS)
        for name, (low, high) in PLAINS_RANGES.items():
            write(RELIEF_FOLDER / "plains" / (name + ".json"), remapped_field(name, low, high))
        for name in PLAINS_CHAIN:
            write(RELIEF_FOLDER / "plains" / (name + ".json"), to_plains_references(read_json(jar, VANILLA_DENSITY + name + ".json")))
    write(RELIEF_FOLDER / "plains.json", {"type": RELIEF_TYPE, "blend_blocks": BLEND_BLOCKS, "density": plains_density(vanilla_settings)})
    write(RELIEF_FOLDER / "flat.json", flat_relief(FLAT_LAND_TOP_Y))
    write(RELIEF_FOLDER / "flat_ocean.json", flat_relief(FLAT_OCEAN_TOP_Y))
    write(NOISE_SETTINGS, relief_noise_settings(vanilla_settings))


if __name__ == "__main__":
    if len(sys.argv) != 2:
        sys.exit("usage: python tools/generate_relief_data.py <vanilla client jar>")
    main(sys.argv[1])
