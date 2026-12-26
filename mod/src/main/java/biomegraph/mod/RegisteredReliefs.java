package biomegraph.mod;

import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;

import biomegraph.graph.ReliefId;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.DensityFunction;

/** Every relief the loaded datapacks define: the density functions of the relief type, by id. */
final class RegisteredReliefs {

    private RegisteredReliefs() {
    }

    static SortedMap<ReliefId, ReliefFunction> of(RegistryAccess registries) {
        SortedMap<ReliefId, ReliefFunction> reliefs = new TreeMap<>();
        for (Map.Entry<ResourceKey<DensityFunction>, DensityFunction> entry : registries.registryOrThrow(Registries.DENSITY_FUNCTION).entrySet()) {
            addIfRelief(reliefs, entry.getKey().location(), entry.getValue());
        }
        return reliefs;
    }

    private static void addIfRelief(SortedMap<ReliefId, ReliefFunction> reliefs, ResourceLocation id, DensityFunction function) {
        if (function instanceof ReliefFunction relief) {
            reliefs.put(new ReliefId(id.getNamespace(), id.getPath()), relief);
        }
    }
}
