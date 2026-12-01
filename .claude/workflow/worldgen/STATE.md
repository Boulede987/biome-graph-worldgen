## 2026-12-01 17:45 — Increment 4 (conflict naming) — Phase: Report

**Status:** validated

**Pending documents:** .claude/workflow/worldgen/NEEDS.md

**Phase & Gate:** Commits validated by the user. NEEDS row "Tier 2 proves a graph impossible and names the conflicting rules" set to met. Gate: the user validates this report; then the closing commit adds STATE.md and NEEDS.md. No push.

**What changed:**
- `NEEDS.md`: conflict-naming row met. Indicators: six known-impossible test graphs each return their exact minimal rule set (about 3 s for all six, 6 workers, `ConflictSearchTest`); a graph that builds returns "no proof" (FEASIBLE); the current 66-biome graph was run at R = 23 and R = 30 and its result recorded in `doc/design.md`.
- Code (commits f227a2b, 6205f34, f1b2fdb, 050db4d, 09a2ded): solver module with the relaxation, rule switches, conflict search and shrinking; `Tier2Command` moved there; 269 tests.

**Decisions made:**
- Q1-Q12 of the Spec entry; review fixes 1-12 of the Review entry. No ADR written: the decisions live in `doc/design.md`, as in earlier increments.

**State of known issues:**
- Open: the current graph is not proven impossible (relaxation feasible) and builds no world; the builder's unclaimed gaps are placement, which the relaxation does not model.
- Open: five of the six impossible graphs also fail Tier 1 at their radius; the Euler bound has no impossible graph of its own; fix 2 has no red-first test.
- Open, likely: `core` and `builder` JavaExec tasks launch PATH java (8); not run, but they share the set-up the solver task had before its fix.
- Open from increment 3: interrupt handling and the all-tabu fallback in placement; wrapper types for region and biome indices.

**Next steps:**
1. The user validates this report; closing commit `chore(workflow): close increment 4`. No push.
2. Next increment chosen by the user: builder work on the unclaimed gaps, a stronger relaxation (positions of a few hexes, or the coarse lattice as a relaxation), or seed fuzzing once a graph builds.

**CLAUDE.md update suggestions:**
- "PATH java is Java 8: every Gradle JavaExec task sets `javaLauncher = javaToolchains.launcherFor(java.toolchain)`; run probes through Gradle, not plain `java`."
- "A relaxation constraint must hold in every world LayoutValidator accepts: check it against the validator's exact rule (e.g. a requirement met by a same-biome neighbour), and add the case to `RelaxationSoundnessTest` or `RelaxationEdgeCasesTest`."

## 2026-12-01 17:30 — Increment 4 (conflict naming) — Phase: Commit

**Status:** validated

**Pending documents:** none

**Phase & Gate:** Review fixes validated by the user. Class diagrams regenerated (core, builder and solver; 98 classes), the conflict_naming preview files deleted, five commits made on branch `increment-4-conflict-naming`. Not pushed, not merged. Gate: the user validates the commits before Report.

**What changed:**
- `refactor(core): expose shape limits and fewest neighbours` (f227a2b): `ShapeLimits`, `BoundaryCapacityCheck`.
- `test(builder): share builder fixtures as test fixtures` (6205f34): `BuilderFixtures` moved, builder test fixtures enabled.
- `feat(solver): name conflicting rules on a relaxation` (f1b2fdb): the solver module, its tests, `Tier2Command` moved from builder, `settings.gradle`.
- `docs(design): describe the Tier 2 conflict search` (050db4d): `doc/design.md`.
- `docs: regenerate class diagrams with the solver module` (09a2ded): `doc/Modelisation`; the builder `Tier2Command` diagrams deleted, as the generator does not remove them.

**Decisions made:**
- The builder build file was staged in two steps so the fixtures commit keeps the builder's `tier2` task until the solver commit moves it.
- Workflow files (`STATE.md`, `NEEDS.md`) go in the closing commit at Report.

**State of known issues:**
- Current graph: relaxation feasible at R = 23 and R = 30, no proof; builder no world.
- `core` and `builder` JavaExec tasks still launch PATH java.

**Next steps:**
1. The user validates the commits.
2. Report phase: NEEDS row for conflict naming set to met, final STATE entry, closing commit. No push.

## 2026-12-01 16:00 — Increment 4 (conflict naming) — Phase: Review

**Status:** validated

**Pending documents:** doc/design.md

**Phase & Gate:** Build validated by the user. Review ran: 24 per-file reviewers (every new or changed source and test file; small records, enums and gradle files checked inline) and one soundness and spec review of every relaxation constraint against LayoutValidator, Q1-Q12 and NEEDS.md. The user accepted fixes 1-12; all applied. 269 tests, 0 failures (core 108, builder 115, solver 46). Current graph re-run. Gate: the user validates the review fixes before Commit.

**What changed:**
- `ContactFamily`: the biome itself as a requirement alternative counts its inner edges (fix 1, unsound before). `CapacityFamily`: requirements naming the biome itself are left out of the neighbour count (fix 2).
- `RelaxationModel`: radius < 1 rejected (fix 3); single use enforced. `ImpossibleAtRadius` (new outcome): infeasible with every rule off (fix 4). `EdgeBalanceFamily`: lookup variable domain up to the table maximum, so switching a shape rule off relaxes it (fix 5); split into one method per bound.
- `RelaxationSolver` and `RuleSetSolver` (new): build and solve per call, time charged includes model building (fix 6); `CoreShrinker` takes a `RuleSetSolver` (fix 8). `ConflictSearch` rewritten around them; `Conflict.unshrunk` names the budget-out case.
- Guards (fix 10): `SolverSettings` (finite budgets, separate deterministic constant and seed, `remainingAfter` on a spent budget throws), `SolveStats` (finite, non-negative), `RuleSwitches` (duplicates), `RelaxationVariables` (self pair, list copy), `PerimeterBounds` (overflow order), `Tier2Command` (argument checks; `run` returns the exit code), `LayoutFacts` (cell count, every biome present).
- Tests: `RelaxationEdgeCasesTest` (new; fixes 1, 3, 4, 5, written red first); `CoreShrinkerTest` with a scripted solver (UNKNOWN, mixed, spent budget, unexpected status); `ConflictSearchTest` (no-time case, budget read from `EDITOR_CHECK`, Tier 1 violations in the message); `SolverSettingsTest` (no branching, every guard); `PerimeterBoundsTest` (failure paths, ceiling tightness, one-hex map, hand-pinned values); `RuleCatalogTest` (open graph, several alternatives, ordering); `RelaxationSoundnessTest` (COAST graph: elongated shore, inland biomes in copies, a requirement naming its own biome; every seed must build).
- Style (fixes 11-12): `ImpossibleGraphs` constants as block widths and corrected reasons; loop bodies extracted, named constants, named CP-SAT variables, no `var` in the families and helpers.
- `doc/design.md`: own-biome alternatives, the every-rule-off step, budget includes model building, radius >= 1, run-to-run variation near the budget edge, current-graph timings.

**Decisions made:**
- Left as is, by the user's acceptance of the triage: `RuleSwitch` subject as text; INFEASIBLE versus UNKNOWN near the budget edge (documented in design.md); `System.exit` stays in `main` only; the Euler bound has no impossible graph.
- Fix 2 has no red-first test: the counting error only rejects a world whose regions need 11 or more distinct neighbours. Fixes 1 and 5 were reverted one at a time; `RelaxationEdgeCasesTest` fails each time.

**State of known issues:**
- Current graph unchanged: relaxation feasible at R = 23 (6.9 s) and R = 30 (37.5 s), no proof; builder no world (24 and 14 seeds). Output in the session scratchpad (probe4, `-review` files).
- `core` and `builder` JavaExec tasks still launch PATH java.

**Next steps:**
1. The user validates the review fixes.
2. Commit phase: regenerate class diagrams, delete the conflict_naming preview files, commit in logical pieces. No push.

## 2026-12-01 14:00 — Increment 4 (conflict naming) — Phase: Build

**Status:** validated

**Pending documents:** doc/design.md

**Phase & Gate:** Class diagram and file list validated; seams 1-7 agreed by the user. Every agreed seam has a passing test: 252 tests, 0 failures (core 108, builder 115, solver 29). Seams 1-5 were written red first (compile failure before the code); seams 6-7 after, then shown able to fail by mutation. Current graph run at R = 23 and R = 30. Gate: the user validates the build before Review.

**What changed:**
- `settings.gradle`, `solver/build.gradle` (new module: OR-Tools 9.12, core, builder; `tier2` task, run tasks on the Java 21 toolchain since PATH java is 8): editor-time Tier 2 lives here so the generator ships without OR-Tools.
- `solver/.../Tier2Command.java` (moved from builder): runs the conflict search after the builder finds no world and prints its result.
- `solver/.../RuleCatalog`, `RuleSwitch`, `SwitchKind`, `RuleSwitches`: one switch per size range, forbidden pair, requirement, shape and border legality.
- `solver/.../RelaxationModel`, `RelaxationVariables`, `MapGeometry` (not in the diagram: map counts the model needs), `RelaxationFamily` and the six families `CoverFamily`, `DepthFamily`, `BorderRingFamily`, `ContactFamily`, `CapacityFamily`, `EdgeBalanceFamily`, plus `PerimeterBounds`.
- `solver/.../ConflictSearch`, `CoreShrinker`, `ConflictOutcome`, `Conflict`, `NoProof`, `NoProofReason`, `SolverSettings`, `SolveStats`, `OrTools`.
- Tests: `RuleCatalogTest` (seam 1), `PerimeterBoundsTest` (2), `ImpossibleGraphs` + `ConflictSearchTest` (3, 5), `LayoutFacts` + `RelaxationSoundnessTest` (4), `CoreShrinkerTest` (6), `SolverSettingsTest` (7).
- `builder/build.gradle`: test fixtures; `tier2` task removed. `BuilderFixtures` moved to builder test fixtures and made public.
- `core/.../ShapeLimits.java`: `largestCompactPerimeter` and `smallestElongatedPerimeter` extracted for reuse. `core/.../BoundaryCapacityCheck.java`: `fewestNeighbours(requirements)` made public for the capacity family.
- `doc/design.md`: conflict search section, current-graph result, next steps.

**Decisions made:**
- Lower perimeter bound uses the concave 2 * sqrt(12n - 3) instead of the exact smallest outline: the exact one fails the exchange argument for regions of 16+ hexes (found by the soundness test on TRIO). At most 2 per region looser (asserted).
- `ImpossibleGraphs` at radius 2: cover, depth, border ring, contact and edge balance also fail Tier 1 at that radius; capacity passes Tier 1 (Tier 1 caps a 1-hex outline by the shape ratio, not by its 6 sides). The Euler part of the capacity family has no impossible graph of its own.
- Mutation checks: perimeter straight line tightened by one per region and depth room shifted one ring both fail `RelaxationSoundnessTest`; a shrinker that never drops a rule fails `CoreShrinkerTest`.

**State of known issues:**
- Current graph: relaxation feasible at R = 23 (5.3 s) and R = 30 (40.4 s), no proof; builder no world (23 and 16 seeds in 60 s). Output in the session scratchpad (probe4).
- `core` and `builder` JavaExec tasks still launch PATH java (8); only the solver's are fixed.

**Next steps:**
1. The user validates the build and the probe result.
2. Review phase: per-file review, architecture pass, spec review against NEEDS.md and the validated diagram.

## 2026-12-01 12:00 — Increment 4 (conflict naming) — Phase: Spec

**Status:** validated

**Pending documents:** doc/Modelisation/conflict_naming_preview.svg

**Phase & Gate:** Increment 4 chosen by the user: CP-SAT conflict naming on relaxations. Branch `increment-4-conflict-naming` cut from `increment-3-multi-region`. Three rounds of design questions answered (Q1-Q12, all recommendations accepted). NEEDS row amended and validated (Q9). Class diagram and file list drafted. Gate: the user validates the class diagram and file list.

**What changed:**
- `NEEDS.md`: the conflict-naming row's indicator now asks for a minimal rule set within 60 s (at most 6 workers), reports a feasible relaxation as "no proof", and runs the current graph at R = 23 and R = 30; status in progress.
- `doc/Modelisation/conflict_naming.preview.puml` (+ svg, png): proposed design, new classes in orange.

**Decisions made:**
- Q1: the relaxation has no hex positions (copies, areas, contacts, depths, edge counts); infeasible means impossible, feasible proves nothing.
- Q2/Q7: one switch per rule: size range, forbidden pair, requirement, shape, border legality; radius fixed.
- Q3: any number of copies, at least one per biome.
- Q4: new `solver` module (OR-Tools 9.12, core, builder); `Tier2Command` moves there so the generator stays free of native libraries.
- Q5: the conflict search runs after the builder finds no world, own 60 s budget, at most 6 workers.
- Q6: six families: exact cover, depth rings, border ring, contacts and requirements, contact capacity and Euler bound, edge balance.
- Q8: all rules on (multi-worker), then a core by assumptions (one worker), then deletion shrinking (multi-worker); UNKNOWN during shrinking keeps the rule and marks the set "may not be minimal".
- Q10: one known-impossible graph per family, Tier 1-passing wherever possible, each asserting its exact minimal rule set.
- Q11: soundness test: builder worlds fixed into the model must be FEASIBLE.
- Q12: total perimeter of k copies holding A hexes: lower bound from the concave minorant of the minimum perimeter at the extreme split; upper bound from the concave majorant of the shape limit at the balanced split (corrected from "same split", which could reject a real world).

**State of known issues:**
- The current graph passes every Tier 1 check alone; the relaxation may well return "no proof" for it.

**Next steps:**
1. The user validates the class diagram and file list.
2. Build phase: agree the seams under test, then red-green per seam.

## 2026-12-01 11:30 — Increment 3 (multi-region) — Phase: Report

**Status:** validated

**Pending documents:** none

**Phase & Gate:** Commits validated by the user. Increment 3 closed; the NEEDS row for several regions per biome is met. Branch `increment-3-multi-region` holds the work; not pushed, not merged.

**What changed:**
- `NEEDS.md`: several regions per biome set to met. Indicators: the TRIO test graph fails with one region per biome and builds a world the validator accepts with copies (`WorldBuilderTest`); `BuildCommand` prints the region count and the copies per biome; the current 66-biome graph was run at R = 23 and R = 30 and its result recorded in `doc/design.md`.

**Decisions made:**
- A missing world for the current graph is reported, not a failure of the row, as the row states.

**State of known issues:**
- Open: the current graph builds no world with copies (0 of 5 seeds at R = 23 and R = 30, copy fill 0.7 to 0.9); every failure is hexes left unclaimed between regions that may not touch.
- Open, from the review triage: interrupt handling and the all-tabu fallback in placement; missing failure-path tests that predate increment 3; wrapper types for region and biome indices; `BuildCommand` argument hardening; whether any graph has a requirement naming its own biome.

**Next steps:**
1. The user picks the next increment: CP-SAT conflict naming on relaxations (next in `doc/design.md`), seed fuzzing, or work on the unclaimed gaps of the current graph.
2. Merge or push only when the user asks.

## 2026-12-01 11:00 — Increment 3 (multi-region) — Phase: Commit

**Status:** validated

**Pending documents:** none

**Phase & Gate:** Review fixes validated by the user. Class diagrams regenerated, preview files deleted, four commits made on branch `increment-3-multi-region`. Not pushed, not merged. Gate: the user validates the commits before Report.

**What changed:**
- `feat(core): check every rule per region`: `LayoutValidator`, `RuleKind`, `LayoutValidatorTest`.
- `feat(builder): build several regions per biome`: builder sources and tests (`RegionPlan`, `BuildSettings`, per-region stages, `BuilderFixtures`, `Partitions`).
- `docs(design): describe several regions per biome`: `doc/design.md`.
- `docs: regenerate class diagrams for several regions`: `doc/Modelisation`; the diagrams of the removed `BuildBudget` and `SizeTargets` deleted, as the generator does not remove them.

**Decisions made:**
- Workflow files (`STATE.md`, `NEEDS.md`) go in the closing commit at Report, as in increment 2.

**State of known issues:**
- Open: current graph builds no world with copies; gaps between regions that may not touch remain the blocker.

**Next steps:**
1. The user validates the commits.
2. Report phase: NEEDS row for several regions set to met, final STATE entry, closing commit. No push.

## 2026-12-01 10:00 — Increment 3 (multi-region) — Phase: Review

**Status:** validated

**Pending documents:** none

**Phase & Gate:** Build and probe result validated by the user. Review ran: 18 per-file reviewers (every changed source and test file; the four rename-only files checked inline) and one spec review against NEEDS.md, D1-D7 and the validated diagram. The user accepted fixes 1-9; all applied, 223 tests, 0 failures. Gate: the user validates the review fixes before Commit.

**What changed:**
- `RegionPlan`: a copy is drawn only among biomes whose minimum still fits the cells left, so copies never push the minima past the map (the one bug found, spec review); a map smaller than one region per biome is rejected; `requireCopyFill` shared with the `BuildSettings` constructor; `regionsPerBiome` moved here from `WorldBuilder`.
- `Partition`: rejects a plan with a biome index outside the graph; `hexCount(region)` replaces the region to biome to size-range chain repeated in `RegionGrowth` and `DefectCost`; the double-assign message names both biomes; `other` renamed `otherRegion`.
- `DefectCost.regionCost` split into size gap, shape and requirement costs; `LocalRepair` candidate loop extracted (`bestMove`, `isCandidate`, `better`); `RegionGrowth` names (`neighboursInRegion`, `fillRatio`); `LayoutValidator` uses `region` for a patch's cells, extracts `regionFrom`, and the perimeter message is reworded; `SearchSettings.settings` renamed `buildSettings`.
- Tests: `BuilderFixtures` (new) holds CHAIN, TRIO, TRIO_RADIUS, TRIO_COPY_FILL and the shared settings, so no test class reads another; `SMALL_MAP_BUDGET` renamed `ONE_REGION_PER_BIOME`; `RegionPlanTest` gains overflow, too-small map, copy fill -0.1/1.0/NaN (plan and settings), `regionsPerBiome` and mismatched-list cases; `separatePatchesOfOneBiomeAreSeparateRegions` now fails if patches merge; `RegionGrowthTest` gains a check that the touching-copies detector fires; `WorldBuilderTest` keys results by seed and checks every non-built seed is `Failed`; assertion helpers extracted in `SeedPlacementTest` and `RegionGrowthTest`.
- `doc/design.md`: unclaimed ranges listed per copy fill.

**Decisions made:**
- Left as is, by the user's acceptance of the triage: interrupt handling and the all-tabu fallback in placement (unchanged, by design); missing tests for failure paths that predate this increment; wrapper types for region and biome indices; `BuildCommand` argument hardening; a requirement naming its own biome (to check whether any graph has one); generated diagrams (regenerated at Commit).
- Mutation check: letting copies ignore the cells left fails `copiesNeverPushTheMinimaPastTheCells` on all 5 seeds.

**State of known issues:**
- Open: current graph builds no world with copies; gaps between regions that may not touch remain the blocker. The draw change leaves the current-graph probe unchanged (every biome fits at R = 30 until the goal is reached, so the draws are the same).

**Next steps:**
1. The user validates the review fixes.
2. Commit phase: regenerate class diagrams, delete the preview files, commit in logical pieces. No push.

## 2026-11-29 15:10 — Increment 3 (multi-region) — Phase: Build

**Status:** validated

**Pending documents:** doc/design.md

**Phase & Gate:** Seams agreed by the user (seven). Every agreed seam has a passing test: 212 tests, 0 failures. Seams 1-3 were written red first; seams 4-7 were written after the stage code changed, then shown able to fail by a mutation (same-biome rule removed from `Partition.compatible`: 19 tests fail across seams 3-7). Probe run on the current graph. Gate: the user validates the build before Review.

**What changed:**
- `core/.../layout/LayoutValidator.java`, `RuleKind.java`: a region is a connected patch of one biome; size, shape and requirements are checked per region; PRESENCE replaces CONNECTIVITY.
- `builder/.../RegionPlan.java` (new, replaces `SizeTargets`): one region per biome, then uniformly drawn copies until the region minima reach the copy fill share; targets by the fraction rule.
- `BuildBudget` renamed `BuildSettings`, gains `copyFill` (0.8 for the editor check).
- `Partition`: counters per region, contacts per region and biome, two copies of one biome touching count as illegal.
- `SeedPlacement`, `RegionGrowth`, `LocalRepair`, `DefectCost`: per region; growth refuses a hex next to another copy of its biome.
- `BuildStats` gains regions per biome; `BuildCommand` takes an optional copy fill and prints region count and copies per biome; `WorldBuilder`, `SearchSettings`, `Tier2Search`, `Tier2Command` take `BuildSettings`.
- Tests: `RegionPlanTest` (new), `Partitions` test helper (new), copies cases in `PartitionTest`, `SeedPlacementTest`, `RegionGrowthTest`, `LocalRepairTest`, `WorldBuilderTest`; `DeterminismTest` runs the copies test graph; `LayoutValidatorTest` per-region cases.
- `doc/design.md`: region decisions, builder stages, copy fill parameter, current graph result.

**Decisions made:**
- Deviations from the validated diagram, for Review: `RegionPlan` holds `List<Integer>` rather than `int[]` (record equality); `SeedPlacement.place` and `RegionGrowth.grow` read the plan from `Partition.plan()` instead of taking it as a parameter; `BuildStats` holds regions per biome, with `regionCount()` derived; new test helper `Partitions`.
- The design.md row "Region count (target)" (static K-region pool) was replaced by the copy fill rule (D2).

**State of known issues:**
- Measured: current graph builds no world, 0 of 5 seeds at R = 23 (copy fill 0.8) and at R = 30 (copy fill 0.7, 0.8, 0.9). At R = 23 the minima (1 618) exceed 0.9 of 1 657 hexes, so no copy is drawn. At R = 30: 79-82, 89-93, 102-104 regions; 73-111, 65-145, 110-144 hexes unclaimed at the end. No other violation.
- Open: more copies leave more hexes unclaimed; the gaps between regions that may not touch remain the blocker.

**Next steps:**
1. The user validates the build and the probe result.
2. Review phase: per-file review and spec review of the increment diff.

## 2026-11-29 13:50 — Increment 3 (multi-region) — Phase: Build

**Status:** validated

**Pending documents:** none

**Phase & Gate:** Class diagram and file list validated by the user. Build gate first step: the user agrees the seams under test, listed below. Not met yet.

**What changed:**
none

**Decisions made:**
none

**State of known issues:**
- Open: copies are expected to help at seed placement, not in thin gaps; unmeasured.

**Next steps:**
1. The user agrees the seams: (1) LayoutValidator treats each connected patch of a biome as one region, checks size, shape and requirements per region, and reports PRESENCE for a missing biome; (2) RegionPlan.draw gives every biome at least one region, adds copies until the region minima reach the copy fill share, keeps each target within its biome's limits, gives one region per biome at copy fill 0, and is identical for one seed; (3) Partition's per-region counters equal a recount from scratch after random assign and clear sequences, touching copies of one biome counted as illegal; (4) SeedPlacement places one seed per region with no conflict on a map with room; (5) RegionGrowth never lets two copies of one biome touch; (6) LocalRepair never empties or splits a region and keeps the counters exact; (7) acceptance: a test graph with no world under one region per biome builds a world the validator accepts, fails at copy fill 0, and gives the same world in two separate JVM runs.
2. Measured probe, not a unit test: the current graph at R = 23 and R = 30, copy fill 0.7, 0.8 and 0.9, regions per biome reported.
3. Red then green per seam, in that order.

## 2026-11-29 13:35 — Increment 3 (multi-region) — Phase: Spec

**Status:** validated

**Pending documents:** doc/Modelisation/multi_region_preview.svg

**Phase & Gate:** NEEDS change validated by the user. Design decisions D1-D7 answered (D1: the builder forbids copies of one biome from touching; merging touching copies is deferred until easier to implement; D2-D7 as recommended). Gate: the user validates the class diagram and the file list. Not met yet.

**What changed:**
- `doc/Modelisation/multi_region.preview.puml` (+ `.svg`, `.png`): proposed classes, changes in orange.

**Decisions made:**
- D1: copies of one biome never touch in the builder (counted as an illegal contact); the validator still treats a touching patch as one region.
- D2: `RegionPlan` replaces `SizeTargets`: one region per biome, then copies of uniformly drawn biomes until the region minima reach the copy fill share of the cells; the remainder is spread by the current fraction rule.
- D3: copy fill is a constant, 0.8 for the editor check, overridable in the probe; the probe measures 0.7, 0.8 and 0.9 on the current graph.
- D4: `RuleKind` drops CONNECTIVITY and gains PRESENCE.
- D5: one seed per region; two seeds of one biome conflict like an illegal pair.
- D6: repair moves give a cell to a neighbouring region; costs are scored per region.
- D7: `BuildStats` gains the region count; `BuildCommand` takes an optional copy fill and prints regions and copies per biome.

**State of known issues:**
- Open: copies are expected to help at seed placement, not in thin gaps; unmeasured.

**Next steps:**
1. The user validates the class diagram and the file list.
2. Build phase: agree the seams under test.

## 2026-11-29 13:23 — Increment 3 (multi-region) — Phase: Spec

**Status:** validated

**Pending documents:** .claude/workflow/worldgen/NEEDS.md

**Phase & Gate:** Increment opened by the user. NEEDS.md amended after a question round (Q1-Q6, all answered yes); gate first step: the user validates the NEEDS change before any diagram is drafted. Not met yet.

**What changed:**
- `NEEDS.md`: new §2 row for several regions per biome (region = connected patch of one biome; every region obeys size, shape and required-neighbour rules; every biome at least once), with its indicator: a test graph that needs copies builds, region counts reported, current graph run at R = 23 and R = 30 and reported.

**Decisions made:**
- Q1: a region is a connected patch of one biome; touching copies form one region, checked as one.
- Q2: every rule applies to every region; holes smaller than a biome's minimum are filled by growing existing regions.
- Q3: no cap on copies in the needs; the builder decides the seed count per biome; the probe reports regions per biome.
- Q4: indicator (a); a missing world for the current graph is reported, not a failure of the row.
- Q5: R rule unchanged (60% fill of the minimum sizes, R = 30 for the current graph).
- Q6: width rule out of scope.

**State of known issues:**
- Open: smallest region minimum in the current graph is 9 hexes (most are 25), so copies cannot fill the thin gaps between illegal pairs seen in increment 2; copies are expected to help at seed placement instead. Unmeasured.

**Next steps:**
1. The user validates the NEEDS.md change.
2. Design: class diagram preview and file list (design-preview), activity diagram for the changed builder stages if warranted.

## 2026-11-29 11:20 — Increment 2 (Tier 2 builder) — Phase: Report

**Status:** validated

**Pending documents:** .claude/workflow/worldgen/STATE.md, .claude/workflow/worldgen/NEEDS.md

**Phase & Gate:** Commits validated by the user. Report written; gate: the user validates it, then the closing commit `chore(workflow): close increment 2` adds STATE.md and NEEDS.md. No push.

**What changed:**
- Tier 2 redesigned from CP-SAT to a seeded constructive builder after CP-SAT returned UNKNOWN at every measured size (down to 331 hexes); the CP-SAT model is parked on branch `tier2-cpsat-parked`.
- `core`: `HexLattice` and the independent `LayoutValidator` with `WorldLayout`, `LayoutHash`, `ShapeLimits`; `TinyGraphs` test fixture.
- New `builder` module: `WorldBuilder` (seed placement, region growth, local repair over `Partition`, scored by `DefectCost`), `Tier2Search` editor check (up to 6 threads, 60 s cap, lowest successful seed is the witness), `:builder:buildProbe` and `:builder:tier2`.
- `doc/design.md` describes Tier 2 and the generator as the builder; class diagrams regenerated.
- Commits `74165ce`..`8c945cb` on `increment-2-tier2`; 164 tests, 0 failures.
- `NEEDS.md` rows marked met: Tier 2 builder (met on the test graphs, as its indicator allows), generator determinism (identical hashes across separate JVMs, `DeterminismTest`), independent validator (every built world passes it, `WorldBuilder` throws otherwise).

**Decisions made:**
none (design decisions live in doc/design.md; no ADR written this increment)

**State of known issues:**
- Open: the current 66-biome graph builds no world at R = 23 or R = 30; about 300 hexes stay unclaimed after growth, mostly between biomes that may not touch. Increment 3 allows several regions per biome, each biome present at least once.
- Open: CP-SAT conflict naming on relaxations (NEEDS row "proves a graph impossible") not started.
- Open: the width rule is checked by neither the builder nor the validator.
- Open: `/setup-matt-pocock-skills` not run here, so code-review did not run in Review.
- Open: leftover git-ignored `solver/` build output in the working tree from the parked module; harmless.

**Next steps:**
1. The user validates this report.
2. Closing commit `chore(workflow): close increment 2`.
3. Increment 3, when the user starts it: the multi-region model. Spec questions: size limits per region, same-biome regions touching (they merge), a cap on copies per biome, and the stop rule for growth.

**CLAUDE.md update suggestions:**
- `Run tests with ./gradlew --max-workers=4 test; builder and Tier 2 searches use at most 6 threads; keep at least 4 logical cores free.`
- `Tier 2 editor check: ./gradlew :builder:tier2 --args="graphs/biome-graph.json"; build probe: ./gradlew :builder:buildProbe --args="graphs/biome-graph.json 23 5".`
- `Builder determinism: step budgets and one SplittableRandom per seed, never wall-clock time or hash-ordered iteration; DeterminismTest checks it across two JVMs.`
- `The layout validator must not share code with the builder.`

## 2026-11-29 11:13 — Increment 2 (Tier 2 builder) — Phase: Commit

**Status:** validated

**Pending documents:** doc/Modelisation/Packages/_overview.puml, doc/Modelisation/Packages/builder.puml

**Phase & Gate:** Review validated by the user. Gate: the work lands as small conventional commits with no absolute paths, diagrams regenerated and previews deleted. Met: six commits on `increment-2-tier2`, not pushed; the builder commit was compile-checked on its own; the history holds no absolute path.

**What changed:**
- `74165ce` feat(hex): add the hex lattice.
- `7b7befa` feat(layout): add the independent layout validator.
- `1d53b73` feat(builder): add the seeded world builder.
- `ceed621` feat(builder): add the Tier 2 editor check.
- `beeeaca` docs(design): describe Tier 2 as the seeded builder.
- `8c945cb` docs: regenerate class diagrams for core and builder (DocGeneration Java generator, 71 diagrams); `builder*.preview` files deleted.

**Decisions made:**
none

**State of known issues:**
- Open: the current graph builds no world; carried to increment 3 (several regions per biome).
- Open: `NEEDS.md` and `STATE.md` changes land in the closing commit.

**Next steps:**
1. The user validates the Commit phase.
2. Report phase, then the closing commit `chore(workflow): close increment 2`. No push.

## 2026-11-22 18:10 — Increment 2 (Tier 2 builder) — Phase: Review

**Status:** validated

**Pending documents:** none

**Phase & Gate:** Build validated; the user chose to close increment 2 and make increment 3 the multi-region model. Review findings presented (15) and the recommended set accepted by the user. Gate: accepted fixes applied and tests green. Met: 164 tests pass in `core` and `builder`, 0 failures (one test removed with `HexLattice.edges()`).

**What changed:**
- Removed code with no caller: `HexEdge`, `HexLattice.edges()` (its test now checks neighbour symmetry directly), `Partition.sameNeighbours`; `ShapeLimits.SIDES` and `SIDES_PER_INTERNAL_EDGE` made private.
- `BuildBudget.EDITOR_CHECK` shared by `BuildCommand` and `Tier2Command`; `DeterminismTest` takes its step arguments from `WorldBuilderTest.SMALL_MAP_BUDGET`.
- `Partition.legal` drops a check the matrix already covers; `SeedPlacement.discRadius(int)` renamed `hexagonRadius`; `WorldBuilder` builds the layout once.
- Test helper `Recount.of` split into a `Tally` with per-cell and per-neighbour methods.
- `doc/design.md`: validation pipeline, Tier 2 and Generator sections rewritten around the builder; CP-SAT kept for later conflict naming; parameters, open questions and next steps updated.

**Decisions made:**
- Accepted without change: deviations from the validated diagram (no DEPTH rule kind, `Failed`/`NoWitness`/`BuildStats` fields, `SizeTargets`, `ShapeLimits`, `HexLattice.distance`, interrupt checks); late report of a failed worker thread in `Tier2Search`; witness may depend on thread count when the cap cuts in; `DefectCost` and the validator disagree on the rule kind for an absent biome (both reject).
- Increment name in headings becomes "Tier 2 builder" from this entry on; older entries stay as written.

**State of known issues:**
- Open: `code-review` did not run, because `/setup-matt-pocock-skills` has not been run in this repo; file-local and architecture checks were done inline.
- Open: the current graph builds no world (see the Build entry); carried to increment 3.

**Next steps:**
1. The user validates the Review phase.
2. Commit phase: small conventional commits, regenerate diagrams with generate-docs, delete the `builder*.preview` files.

## 2026-11-22 17:20 — Increment 2 (Tier 2 CP-SAT) — Phase: Build

**Status:** validated

**Pending documents:** none

**Phase & Gate:** Seams agreed by the user. Gate: every agreed seam has a passing test. Met: 165 tests pass in `core` and `builder`, 0 failures. Current-graph measurement reported (0 of 6 seeds built).

**What changed:**
- `core`: `HexLattice` (+ `distance`), `HexEdge`; new package `biomegraph.layout` with `WorldLayout`, `LayoutValidator`, `LayoutViolation`, `RuleKind`, `ShapeLimits`, `LayoutHash`; test fixture `TinyGraphs` (java-test-fixtures).
- New `builder` module: `WorldBuilder` with `SeedPlacement`, `RegionGrowth`, `LocalRepair` over `Partition`, scored by `DefectCost`; `SizeTargets`; `Tier2Search` with `SearchSettings`, `Witness`, `NoWitness`; `Tier2Command` (`:builder:tier2`) and `BuildCommand` (`:builder:buildProbe`).
- Seam tests: `LayoutValidatorTest`, `PartitionTest`, `SeedPlacementTest`, `SizeTargetsTest`, `RegionGrowthTest`, `LocalRepairTest`, `WorldBuilderTest`, `DeterminismTest` (two separate JVMs), `Tier2SearchTest` (1 and 6 threads).
- `settings.gradle` includes `builder`; `core/build.gradle` adds test fixtures.

**Decisions made:**
none

**State of known issues:**
- Open: the current graph builds no world: 0 of 3 seeds at R = 30 and 0 of 3 at R = 23 (5 000 placement and 5 000 000 repair steps, about 10 s per seed). Seeds place with 0 or 1 conflicts; after repair 72 to 175 cells stay unclaimed, mostly between two biomes that may not touch, and repair adds 43 to 101 illegal contacts.
- Open: deviations from the validated diagram, for Review: `RuleKind` has no DEPTH (legal contacts and rim imply it); `Failed` carries the unclaimed count; `NoWitness` carries only the seeds tried; `BuildStats` fields differ; new `SizeTargets`, `ShapeLimits`, `HexLattice.distance`; stage loops stop on thread interrupt for the wall-clock cap.
- Open: heading increment name still says "Tier 2 CP-SAT".

**Next steps:**
1. The user validates the Build phase and chooses: close increment 2 (NEEDS row 3a is met on test graphs; the current-graph result is reported) and open an increment for the current graph, or tune the builder inside increment 2.
2. Review phase.

## 2026-11-22 17:10 — Increment 2 (Tier 2 CP-SAT) — Phase: Build

**Status:** validated

**Pending documents:** none

**Phase & Gate:** Spec validated by the user (builder design, diagrams and file list). Build gate first step: the user agrees the seams under test. Not met yet.

**What changed:**
none

**Decisions made:**
none

**State of known issues:**
- Open: whether the current graph admits any valid world at R = 23 or above is unknown.
- Open: the increment name in these headings still says "Tier 2 CP-SAT"; the increment now builds the Tier 2 builder.

**Next steps:**
1. The user agrees the seams: (1) LayoutValidator detects each rule kind on hand-built layouts and accepts a clean one; (2) Partition keeps sizes and contact counts equal to a full recount after any assign or clear; (3) SeedPlacement reaches zero conflicts on small graphs, with depth and rim respected; (4) RegionGrowth never creates an illegal contact and keeps every region connected; (5) DefectCost.delta equals the change in DefectCost.total for random moves, and LocalRepair never splits a region and removes a planted defect; (6) WorldBuilder gives worlds the validator accepts on small solvable graphs, and Failed on a budget too small; (7) the same seed gives the same layout hash in two separate JVM runs; (8) Tier2Search returns the same witness seed with 1 and 6 threads, and NoWitness when the cap runs out.
2. Measurement, not a test: BuildCommand on the current graph at R = 23, 26 and 30 over a fixed seed set, reporting success rate, steps and wall time.

## 2026-11-22 16:00 — Increment 2 (Tier 2 CP-SAT) — Phase: Spec

**Status:** validated

**Pending documents:** doc/Modelisation/builder_preview.svg, doc/Modelisation/builder_flow_preview.svg, doc/design.md

**Phase & Gate:** The user returned increment 2 from Build to Spec. Build measurements showed CP-SAT searching from scratch returns UNKNOWN on the current graph at every size tried, so the validated design cannot meet NEEDS row 3 as written. NEEDS.md amended through grilling and validated by the user: row 3 split into 3a (seeded builder finds a world, 60 s editor-check cap) and 3b (CP-SAT names conflicts on relaxations, increment 3); the generator row names the same builder. Builder decisions: three stages (seed placement, region growth, local repair), every validator rule handled, deterministic per seed with a step budget, editor check on up to 6 threads with the lowest successful seed as witness, fresh code in a pure-Java `builder` module, validator moved into `core`. Gate: the user validates the class diagram, activity diagram and file list. Met: validated by the user.

**What changed:**
- `doc/design.md` — Tier 2 scale section: measurements (scale probe, model profile, two-pass solve, lazy connectivity, family ablation, coarse lattice) and options A to D.
- `.claude/workflow/worldgen/NEEDS.md` — §1 wording, row 3 split into two rows, generator row names the shared builder.
- Branch `tier2-cpsat-parked`, commit `77fc609` — the CP-SAT `solver` module and the old Tier 2 preview diagrams, kept for increment 3; not merged, not pushed.
- `HexLattice`, `HexEdge` and their test stay uncommitted on `increment-2-tier2`.
- `doc/Modelisation/builder.preview.puml` (+ `.svg`, `.png`) — proposed classes.
- `doc/Modelisation/builder_flow.preview.puml` (+ `.svg`, `.png`) — the three build stages.

**Decisions made:**
none

**State of known issues:**
- Open: whether the current graph admits any valid world at R = 23 or above is unknown; UNKNOWN proves neither.
- Open: with several workers CP-SAT overruns its deterministic budget; the wall-clock cap overruns by up to about 45 s during presolve.
- Open: seam 4 (determinism across JVM runs) was never measured on the real graph.

**Next steps:**
1. The user validates the class diagram, activity diagram and file list.
2. Build phase: agree the seams under test.

## 2026-11-21 21:35 — Increment 2 (Tier 2 CP-SAT) — Phase: Build

**Status:** validated

**Pending documents:** none

**Phase & Gate:** Spec validated by the user; neighbour-rule switches are per biome (option a). Build gate first step: the user agrees the seams under test. Not met yet.

**What changed:**
none

**Decisions made:**
none

**State of known issues:**
- Open: OR-Tools version to pin when Gradle first resolves it.
- Open: depth exclusions are hard rules, so a conflict list can be shorter than the full cause.

**Next steps:**
1. The user agrees the seams: (1) HexLattice geometry; (2) each constraint alone on a tiny graph, both a case it allows and a case it forbids; (3) Tier2Checker returns Feasible with a layout that an in-test validator accepts, Infeasible naming the conflicting rules, and Unknown on a tiny budget; (4) one worker with a fixed seed gives the same layout in two separate JVM runs.
2. Scale probe on the current graph (R = 23, 26, 30; 1 and 6 workers) as a measured command, not a unit test.

## 2026-11-21 21:11 — Increment 2 (Tier 2 CP-SAT) — Phase: Spec

**Status:** validated

**Pending documents:** doc/Modelisation/tier2_preview.svg, doc/Modelisation/tier2_solve_preview.svg, doc/design.md

**Phase & Gate:** NEEDS.md unchanged (row 3 covers Tier 2), so no grilling. Design questions Q1–Q7 answered: exactly one region per biome to start, flow connectivity with depth exclusion, compact and elongated shape rules (max width deferred), switches for every rule kind, separate `solver` module on OR-Tools, scale measured at R = 23/26/30 with 1 and 6 workers and reported, branch from main. Class diagram, activity diagram and file list drafted; gate: the user validates them. Not met yet.

**What changed:**
- `main` created at `e48547f` (increment 1); branch `increment-2-tier2` from it. Remote `origin` added, nothing pushed.
- `doc/design.md` — region count decisions: one region per biome to start, mandatory-region plus extra-pool model as the target.
- `doc/Modelisation/tier2.preview.puml` (+ `.svg`, `.png`) — proposed classes.
- `doc/Modelisation/tier2_solve.preview.puml` (+ `.svg`, `.png`) — model build and solve flow.

**Decisions made:**
none

**State of known issues:**
- Open: OR-Tools version not checked yet (the Maven Central lookup was denied); pinned during Build when Gradle resolves it.
- Open: adjacency switches per biome or per forbidden pair (see Next steps).
- Open: one region per biome affects the player experience; to be revisited with the extra-region pool.

**Next steps:**
1. The user validates the diagrams and file list, and picks the adjacency switch granularity.
2. Build phase: agree the seams under test.

## 2026-11-21 20:40 — Increment 1 (foundation) — Phase: Report

**Status:** validated

**Pending documents:** .claude/workflow/worldgen/STATE.md, .claude/workflow/worldgen/NEEDS.md

**Phase & Gate:** Commits validated by the user. Report written; gate: the user validates it, then the closing commit `chore(workflow): close increment 1` adds STATE.md and NEEDS.md. No push: the repository has no remote yet.

**What changed:**
- Standalone repository with a pure-Java 21 `core` module (commits `8f76bd7`..`5d6b4eb` on `increment-1-foundation`).
- Graph model, schema reader/writer, legacy importer; the current 66-biome graph lives in `graphs/biome-graph.json`.
- Tier 1 static checks: on the current graph every check passes, R_lb = 23, R at 60% fill = 30 (`./gradlew :core:tier1 --args="graphs/biome-graph.json"`).
- `NEEDS.md` rows 1 (graph file loads, fails loudly) and 2 (Tier 1) marked met.
- 84 tests, 0 failures.

**Decisions made:**
none (design decisions live in doc/design.md; no ADR written this increment)

**State of known issues:**
- Open: the CP-SAT scale at R = 30 (about 2 800 hexes × 66 biomes) is unmeasured; it decides whether the design is viable.
- Open: `W_max` value and the width encoding are undecided (doc/design.md, open questions).
- Open: the planarity check uses only Euler's edge bound.
- Open: `/setup-matt-pocock-skills` not run here, so code-review did not run in Review.
- Open: no remote; the user creates it later under the same account as the mineutze repository.

**Next steps:**
1. The user validates this report.
2. Closing commit `chore(workflow): close increment 1`.
3. Increment 2, when the user starts it: CP-SAT feasibility model (Tier 2) at R = 30, which also measures the solver scale.

**CLAUDE.md update suggestions:**
- `Run tests with ./gradlew --max-workers=4 :core:test; keep at least 4 logical cores free.`
- `Tier 1 on the mod graph: ./gradlew :core:tier1 --args="graphs/biome-graph.json".`
- `graphs/biome-graph.json must equal the import of core/src/test/resources/legacy/biome-graph.json until the legacy file is retired; StaticCheckerTest enforces it.`
- `Never write absolute paths or user folder names into committed files.`

## 2026-11-21 20:39 — Increment 1 (foundation) — Phase: Commit

**Status:** validated

**Pending documents:** doc/Modelisation/Packages/_overview.puml

**Phase & Gate:** Review findings F1–F6 accepted by the user and applied (84 tests, 0 failures; Tier 1 unchanged: R_lb = 23, fill radius 30). Commits made on branch `increment-1-foundation`, not pushed; diagrams regenerated with DocGeneration; design preview deleted. Gate met; the user validates.

**What changed:**
- `8f76bd7` chore: set up the standalone Gradle project (adds `.gitattributes` forcing LF, review F1).
- `77452df` docs: add the biome graph worldgen design.
- `c424917` feat(graph): add the biome constraint graph model (`BiomeGraph` builds its indexes once, F5; `GraphRuleException`, F6).
- `ad9f362` feat(io): read and write the graph file (parser loops and constants, F2; sorted key list, F3; extracted loop bodies, F4).
- `6a1f460` feat(io): import the mineutze-worldgen graph.
- `4e61ac0` feat(hex): convert block sizes to hex counts.
- `43104c3` feat(tier1): add the static graph checks (extracted loop body, F4).
- `5d6b4eb` docs: generate class diagrams for the core module.

**Decisions made:**
none

**State of known issues:**
- Open: the CP-SAT scale at R = 30 is unmeasured (increment 2).
- Open: no remote yet; the user creates it later under the same account as the mineutze repository.

**Next steps:**
1. The user validates the commits.
2. Report phase: final entry, then the closing commit `chore(workflow): close increment 1` with STATE.md and NEEDS.md.

## 2026-11-21 20:01 — Increment 1 (foundation) — Phase: Review

**Status:** validated

**Pending documents:** none

**Phase & Gate:** Build validated by the user. Per-file review dispatched to one agent per file; every agent stopped on the account usage limit before reporting, so the file-local and cross-file review were done inline over all 53 files instead. code-review not run: `/setup-matt-pocock-skills` has not been run in this repository. Gate: the user accepts or rejects each finding.

**What changed:**
none

**Decisions made:**
none

**State of known issues:**
- Open: F1 committed-graph test breaks on a fresh clone with `core.autocrlf=true` (set globally on this machine): checkout turns the LF graph file into CRLF.
- Open: F2 `MinimalJsonParser` keeps two `while (true)` loops and the magic numbers 4 and 16 from the ported code.
- Open: F3 unknown-field error lists `Set.of` keys, whose order changes per JVM run.
- Open: F4 loop bodies not extracted in `PlanarityCheck.groupFrom` and `MinimalJson.writeObject`/`writeArray`.
- Open: F5 `BiomeGraph.allowedNeighbours` rebuilds the neighbour index on every call.
- Open: F6 `GraphFormatException` also reports model rules (GraphIntegrity), not only file format.

**Next steps:**
1. The user accepts or rejects F1–F6.
2. Apply the accepted fixes, rerun the tests, then the Commit phase.

## 2026-11-21 18:19 — Increment 1 (foundation) — Phase: Build

**Status:** validated

**Pending documents:** graphs/biome-graph.json

**Phase & Gate:** Seams agreed by the user (seven). Every agreed seam has a passing test, each written red first: 84 tests, 0 failures. Gate met; the user validates before Review.

**What changed:**
- `settings.gradle`, `gradle.properties`, `core/build.gradle`, Gradle wrapper 8.13, `.gitignore`, `LICENSE` — standalone Java 21 project, core module only; tasks `tier1` and `importLegacyGraph`.
- `core/src/main/java/biomegraph/graph/` — graph model (BiomeId, WidthRange, ShapeProfile with CompactShape/ElongatedShape, Requirement, BiomeNode, AllowedPair, BiomeGraph, GraphFormatException) plus GraphIntegrity, which rejects unknown names, duplicates, self pairs and the reserved border id.
- `core/src/main/java/biomegraph/io/` — MinimalJson and MinimalJsonParser (ported, pretty and stable output), GraphSchema, JsonFields, GraphReader, GraphWriter, LegacyGraphImporter, LegacyRequirementText, ImportCommand (seams 1–3).
- `core/src/main/java/biomegraph/hex/` — HexUnits, HexCountRange, HexagonMap, Perimeter (seam 4).
- `core/src/main/java/biomegraph/tier1/` — HexGraph, DepthMap, 8 graph checks, 4 radius checks, RadiusSearch, Tier1Report, StaticChecker, Tier1Command (seams 5–7).
- `core/src/test/` — tests per seam; `core/src/test/resources/legacy/biome-graph.json` is the old graph used as importer input.
- `graphs/biome-graph.json` — the imported current graph in the new schema: 66 biomes, 443 allowed pairs, 9 border oceans.

**Decisions made:**
none

**State of known issues:**
- Resolved: Tier 1 on the imported graph gives every check passing, R_lb = 23, R at 60% fill = 30, matching the scratch-script run. The import is byte-identical across two separate JVM runs.
- Open: classes added beyond the validated diagram, for Review: GraphIntegrity, GraphSchema, JsonFields, LegacyRequirementText.
- Open: the importer rejects old requirement text that mixes "and" with "or", uses an edge count other than 1, or uses groups; the current graph has none of these.
- Open: the CP-SAT scale at R = 30 is unmeasured (increment 2).

**Next steps:**
1. The user validates the Build phase.
2. Review: per-file review, architecture pass, and code review against the empty repository with NEEDS.md as the spec (code-review needs `/setup-matt-pocock-skills` run once in this repository).

## 2026-11-21 18:10 — Increment 1 (foundation) — Phase: Build

**Status:** validated

**Pending documents:** .claude/workflow/worldgen/STATE.md

**Phase & Gate:** Spec validated by the user (diagram, file list, and choices: unordered pairs replace a symmetry check, Euler-bound planarity only, importer shape defaults, scratch-script numbers as the Tier 1 pass mark). Build gate first step: the user agrees the seams under test, listed below. Not met yet.

**What changed:**
none

**Decisions made:**
none

**State of known issues:**
- Open: the CP-SAT scale at R = 30 is unmeasured (increment 2).

**Next steps:**
1. The user agrees the seams: (1) GraphReader rejects malformed files, naming biome and field; (2) GraphWriter output reads back equal; (3) LegacyGraphImporter converts old-format fixtures (any-of requirement text, ocean border, beach elongated); (4) HexUnits, HexagonMap and Perimeter return the table values; (5) each GraphCheck and RadiusCheck fails on its own broken fixture and passes on a valid one; (6) RadiusSearch finds R_lb and the fill radius, including a non-monotonic case; (7) acceptance: the imported current graph has no violations, R_lb = 23, fill radius = 30.
2. Create branch `increment-1-foundation`, Gradle skeleton, then red/green per seam in that order.

## 2026-11-21 17:49 — Increment 1 (foundation) — Phase: Spec

**Status:** validated

**Pending documents:** doc/Modelisation/foundation.preview.puml, doc/Modelisation/foundation_preview.svg

**Phase & Gate:** NEEDS.md validated by the user. Class diagram and file list drafted; gate: the user validates them. Not met yet.

**What changed:**
- `doc/Modelisation/foundation.preview.puml` (+ rendered `.svg`, `.png`) — proposed classes for the core module: graph model, JSON reader/writer, legacy importer, hex units, Tier 1 checks.

**Decisions made:**
none

**State of known issues:**
- Open: the planarity check is limited to the Euler edge bound this increment (a full planarity test is deferred).
- Open: the CP-SAT scale at R = 30 is unmeasured (increment 2).

**Next steps:**
1. The user validates the diagram and file list.
2. Build phase: agree the seams under test, then red/green per seam.

## 2026-11-21 10:04 — Increment 1 (foundation) — Phase: Spec

**Status:** validated

**Pending documents:** .claude/workflow/worldgen/NEEDS.md, doc/design.md

**Phase & Gate:** NEEDS.md created after a grilling round with no open questions left (Q1–Q11 answered or accepted). Gate: the user validates NEEDS.md before the increment's class diagram and file list are drafted. Not met yet.

**What changed:**
- `.claude/workflow/worldgen/NEEDS.md` — created: what and why, the decisions from the grilling, eight expected outputs.
- `doc/design.md` — copied from the old modpack repository; updated for 100-block hexes, the ocean-only border list, any-of requirements, a deterministic work budget `W_max` instead of seconds, UNKNOWN as not shippable, and no retry at generation time.

**Decisions made:**
none

**State of known issues:**
- Open: the CP-SAT scale at R = 30 (about 2 800 hexes × 66 biomes) is unmeasured; it decides whether the design is viable (increment 2).
- Open: the value of `W_max` and the width encoding are still to decide (doc/design.md, open questions).

**Next steps:**
1. The user validates NEEDS.md.
2. Draft the increment 1 class diagram and file list: core module, graph schema and loader, importer for the old graph, Tier 1 static checks.
3. The user validates the diagram and file list.
