package biomegraph.solver;

/** One family of necessary conditions; each constraint tied to a graph rule is guarded by that rule's switch. */
interface RelaxationFamily {

    void apply(RelaxationModel relaxation, RuleSwitches switches);
}
