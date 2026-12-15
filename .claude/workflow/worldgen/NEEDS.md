# Biome Graph Worldgen

## 1. What & Why

A standalone NeoForge mod that generates the Overworld's biome layout as a finite hex map in an endless border ocean, driven by an editable biome graph. Every graph edit is checked before it ships: static checks, then either a world found by the builder or a proof naming the conflicting rules, then seed testing. A graph with neither (UNKNOWN) is not shippable. Every seed yields a valid world, and the same seed always yields the same world. The mod is distributed on its own and replaces the mineutze-worldgen pipeline, whose local search could not tell an impossible graph from a missed solution. The agreed design and its decisions are in `doc/design.md`.

## 2. Expected Outputs

| Requirement | Indicator | Status |
|---|---|---|
| The graph file loads against its schema and fails loudly on bad data | Tests reject each malformed case with a message naming the biome and field; the importer converts the current 66-biome graph | met |
| Tier 1 static checks give a verdict per check and `R_lb` | On the current 66-biome graph: every check passes, `R_lb` = 23, R at 60% fill = 30 | met |
| Tier 2 finds a valid world for a graph with the seeded builder, or reports UNKNOWN when the 60 s editor-check budget (at most 6 workers) runs out | Known-solvable test graphs give a world the independent validator accepts; the current 66-biome graph is run at R = 23, 26 and 30 and its result reported. Met on the test graphs alone; a missing world for the current graph means editing the graph, not the tool | met |
| A biome may appear as several regions, and every biome appears at least once; a region is a connected patch of one biome, and each region obeys its biome's size, shape and required-neighbour rules | A test graph with no world under one region per biome builds a world the validator accepts; the probe reports the region count per biome; the current 66-biome graph is run at R = 23 and R = 30 and its result reported (a missing world is reported, not a failure of this row) | met |
| Tier 2 proves a graph impossible and names the conflicting rules, using CP-SAT on relaxations of the problem | Known-impossible test graphs return UNSAT naming a minimal set of their rules within 60 s (at most 6 workers); a feasible relaxation is reported as "no proof"; the current 66-biome graph is run at R = 23 and R = 30 and its result reported ("no proof" is reported, not a failure of this row) | met |
| The builder never leaves a hex that no biome may fill, and a failed build names the biomes around each hole it leaves | The hole report finds 0 holes with no legal filler on the current 66-biome graph at R = 30, seeds 0-4; the build result is reported (a missing world is reported, not a failure of this row) | replaced by the full-map builder, which cannot leave holes |
| The builder searches a map where every hex always holds a biome, so it cannot leave holes; it replaces region growth, local repair, hole filling and hole clearing | Same time limit as the old builder: loose witness graphs at R = 20 (12 graphs, 3 seeds, 44 s) build at least 33 of 36, exact witness graphs at R = 12 (10 graphs, 3 seeds, 18 s) at least 19 of 30; a seed gives identical world hashes across separate JVM runs | met (34/36 and 21/30; DeterminismTest) |
| An edited graph gets a valid world by repairing the previous graph's valid world, within 2 minutes on at most 6 threads | Random edits of 1 to 5 changes to the current 66-biome graph, each change one of: forbid a pair the world uses, narrow a size range, tighten a shape limit, add a biome; starting from its saved valid worlds at R = 40: at least 9 of 10 repaired within 2 minutes; a failed repair names the rules still broken | met (10/10, slowest 3.1 s; 2 edits broke no rule) |
| A graph ships only with at least one saved valid world | A graph with no saved valid world is reported as not shippable, whatever its other checks say | met (tier2 reports SHIPPABLE / NOT SHIPPABLE from the saved worlds) |
| The generator, the same builder as Tier 2, turns a seed into a world deterministically | Identical world hashes for fixed seeds across separate JVM runs | met |
| An independent validator checks every generated world | 0 violations on every generated world | met |
| Tier 3 seed fuzzing reports violations, budget overruns, 99th-percentile time and diversity | Report on N seeds at the chosen R; 0 violations and 0 overruns required to ship | not started |
| The mod places the world in Minecraft 1.21.1 under NeoForge | A new world in the game shows the generated layout | not started |
| The graph editor shows the cost of each edit | Editor displays R_min, fill, depth changes and status per edit | not started |
