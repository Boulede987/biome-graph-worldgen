package biomegraph.solver;

import java.util.ArrayList;
import java.util.List;

import com.google.ortools.sat.BoolVar;
import com.google.ortools.sat.Literal;

import biomegraph.graph.BiomeGraph;
import biomegraph.graph.BiomeId;
import biomegraph.graph.Requirement;

/** The biome's region touches at least one of each requirement's alternatives (the border counts when listed). */
public final class RequirementConstraint implements ModelConstraint {

    @Override
    public void apply(ModelContext context) {
        for (int biome = 0; biome < context.cells().biomeCount(); biome++) {
            applyTo(context, biome);
        }
    }

    private static void applyTo(ModelContext context, int biome) {
        BiomeId id = context.cells().biome(biome);
        for (Requirement requirement : context.graph().graph().node(id).requirements()) {
            Literal rule = context.switches().literal(new RuleSwitch(RuleKind.REQUIREMENT, id + " touches one of " + requirement.alternatives()));
            List<Literal> contacts = contacts(context, biome, requirement);
            if (contacts.isEmpty()) {
                context.model().addBoolOr(new Literal[] {rule.not()});
            } else {
                context.model().addBoolOr(contacts).onlyEnforceIf(rule);
            }
        }
    }

    private static List<Literal> contacts(ModelContext context, int biome, Requirement requirement) {
        List<Literal> contacts = new ArrayList<>();
        for (int cell : context.cells().candidateCells(biome)) {
            addContactsAt(context, biome, requirement, cell, contacts);
        }
        return contacts;
    }

    private static void addContactsAt(ModelContext context, int biome, Requirement requirement, int cell, List<Literal> contacts) {
        CellAssignment cells = context.cells();
        BoolVar here = cells.literal(cell, biome);
        if (requirement.alternatives().contains(BiomeGraph.BORDER) && context.lattice().outsideEdgeCount(cell) > 0) {
            contacts.add(here);
        }
        for (int neighbour : context.lattice().neighbours(cell)) {
            List<Literal> alternativesThere = alternativesAt(cells, requirement, neighbour);
            if (!alternativesThere.isEmpty()) {
                contacts.add(contact(context, here, alternativesThere));
            }
        }
    }

    private static List<Literal> alternativesAt(CellAssignment cells, Requirement requirement, int cell) {
        List<Literal> literals = new ArrayList<>();
        for (BiomeId alternative : requirement.alternatives()) {
            if (!alternative.equals(BiomeGraph.BORDER) && cells.allows(cell, cells.indexOf(alternative))) {
                literals.add(cells.literal(cell, cells.indexOf(alternative)));
            }
        }
        return literals;
    }

    /** True only if this cell holds the biome and the neighbour holds one of the alternatives. */
    private static Literal contact(ModelContext context, BoolVar here, List<Literal> alternativesThere) {
        BoolVar contact = context.model().newBoolVar("");
        context.model().addImplication(contact, here);
        context.model().addBoolOr(alternativesThere).onlyEnforceIf(contact);
        return contact;
    }
}
