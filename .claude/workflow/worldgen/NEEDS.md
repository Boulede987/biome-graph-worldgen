# Biome Graph Worldgen

## 1. What & Why

A standalone NeoForge mod that generates the Overworld's biome layout as a finite hex map in an endless border ocean, driven by an editable biome graph. Every graph edit is checked before it ships: static checks, an exact solver proof, then seed testing. Every seed yields a valid world, and the same seed always yields the same world. The mod is distributed on its own and replaces the mineutze-worldgen pipeline, whose local search could not tell an impossible graph from a missed solution. The agreed design and its decisions are in `doc/design.md`.

## 2. Expected Outputs

| Requirement | Indicator | Status |
|---|---|---|
| The graph file loads against its schema and fails loudly on bad data | Tests reject each malformed case with a message naming the biome and field; the importer converts the current 66-biome graph | met |
| Tier 1 static checks give a verdict per check and `R_lb` | On the current 66-biome graph: every check passes, `R_lb` = 23, R at 60% fill = 30 | met |
| Tier 2 CP-SAT gives SAT, UNSAT with the conflicting rules, or UNKNOWN | A known-impossible test graph returns UNSAT naming its rules; the current graph returns SAT at the chosen R | not started |
| The generator turns a seed into a world deterministically | Identical world hashes for fixed seeds across separate JVM runs | not started |
| An independent validator checks every generated world | 0 violations on every generated world | not started |
| Tier 3 seed fuzzing reports violations, budget overruns, 99th-percentile time and diversity | Report on N seeds at the chosen R; 0 violations and 0 overruns required to ship | not started |
| The mod places the world in Minecraft 1.21.1 under NeoForge | A new world in the game shows the generated layout | not started |
| The graph editor shows the cost of each edit | Editor displays R_min, fill, depth changes and status per edit | not started |
