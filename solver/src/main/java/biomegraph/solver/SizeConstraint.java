package biomegraph.solver;

import com.google.ortools.sat.Literal;

import biomegraph.graph.BiomeId;
import biomegraph.hex.HexCountRange;

/** Each biome's single region covers between its minimum and maximum hex count. */
public final class SizeConstraint implements ModelConstraint {

    @Override
    public void apply(ModelContext context) {
        for (int biome = 0; biome < context.cells().biomeCount(); biome++) {
            applyTo(context, biome);
        }
    }

    private static void applyTo(ModelContext context, int biome) {
        BiomeId id = context.cells().biome(biome);
        HexCountRange range = context.graph().hexCount(id);
        Literal rule = context.switches().literal(new RuleSwitch(RuleKind.SIZE, id.toString()));
        if (range.isEmpty()) {
            context.model().addBoolOr(new Literal[] {rule.not()});
            return;
        }
        context.model().addLinearConstraint(context.cells().size(biome), range.min(), range.max()).onlyEnforceIf(rule);
    }
}
