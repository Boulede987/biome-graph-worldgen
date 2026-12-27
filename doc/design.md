# Biome Graph World Generation — Design

As of 2026-12-20. Tier 1, the Tier 2 builder (several regions per biome), the Tier 2 conflict search, the per-seed generator and a first Minecraft integration (placeholder terrain) are implemented; Tier 3, border jitter and terrain shaping are not.

> **For a Claude instance picking this up:** this is the agreed design for a seeded hex-world generator driven by an editable biome constraint graph. All decisions in "Decisions" and "Shape constraints" were confirmed by the user. Remaining choices are listed under "Open questions". The user wants no coding until they ask for it.

## Problem and goals

A world generator must turn an editable biome graph and a seed into a valid hex world every time, and every graph edit must be checked for breakage before it ships.

- **Input:** a graph of biomes with constraints (allowed and forbidden neighbors, required neighbors, size range as a width in blocks, optional max width in blocks, shape profile) plus a seed.
- **Output:** a hexagonal world of 100-block-wide hexes where every biome appears at least once and every constraint holds.
- **Seeds:** the same seed always gives the same world; different seeds give visibly different worlds.
- **Scale:** dozens of biomes, many links, edited often.

Two separate questions drive the design:

1. **Satisfiability:** does at least one valid world exist for this graph?
2. **Generator completeness:** does the generator find a valid world for every seed, within the time budget?

## Vocabulary (2026-12-26)

- **Player world:** a Minecraft save, made by the player from a seed.
- **Library world:** a layout shipped in the graph pack (`worlds/` folder), which the generator starts
  from. Called "saved world" before increment 12; older entries of this document and of the workflow
  files keep that name.
- **World map:** a player world's final biome map, its layout plus the shaped borders and the spawn
  hex, as its chunks read it; since increment 13 also each hex's relief.
- **Relief** (increment 13): a biome's 3D terrain form, a density function with an id. Distinct from
  the **region shape**, the 2D outline of a biome's region on the map.
- **Relief blending:** the transition from one relief to the next across a region border.

## Decisions

| Topic | Decision |
| --- | --- |
| Regions per biome | A biome may appear as several regions; every biome appears at least once. A region is a connected patch of one biome, and size, shape and required-neighbour rules apply per region. Two copies of a biome that touch form one region and are checked as one; the builder prices copies that touch by the rules of their union, so a world with touching copies is never valid. |
| Region count | One region per biome, then copies of uniformly drawn biomes until the region minima reach a copy fill share of the map (0.8 for the editor check), drawn per seed (decided 2026-11-29). The builder probe (2026-11-22) showed one region per biome leaves holes unfilled. No cap on copies. |
| Required adjacency | "A must touch Y" applies to **every** A region. |
| Map coverage | Every hex inside the map holds a real biome. No gaps. |
| Outside the map | `border_deep_ocean`: a built-in, endless filler. Its allowed-neighbor list is editable and defines which biomes may sit on the border. It starts legal next to every ocean and deep ocean type, and nothing else (decided 2026-11-16). |
| Deep ocean variants | `deep_ocean`, `deep_cold_ocean`, `deep_frozen_ocean`… are normal biomes. They may appear anywhere, including inside the map. |
| Map shape | Hexagon of radius R. |
| World size | Derived from the graph, not set by hand. One fixed R per graph version; every seed uses it. |
| Size limit | A step budget per builder stage, never wall-clock seconds, so a seed builds the same world on every machine. Wall-clock time is measured and reported only. The largest usable R is measured, not configured. |
| Budget exhausted | No retry. At edit time a Tier 2 search with no witness makes the graph not shippable; at generation time the seed fails loudly. Tier 3 must show zero overruns (decided 2026-11-21). |
| Hex units | One hex is 100 blocks wide (decided 2026-11-16; the old pipeline's fine cell). All size constraints convert to hex counts at load time. Validation works in hex units only. |
| Required adjacency form | A requirement is a list of alternatives: "A must touch one of {Y, Z}". The current graph needs it (beach must touch ocean or lukewarm_ocean). |
| Shapes | Biomes are `compact` (no tendrils) by default; beaches are `elongated`. See "Shape constraints". |
| Graph file | A new schema: widths in blocks, requirements as lists of alternatives, optional per-edge blend width. A one-time importer converts the old `biome-graph.json`; `selfAdjacencyLimit` is dropped (decided 2026-11-21). |
| Code layout | Java package `biomegraph`, mod id `biomegraphworldgen`. A pure-Java `core` module first; the NeoForge `mod` module comes with the Minecraft integration (decided 2026-11-21). |
| Licence | Apache 2.0 (decided 2026-11-21). |

## Graph model

The graph is a data file (JSON or YAML) with a schema, so every edit is diffable and testable.

**Per biome:**

- `id`
- `size_m2: [min, max]` per region
- `max_width_m` (optional)
- `shape`: `compact` (default) or `elongated`, with optional per-biome thresholds
- `allowed_neighbors`: list of biome ids. Adjacency is symmetric; an asymmetric entry is rejected or normalized.
- `required_neighbors`: list of biome ids. Must be a subset of `allowed_neighbors`.

**Built-in node `border_deep_ocean`:** no size, not counted in "every biome at least once", cannot be deleted. Only its neighbor lists are editable. Every border hex of the map touches it, so the rules toward it use the same mechanism as any other pair.

**Hex geometry:** one hex is 100 blocks across corners (≈ 86.6 across flats, side 50, area ≈ 6 495 blocks²).

**Conversion to hex units:**

- size → a biome of width W blocks covers `(W / 100)²` hexes, so a range covers `ceil((min / 100)²) .. floor((max / 100)²)` hexes (as the old pipeline's `ClusterSizeModel`). Example: 300–700 blocks → 9..49 hexes.
- max width → `floor(max_width / 86.6)` hexes across.

**Depth:** depth(b) = shortest path length from `border_deep_ocean` to b in the allowed-adjacency graph. A biome of depth d can only occupy hexes at distance ≥ d from the outside, because every step inward either stays in the same biome or crosses an allowed pair.

## Shape constraints

Every region has a shape profile: `compact` (default, no tendrils) or `elongated` (beaches). Both are measured with two metrics the solver can encode as linear constraints.

**Metrics:**

- **Perimeter P:** number of hex edges between the region and anything else, including `border_deep_ocean`. Edges to the outside count, so a region cannot hide a tendril along the map border.
- **Perimeter ratio:** `P / P_min(n)`, where `P_min(n) = 2 · ceil(sqrt(12n − 3))` is the smallest perimeter any n-hex region can have. A round blob scores 1.0. A straight line of n hexes has `P = 4n + 2`, the largest possible.
- **Same-biome neighbors:** for each hex of the region, how many of its 6 neighbors belong to the same region.

| n hexes | P_min | Round blob | Straight line |
| --- | --- | --- | --- |
| 7 | 18 | 1.00 | 1.67 |
| 19 | 30 | 1.00 | 2.60 |
| 37 | 42 | 1.00 | 3.57 |

**Profiles:**

| Profile | Rule | Blocks |
| --- | --- | --- |
| `compact` | perimeter ratio ≤ `max_perimeter_ratio` (start at 1.5) | snakes and long thin arms |
| `compact` | every hex has ≥ 2 same-region neighbors, for regions of ≥ 3 hexes | one-hex spurs and dangling tips |
| `elongated` | width ≤ `max_width` hexes | blobs |
| `elongated` | perimeter ratio ≥ `min_perimeter_ratio` | short stubby regions |

Thresholds are per biome, with a global default. Both rules are hard limits. Inside those limits, the generator's random objective also adds a small bonus for low perimeter on compact regions, so worlds lean toward natural blobs rather than sitting at the limit.

**Effects on validation:**

- Tier 1, elongation possible: an elongated biome needs at least one region size n in its range where `(4n + 2) / P_min(n)` reaches its `min_perimeter_ratio`. A 1–2 hex beach can never be elongated.
- Tier 1, tighter boundary capacity: a compact region of n hexes has at most `max_perimeter_ratio · P_min(n)` boundary edges, which caps how many distinct biomes it can touch.
- Tier 2: P is a sum of edge indicators (one per adjacent hex pair that crosses the region's boundary), so both ratio limits are linear. The neighbor rule is `x[h,r] → Σ x[n,r] ≥ 2` over the 6 neighbors.
- Tier 3: report the distribution of perimeter ratios per biome, to tune thresholds by eye against rendered worlds.

**Border interaction:** border biomes can no longer form a 1-hex-wide ring unless they are elongated. Compact border regions must bulge inward, so they use more hexes than the `6R` border ring. The static budget check keeps counting only the ring (still a valid lower bound); Tier 2 finds the real cost.

Later, finer metrics (convex hull fill, bounding ellipse ratio) can be checked in the validator and fuzz reports only, since they are not linear.

## World size

The world radius R is derived from the graph: the smallest R that works, plus slack for variety, capped by the time budget.

A hexagon of radius R has `3R(R+1) + 1` hexes, and its border ring has `6R` hexes.

| R | Total hexes | Across flats (blocks) | Border hexes |
| --- | --- | --- | --- |
| 10 | 331 | ≈ 1 820 | 60 |
| 20 | 1 261 | ≈ 3 550 | 120 |
| 23 | 1 657 | ≈ 4 070 | 138 |
| 30 | 2 791 | ≈ 5 280 | 180 |

First Tier 1 run on the current graph (2026-11-16, 66 biomes, border legal next to the 9 ocean types): all checks pass, sum of minimum hexes 1 618, `R_lb` = 23, R at 60% fill = 30.

**Finding R:**

1. **`R_lb` (static, instant):** the smallest R that passes the budget, border, depth reach and depth room checks (see Validation). Below it, no world exists.
2. **`R_min` (builder):** run the Tier 2 search at R = `R_lb`, `R_lb + 1`, … until it finds a world.
3. **Chosen R:** the smallest R ≥ `R_min` where `fill = Σ min_hexes / total_hexes` ≤ the fill target (start at 60%). At `R_min` the graph barely fits, so every seed would give nearly the same world.
4. **`R_max` (measured):** the largest R where Tier 3 shows zero budget overruns under the step budgets and an acceptable 99th-percentile wall-clock time. If chosen R > `R_max`, the graph is broken.

**Feasibility is not monotonic.** A world at R does not guarantee one at R + 1. Example: the only border biome has a max region size of 24 hexes and must wrap the ring. That works at R = 4 (24 border hexes) and fails at R = 5 (30). Tier 2 must check the R actually chosen.

## Validation tiers

Every edit runs three tiers: instant necessary checks, then a world found by the builder, then statistical seed testing.

```
ON EACH GRAPH EDIT
  Graph edit ─▶ Tier 1 static ─▶ Tier 2 builder search ─▶ Choose R ─▶ Tier 3 fuzz
                (ms, R_lb)       (≤ 60 s, witness seed)   (fill ≤ target)  (N seeds, CI)
                                                      │
                                                      │ chosen R
AT GENERATION TIME                                    ▼
  Seed ─▶ Builder (step budgets) ─▶ Validator (independent) ─▶ World
                 │
                 └─▶ budget exhausted: fail loudly (no retry)
```

The chosen R from the edit-time pipeline is the only thing runtime needs; the same builder runs in both rows.

### Tier 1: static checks (milliseconds)

Necessary conditions. A failure means the graph is broken for certain; passing all of them does not prove it works.

| Check | Fails when |
| --- | --- |
| Quantization | a size range contains no whole hex count |
| Width | max width converts to less than 1 hex |
| Symmetry | A allows B but B forbids A |
| Required ⊆ allowed | A must touch Y, but A–Y is forbidden |
| Reachability | a biome has infinite depth (cannot be reached from `border_deep_ocean`) |
| Border | `border_deep_ocean` has no allowed neighbors, or a biome that must touch it is not in that list |
| Border loop | border biomes cannot form a ring: no allowed pair among them to alternate, and none whose max region size holds all `6R` border hexes |
| Planarity | the required-adjacency graph, including `border_deep_ocean`, is not planar (e.g. 5 biomes that must all touch each other) |
| Boundary capacity | a region of max n hexes must touch more distinct biomes than its outline can hold (1 hex has 6 neighbors; compact regions are capped by their perimeter ratio) |
| Elongation possible | an elongated biome has no size in range that can reach its `min_perimeter_ratio` |
| Budget | `Σ min_hexes > 3R(R+1) + 1` |
| Depth reach | depth(b) > R + 1 for some biome |
| Depth room | for some k, the hexes at distance ≥ k from the outside cannot hold the min sizes of all biomes of depth ≥ k |

The size-dependent checks (border loop, budget, depth reach, depth room) are run for increasing R to produce `R_lb`.

### Tier 2: builder search (up to 60 seconds)

Tier 2 looks for one valid world at the chosen R. The world itself is the proof that the graph works. CP-SAT from scratch could not find one at any measured size (see "Tier 2 scale" below), so the witness comes from a seeded constructive builder, the same code the generator runs.

**Builder (one seed, one attempt).** A full-map search, adopted from the 2026-12-13 finding below.
The map starts full (one random patch per biome, grown until no hex is free) and stays full. Regions
stay connected after every move; the cost never measures connectivity. Simulated annealing lowers one
cost that counts every broken rule:

| Broken rule | Cost |
| --- | --- |
| forbidden contact, or two regions of one biome touching | 4 per hex edge |
| two regions of one biome touching, priced as the one region they form | size, perimeter and thin-hex costs of their union, per touching pair (thin hexes counted as in the two parts) |
| non-border biome on the rim | 4 per hex |
| region size outside its biome's range | 2 per hex of gap |
| perimeter above the shape limit | 1 per side |
| thin hex | 2 |
| unmet requirement | 10 |
| biome with no region | 50 |

| Move | Share |
| --- | --- |
| one hex changes region | 95 % |
| two regions swap biomes, or a region takes another biome | 4.4 % |
| split a region in two | 0.2 % |
| merge a region into a neighbour | 0.2 % |
| relocate a region: a neighbour absorbs it, it reappears cut from another region anywhere | 0.2 % |

Cooling runs from temperature 3.0 to 0.05, then short reheats (0.5 to 1.7) restart from the best map
and keep the result only when no worse. Every budget counts moves per hex, never time, and one seed
draws from one `SplittableRandom` (acceptance uses `StrictMath`), so a seed builds the same world in
every run and on every machine. The search stops at zero cost; the independent validator then checks
the world, and a zero-cost world it rejects is a bug and throws.

**Repair.** The same search started from a library world instead of a random patch map, with no
cooling, only reheats. Repair seed s starts from library world s mod (number of library worlds).
Biomes deleted from the graph are replaced first: each patch of a deleted biome takes, as a whole,
the biome still in the graph that shares the most edges with it (ties in graph order); a patch whose
neighbours are all deleted waits for the next pass. A neighbour's biome is used rather than ocean,
which may be allowed beside none of the patch's neighbours. The validator reports a deleted biome as
its own rule (DELETED_BIOME, with its hex count) and checks nothing else in that world.

**Library worlds.** A graph file `<dir>/<name>.json` keeps its valid worlds in `<dir>/worlds/<name>/`,
one `world-<hash>.txt` per world (radius line, then one biome id per hex). A graph with no saved valid
world is not shippable. The editor check (`tier2` command) reads the graph and its library worlds:

1. Each invalid library world is repaired from itself (6 threads, 120 s cap each), and its repair
   replaces its file. A world the repair cannot fix, or one using only deleted biomes, is deleted and
   a world of its radius is built from an open map in its place (60 s cap). The folder then holds
   worlds for the current graph only, and no later check pays again for a world it cannot fix.
2. At least one library world valid: shippable, done.
3. None: build from scratch at the chosen radius (6 threads, 60 s cap); a built world is saved.
4. Neither repair nor build finds a world: the conflict search below runs.

**Editor check.** Up to 6 threads take seeds 0, 1, 2… in order under the wall-clock cap. The witness
is the lowest seed that builds, so it does not depend on the thread count unless the cap cuts the
search short. Seeds above the best found are stopped early. When no seed builds, the broken rules of
the closest seed are shown, cut-off seeds included.

| Result | Meaning | Editor shows |
| --- | --- | --- |
| Witness | a world exists (the world is the proof) | ok, plus R, the witness seed and its world hash |
| No witness | no seed built within the cap | not shippable, with the rules the closest seed broke. Never shown as ok. |

A failed search does not prove the graph impossible. When the builder finds no world, the **conflict search** runs with its own budget (60 s, at most 6 workers; `solver` module, so the generator ships without OR-Tools).

**Relaxation.** CP-SAT solves a model without hex positions. Per biome: number of regions k, total area A, sides inside the biome, sides on the map edge, rim hexes, depth (distance of its closest hex from the outside); per biome pair: lattice edges between them and whether they touch. Identities every world satisfies tie these together (each hex has 6 sides; each lattice edge lies inside one biome, between two, or on the map edge). Six families of necessary conditions follow, each constraint tied to a graph rule guarded by that rule's switch:

| Family | Condition |
| --- | --- |
| Cover | k regions hold between k · min and k · max hexes; the areas sum to the map |
| Depth | a biome off the rim touches a biome nearer the outside; biomes at depth ≥ d fit in the hexes that far inside |
| Border ring | only border-legal biomes sit on the rim; one rim biome needs a region holding the whole ring, several need two of them touching |
| Contact | forbidden pairs share no edge; each region of a biome has an edge toward one alternative of each requirement (its own biome as an alternative counts its inner edges, as the validator accepts a same-biome neighbour) |
| Capacity | each region needs an outline edge per distinct neighbour its requirements force; touching pairs ≤ 3 · (regions + 1) − 6 |
| Edge balance | a biome's outline lies between a concave lower bound of its regions' smallest outlines (k − 1 regions at the smallest size, one holding the rest) and its shape limit (concave majorant lines, linear in A and k) |

Every constraint holds in any valid world, so an infeasible model proves the graph impossible at that radius. A feasible model proves nothing. A test fixes the counts of builder worlds into the model and requires it feasible.

**Rules** (the words a conflict is named in): each biome's size range, each forbidden pair, each requirement, each biome's shape, each non-border biome's border legality. The radius has no switch. Any number of copies is allowed, so a conflict holds whatever the copy fill or seed.

**Search.** (1) Every rule on, up to 6 workers. (2) If infeasible, every rule off: still infeasible means the map is too small whatever the rules (e.g. more biomes than hexes), reported as such. (3) Otherwise every rule as an assumption, one worker (CP-SAT allows no more with assumptions), giving a core. (4) Deletion: drop each core rule in rule order and keep it out when the rest still conflicts. A test that runs out of budget keeps its rule, and the set is reported as possibly not minimal. The budget counts model building as well as solving. The radius must be at least 1. The output is "impossible: [rules]", "impossible at this radius whatever the rules" or "relaxation feasible: no proof". Near the end of the budget a solve may end INFEASIBLE in one run and UNKNOWN in another, so the reported set and its minimal flag can differ between runs there. The full hex model is kept on the `tier2-cpsat-parked` branch.

**Current graph (2026-12-01):** relaxation feasible at R = 23 (6.9 s) and R = 30 (37.5 s, model building included), so no proof either way; the builder still finds no world (24 and 14 seeds in 60 s). The relaxation counts edges but not where hexes sit, and the gaps between regions that may not touch are a matter of placement.

**Current graph (2026-11-22):** no seed built at R = 23 or R = 30. After growth, about 300 hexes stay unclaimed, mostly hexes between two regions that may not touch; repair cannot fill them without breaking shape or adjacency. With one region per biome, each such gap needs a buffer biome that may not have a region nearby.

**Current graph with copies (2026-11-29):** still no seed built, 0 of 5 seeds at each setting, editor-check step budgets. At R = 23 the region minima (1 618 hexes) already exceed 0.9 of the 1 657 hexes, so no copy is drawn at copy fill 0.7 to 0.9. At R = 30 (2 791 hexes), copy fill 0.7, 0.8 and 0.9 draw 79–82, 89–93 and 102–104 regions. Every failure ends with hexes still unclaimed and no other violation reported: 45–99 at R = 23; at R = 30, 73–111 at copy fill 0.7, 65–145 at 0.8 and 110–144 at 0.9. The highest copy fill leaves the most hexes unclaimed.

#### Tier 2 scale: first measurement and options (2026-11-21)

The first full model (one region per biome, flow connectivity, exact shape bounds) returned UNKNOWN on the current 66-biome graph at every measured radius, with a budget of 600 deterministic units per solve:

| R | Workers | Result | Wall time | Variables | Constraints |
| --- | --- | --- | --- | --- | --- |
| 23 | 1 | UNKNOWN | 1079 s | 1 173 883 | 2 845 171 |
| 23 | 6 | UNKNOWN | 1037 s | 1 173 883 | 2 845 171 |
| 26 | 1 | UNKNOWN | 1110 s | 1 513 327 | 3 666 799 |
| 26 | 6 | UNKNOWN | 1140 s | 1 513 327 | 3 666 799 |

R = 30 was not measured: the run was stopped when the machine ran low on memory. A deterministic budget is shared across workers, so this run cannot show what parallel workers would add.

Options kept open, none chosen yet:

- **A. Profile the model.** Count variables and constraints per constraint family and read the CP-SAT search log, to split presolve time from search time and find the dominant family.
- **B. Shrink the model.** Replace flow connectivity with lazy cuts: solve, find a disconnected region, forbid that split, and solve again. Replace exact internal-edge counting in the shape bound with a cheaper proxy. Likely large gain; changes the validated encoding.
- **C. Two-level solve.** Solve on a coarse lattice (for example hexes twice as wide), then refine each coarse cell. Larger redesign.
- **D. Warm start.** Give CP-SAT a layout from a fast heuristic as a solution hint, so it confirms or repairs it. Helps SAT answers only; does not help prove UNSAT.

Profile results (option A, R = 23, `ModelProfileCommand`, 2026-11-22):

- CP-SAT runs a single sequential worker whenever assumptions are present ("assumptions are not supported in multi-thread"). Every Tier 2 solve so far used one worker, whatever the setting.
- Model size by family: cells 99 318 variables; connectivity 776 292 variables and 1 552 650 constraints (66% of variables); shape 289 026 variables and 680 075 constraints; adjacency 592 428 clauses; size and requirements are small.
- Presolve takes about 64 s. In 46 deterministic units of search, CP-SAT reached only 103 conflicts and no solution. The LP relaxation carries 776 358 columns, mostly flow variables.

Two-pass solve (2026-11-22): the first pass now enforces every rule without assumptions, so all workers run; assumptions are used only to name the conflict after INFEASIBLE. At R = 23 with 6 workers and a budget of 300, the result was still UNKNOWN after 1670 s wall (1732 deterministic units reported, summed across workers). Parallel workers alone do not make the full model tractable.

Lazy connectivity (option B1, 2026-11-22): flow connectivity replaced by cuts added after each solve. The model shrinks to 397 591 variables and 1 292 521 constraints at R = 23. With 6 workers, a budget of 300 and a 900 s wall-clock cap, the first solve still returned UNKNOWN after 944 s, before any cut was needed. Connectivity is not the blocker: size, adjacency, shape and requirements without connectivity are already too hard at this budget.

Family ablation (2026-11-22, R = 23, 6 workers, 120 s wall per run, families added in order):

| Families | Result | Wall time | Solves | Cuts | Constraints at the end |
| --- | --- | --- | --- | --- | --- |
| size | FEASIBLE | 7.5 s | 1 | 0 | 1 789 |
| + connectivity (lazy) | UNKNOWN | 119.5 s | 4 | 3 484 | 5 252 063 |
| + adjacency | UNKNOWN | 120.8 s | 1 | 0 | 594 217 |
| + requirements | UNKNOWN | 122.9 s | 3 | 1 504 | 2 892 558 |
| + shape | UNKNOWN | 204.3 s | 1 | 0 | 1 292 521 |

Readings: CP-SAT finds layouts quickly, but they are scattered, so lazy connectivity needs thousands of cuts in a few rounds, and each cut carries one implication per cell beyond the part, which inflates the model to millions of constraints. Adjacency alone (443 legal pairs among 66 biomes) can already stop the first solve within 120 s. No single family is the blocker; CP-SAT searching from scratch does not find connected, legal layouts at this size.

Coarse lattice (option C probe, 2026-11-22): copies of the graph with every width divided by 3 (elongated by 2) and by 2, solved with the full model at their Tier 1 fill radius, 6 workers, 300 s wall:

| Graph | R | Hexes | Result | Wall time | Variables | Constraints |
| --- | --- | --- | --- | --- | --- | --- |
| widths ÷ 3 | 10 | 331 | UNKNOWN | 256 s | 68 275 | 219 563 |
| widths ÷ 2 | 16 | 817 | UNKNOWN | 302 s | 186 247 | 606 703 |

Even at 331 hexes the first solve finds no layout, so a coarse first level does not rescue the from-scratch CP-SAT search. It is not known whether these instances are hard or infeasible: UNKNOWN proves neither.

#### Full-map search: first valid worlds for the 66-biome graph (2026-12-13)

Record of the scratch search before it became the builder (increment 6); the builder above is the
current form.

**Finding:** the 66-biome graph has valid worlds at R = 40. Three were found, each with 0
violations from `LayoutValidator`; the first was also checked by a separate script. They came from a
scratch search, not from the builder described above, which has never built this graph.

**How the search works.** It starts from a full map (one random patch per biome, grown until no hex
is free) and stays full, so holes cannot exist. Simulated annealing then lowers one cost that counts
every broken rule.

| | Builder | Full-map search |
|---|---|---|
| Unclaimed hexes | possible; growth gets stuck on them | never |
| Forbidden contact | never added | allowed, cost 4 per hex edge |
| Moves | one hex changes region | one hex changes region (95 %), two regions swap biomes or a copy takes another biome (4.6 %), split a region (0.2 %), merge a copy into a neighbour (0.2 %) |
| Number of regions | drawn up front, plus hole filling | changes during the search |
| End of search | last state | repeated short reheats from the best world, kept when no worse |

Other costs: size gap 2 per hex, perimeter excess 1 per side, thin hex 2, unmet requirement 10.
Cooling goes from temperature 3.0 to 0.05 over 60 % of the time, then reheats start between 0.5 and
1.7. These values are first guesses and have not been tuned.

**Measurements.** Same time limit per run for both modes. "Gradual" switches the rules on one biome
at a time (links, requirement, size, shape), repairing after each; "all rules" has them on from the start.

| Graph | Limit per run | Builder with clearing | Gradual | All rules |
|---|---|---|---|---|
| 12 loose witness graphs, R 20 | 44 s | 22/36 | 35/36 | 33/36 |
| 10 exact witness graphs, R 12 | 18 s | 6/30 | 19/30 | 20/30 |
| 66 biomes, R 40 | 12 min | not measured | 1/7 | 1/7 |
| 66 biomes, R 35 | 12 min | not measured | 0/4 | 0/4 |

- Each of the 22 witness graphs was solved at least once by each mode; the builder solved 13 of them.
- A successful witness run takes 2 to 5 s (median). The builder averages 44 s (loose) and 18 s (exact)
  per build, failures included.
- Switching rules on gradually shows no measurable advantage over having them all on.
- At R 40, 10 of the 12 failed runs end with 1 to 3 violations. Almost all violations left in earlier
  runs were forbidden contacts or land on the rim, not size or shape.
- At R 30, 8 earlier runs left 10 or more violations each. The smallest workable radius is unknown.

**Limits of this evidence.** The builder's figures come from its own earlier runs (4 threads, seeds
0-2), the search's from seeds 1-3 on 6 threads. One success in 7 runs, after about 10 minutes, is far
from the 60 s editor check. Which difference from the builder brings the gain has not been isolated.
Cooling is paced by the clock, so a seed does not reproduce its world; a production version must count
steps instead. Two copies of one biome that touch cost little although they merge into one oversized
region, so that cost needs raising (done in increment 8: touching copies are priced as their union).

**Proposed direction (not decided).** Replace growth, repair, hole filling and clearing with this
search, all rules on from the start. Then aim moves at the last broken contacts, which random moves
rarely hit (a guess, untested), and look for the smallest radius that works.

#### Varying a library world per seed (2026-12-14)

**Direction accepted by the user:** worlds may start from valid library worlds, as long as every seed
gives a different valid one. The slow search runs in the editor; world creation varies a library world.
Measured with the scratch search on the three valid 66-biome worlds at R = 40.

- **Enough worlds for every seed.** Disjoint pairs of neighbouring regions trading border hexes that
  touch no third region combine freely, so their valid variants multiply: at least 2^347, 2^328 and
  2^294 valid worlds around the three. Minecraft has 2^64 seeds.
- **Always valid.** A walk that refuses every rule-breaking move changes the biome of 55-60 % of the
  hexes in about 2.5 s and cannot fail.
- **Shaking** (a hot phase that may break rules, then cooling) ends valid in 125 of 201 tries at heat
  2.5 and 49 of 149 at heat 4.0; an invalid try falls back to the last valid world.

| Compared worlds | Same biome in the same place, best of 12 orientations | Shared neighbour pairs |
|---|---|---|
| Found separately (3 comparisons) | 13-21 % | 42-48 % |
| Start against itself shaken for 1 to 5 minutes | 19-36 % | 47-58 % |

**Editing a graph.** Pairs a world uses were forbidden at random and the world repaired, at most 3
minutes on one thread: 9 of 9 valid with 1 pair forbidden (21 s at most), 7 of 9 with 5 (44 s at
most), 0 of 18 with 20 or 40. The failures may be graphs that became impossible. Allowing a pair keeps
every library world valid. Edits to sizes, shapes, requirements or the biome list are not measured.

**Open:** the first world of a new graph still takes the slow search (2 of 14 runs at 12 minutes),
against a target of minutes at worst.

### Tier 3: seed fuzzing (background and CI)

The real generator runs on N seeds at the chosen R. Each world goes through an **independent validator**: a pure function `(world, graph) → [violations]`, written separately from the generator.

Measured per run:

- rule violations (must be 0)
- generation time: median, 99th percentile, timeout rate
- budget overruns (must be 0)
- diversity: distinct world hashes and spread of biome positions
- perimeter-ratio distribution per biome

Zero failures over N seeds bounds the failure rate below 3/N at 95% confidence. It is statistical, not a proof; the proof comes from Tier 2 plus a complete generator.

## Generator

The generator does not search from scratch: building a first world for the 66-biome graph takes
minutes, and a seed could fail. It starts from one of the graph's valid library worlds, picked by the
player's seed, and varies it with a chain of small steps (increment 7, measured first by a scratch
probe on 2026-12-16).

**Runtime flow:**

1. Load the graph and its valid library worlds; a graph without one is not shippable.
2. The seed picks the starting world.
3. Repeat while the next step cannot overrun the chain's total move budget: change the world (the
   biomes of 3 region pairs are swapped, or a radius-10 disc is turned or mirrored about its centre),
   then repair it with the Tier 2 search (reheats only). Keep the result when it is valid, otherwise
   drop the step and keep the previous world.
4. Every kept world is valid, so the generator cannot fail. The independent validator checks the result.

Budgets count moves only: 36 000 moves per hex for the chain, at most 200 × 10 per hex per step
(about 50 s at R 40 on the development machine, one thread). Each step is also charged one move per
hex, so steps that need no repair still use up the total.

**Variety.** Each generated world is compared with the closest library world: the share of touching
biome pairs in common, and the share of hexes with the same biome in the same place at the best of
the 12 orientations. The library worlds measured against each other give the graph's own range; the
generated worlds' median should stay within it. More library worlds give more variety between player
worlds; a library-growth command is planned for a later increment.

**Determinism rules:**

- Own PRNG per seed (`SplittableRandom`), never shared or time-seeded.
- No iteration over hash-ordered maps or sets; use ordered collections or sort first.
- Move budgets, never wall-clock time, inside the builder and the variety chain.
- No outside stop inside a variety step's repair: a repair cut short would change the world a seed gives. An interrupt stops the chain between steps, with an error.
- Golden tests: a few fixed seeds with their world hashes checked in. A changed hash is either a regression or an intended change. Determinism is tested across separate JVMs, since hash order can change per run.

## Minecraft integration (placeholder terrain, 2026-12-20)

The `mod` module (NeoForge, Minecraft 1.21.1) turns the generator's layout into a playable Overworld. The terrain is a placeholder that shows the layout; shaping comes later.

- **When the map is made.** Replaced in increment 12 (see "Player worlds keep their world map" below); originally at `ServerAboutToStartEvent`, at every server start. The single-player world screens validate the chunk generator before any server exists; `PlaceholderChunkGenerator.validate` does nothing (no feature is placed), so the biome list is read only once the map exists.
- **Which worlds.** The mod's `data/minecraft/dimension/overworld.json` names the graph biome source and the placeholder generator. A world whose overworld uses another generator gets no map and needs no graph.
- **Where the graph comes from.** Datapacks, never the jar, so each user or modpack brings its own graph: `data/biomegraphworldgen/biomegraph/graph.json` and library worlds under `data/biomegraphworldgen/biomegraph/worlds/*.txt`. The mod adds `<game folder>/biomegraph/` (with its own `pack.mcmeta`) as a pack on for every world, at the bottom, so a world's own datapack overrides it. Library worlds are taken in resource-name order (`GraphBundle`), as the generator picks its start world by index. Library worlds that break the graph are skipped and named in the log (`UsableLibraryWorlds`). No graph stops loading with a message saying where to put one.
- **Fingerprint.** Removed in increment 12: a stored world map no longer depends on the graph.
- **Blocks to hexes.** `HexBlockMapping`: pointy-top hexes 100 blocks wide, the centre hex on block (0, 0). Each column takes the hex at the centre of its 4-block quart, for biomes and blocks alike. Beyond the map edge, a block takes the rim hex where its line to the centre crosses the rim; the rim is border ocean, so the world ends in endless ocean. (Since increment 12 this rule fills only the stored raster's margin; past the raster, blocks read its nearest edge quart.)
- **Biomes.** Every biome of the graph (at creation) or of the stored world map (on every load) must be registered by a loaded mod or datapack.
- **Spawn.** Biomes marked `"spawn": true` in the graph file may hold the spawn (plains in the current graph); an ocean spawn biome is refused. The spawn is the centre of the spawn-biome hex nearest the map centre, first in row order on ties (`SpawnHex`), on top of the ground.
- **Placeholder terrain** (replaced by reliefs in increment 13). Flat: bedrock, stone, then one block per world-map biome at y 63 (`PlaceholderBlocks`, biome name order, 80 distinct blocks); ocean biomes have their block at y 50 and water up to y 62. No carvers, features or structures. F3 shows the hex index.
- **Build.** NeoGradle userdev; core and builder sources compile into the mod (dev runs then load one mod, as the jar does); the solver is never bundled (`verifyNoSolverInJar`). `deployToDevTest -PdevTestInstance=<instance folder>` copies the jar and the graph pack into a test instance, replacing the retired `mineutze-worldgen` jar.
- **Known limits.** (Increment 12 removed the generator's cost on every load.) (Hex borders were perfect hexagons here; increment 11 bends and jitters them, see below.)

## Bent and jittered borders (2026-12-25)

Library worlds and generated layouts stay polygonal; only the player world's map is shaped, after
generation (package `biomegraph.warp`).

- **Jitter** (`EdgeJitter`, `WavySide`): every hex corner moves by up to 20 blocks, and every side
  becomes a wavy line through 4 points pushed sideways by up to 28 blocks (the wave; an area bump may
  push further, see below), faded to nothing at the
  corners (squared sine) and corner-cut 3 times. Corners and sides are keyed by position, so the hexes
  sharing one compute the same points. The random wave adds no net area; the area moved corners take
  from a hex is traded back across its sides by smooth bumps, sized by solving the hex graph's Laplacian
  with the border ring held at 0 (`AreaBalance`). Every map hex outline keeps the area of a hexagon
  exactly. Bumps are not capped: a side shortened by its moved corners may need more than its room
  (4.6% of sides over 20 seeds, median 3.7 and at most 43 blocks beyond it); the user kept this look
  (option A of the review) since the checks below judge what it does. One ring of border hexes around the map is jittered too; border points read their rim hex by
  direction (`HexBlockMapping.rimCellAt`), as beyond the map, also past the raster's edge (`BentMap`),
  so no seam shows there.
- **Bend** (`BorderWarp`): a sum of 40 divergence-free waves (wavelengths 40 to 1,200 blocks,
  roughness 0.8), each point carried along the flow in 8 steps; it never folds and keeps area. Strength
  10 blocks: it moves borders slowly over several hexes and breaks the hex rhythm the jitter leaves.
- **Raster** (`JitteredHexes`, `CellRasterizer`): the jittered hexes are drawn once on a 2-block grid;
  each 4-block quart reads the jittered hex at its bent point. The raster is the world's biome map.
  Where neighbouring outlines cross near a corner, a few samples overlap (the hex drawn last takes them)
  or are left out: a gap between border hexes is border, a gap next to a map hex breaks that scale
  (rule GAP), so a weaker scale is tried.
- **Specks** (`SpeckAbsorber`, `RegionPieces`): a piece cut off a region by the grid, under 5% of a
  hexagon (27 quarts) and not the region's largest, takes the cell its neighbours read most, counting
  only neighbours that stay; a speck inside a speck joins in the next round.
- **Check** (`BendCheck`): no region lost, split or joined, no forbidden contact (the border included),
  each required contact at least one hex side long, each region's area within 5% of one hexagon plus
  the grid's rounding along its border (1.5 quarts per square root of its border length in quart
  edges; measured spread 0.29, largest 1.0 over 910 regions). The shapes keep area exactly; the
  allowance covers only the 4-block grid cutting a wavy border.
- **Fallback** (`WorldBender`): bend and jitter are tried scaled together, 1.0, 0.75, 0.5, 0.25, 0;
  the first legal scale is used; if none is, loading stops with each scale's first broken rule. Any
  other failure while shaping names the seed, world and scale.
- **Picked by eye** from images (`./gradlew :builder:bendImages`). The bend alone (strengths 14 to 60)
  gave swirls and strands; jitter stronger than 28/20 left specks; 10 plus 4/28/20 was kept.

Measured: 20 of 20 generated seeds legal at scale 1.0; bending 4.0 s on average on 6 threads, 3.4 s in
the dev server (12 threads, seed 1: generation 40.5 s, start done in 44.7 s); the same raster hash in
two separate runs and in the game.

## Player worlds keep their world map (increment 12, 2026-12-26)

Opened as roadmap item 1 (progress on the loading screen); the Spec turned it into storing the world
map, since regenerating on every load would let a mod update change the map under chunks already
built.

- **What is stored.** The whole world map (`WorldMap`): the layout, the shaped raster and the spawn
  hex, in `<player world>/biomegraph/<namespace>/<dimension>.worldmap` (`WorldMapStore`), one file per
  dimension. `WorldMapFile`: deflated, a magic number and format version, biome names, each hex's biome
  index, the spawn hex, the raster bounds and each quart's cell and inside flag; written aside and
  forced to disk and moved in one step; a failed write leaves no file. Seed 1: 405 KB. The format version
  also covers the hex cell order, which the file leaves implicit; a test pins it (the placeholder block
  order too, until increment 13). A damaged header (radius past 100, raster past 2^25 quarts) is reported before allocating.
- **When.** On first demand, while the server creates its levels (`ActiveWorld.current()`), not at
  `ServerAboutToStartEvent`. Read from the 1.21.1 client source: `Minecraft.doWorldLoad` waits in a
  `Thread.yield()` loop, drawing nothing, until the server makes its chunk progress listener, which
  it does just before creating the levels. Work done before that froze the window for the 40 s, and a
  failure there left the client waiting forever. After it, vanilla's loading screen shows and a
  failure closes the game with vanilla's crash report.
- **Load.** A stored map is read (0.5 s for the whole server start, seed 1) and neither the graph nor
  the generator runs. A missing map file means a new player world: the graph is read, the layout
  generated, the borders shaped, the map stored. No migration of player worlds made earlier (the mod is
  unreleased).
- **What stops a load.** A biome of the stored map that no loaded mod or datapack registers; a cut or
  foreign file; an unknown format version. Each message names the biome or the file. A changed graph
  pack does not stop a load (new dimension graphs will come).
- **Beyond the raster.** Each block reads the raster's nearest edge quart, so nothing is recomputed
  from code. Outer ocean borders run straight outward from the raster's edge.
- **Biome order.** The map lists its biomes in name order, for the file and the placeholder blocks, so
  no graph edit can recolour a player world.
- **Failure screen.** Dropped (user): vanilla has no screen for a server failing during start-up, and
  a change to the client would be outside the mod's scope. A failure crashes the game with the full
  message in the log and the crash report.
- **Log.** Each stage logs its start and its end with its time: reading the stored world map, reading
  the biome graph, generating the layout, shaping the borders, storing the world map.

## Biome reliefs (increment 13, 2026-12-26)

Roadmap item 2 turned into a first build instead of a throwaway study (user): vanilla density
functions, redistributed per biome by the map.

- **Defining a relief.** A density function of type `biomegraphworldgen:relief` in any datapack's
  `worldgen/density_function` folder: `density` (any vanilla density function) and `blend_blocks`
  (0 to 512). A modpack adds its own by adding such a file. The mod ships three, under
  `biomegraphworldgen:relief/`: `plains`, `flat` (land surface at y 63) and `flat_ocean` (floor at
  y 50, water above). Increment 14 adds `base_height` and `rise_blocks` (below).
- **Plains.** Vanilla's overworld final density with continentalness, erosion and ridges remapped into
  the ranges vanilla places plains in (continentalness -0.11 to 0.3, erosion -0.2225 to 0.45, ridges
  0.3 to 0.4); `offset`, `factor`, `jaggedness`, `depth`, `ridges_folded` and `sloped_cheese` copied
  with those fields; caves (the range choice into cave density, the noodle minimum) removed. Generated
  by `tools/generate_relief_data.py` from the 1.21.1 vanilla JSON in the client jar, with the flat
  reliefs and the noise settings; not hand-edited.
- **Which relief.** Each graph biome lists its reliefs in `graph.json` (`"reliefs"`, at least one;
  checked at world creation, with the biome and relief named). Each region draws one of its biome's
  reliefs from the seed (`ReliefPick`); the choice is stored in the world map (format version 2), so
  a datapack change cannot reshape a player world's regions. The graph editor does not edit reliefs
  yet (a later increment).
- **Blending.** At each column, each relief within reach weighs `smoothstep(1 - d / w)`, with `d` the
  distance from the column to the relief's nearest quart and `w` its `blend_blocks`; the column's own
  relief weighs 1; weights are normalised (`ReliefWeights`). Two reliefs weigh half each at their
  border. Width 0: a step. Default 24 blocks each side.
- **Generator.** Vanilla's noise generator (`ReliefChunkGenerator`, only its pre-server biome check
  skipped). The mod overrides `minecraft:overworld` noise settings: `final_density` and
  `initial_density_without_jaggedness` are `biomegraphworldgen:relief_blend`, aquifers off (water
  fills below y 63), vanilla surface rule kept. Surface blocks and features come from each biome.
  `relief_blend` takes every registered relief when vanilla wires the noise settings, since the world
  map that names the used ones is made later.
- **Out of scope:** caves, the editor UI for reliefs, reliefs for other biomes.

## Mountain reliefs (increment 14, 2026-12-26)

- **Shared reliefs** (user): a small set of reliefs serves many biomes, not one per biome; modded
  biomes take vanilla reliefs.
- **Self-contained reliefs** (user): each relief is its own density, as in increment 13; flat stays
  flat and only a mountain relief carries its own noise. A relief also gives `base_height`, the y a
  rising neighbour starts from next to it (flat 63, flat ocean 50, plains 66), and optionally
  `rise_blocks` and `height_scale`.
- **Height scale.** A relief's density is stretched vertically by `height_scale` about its own
  `base_height`: read at `base + (y - base) / height_scale`, so a relief grows taller or lower and
  keeps its shape (user: peaks higher, shape kept). Peaks take 1.8; the squash below applies on top.
- **Rising by vertical squash.** A relief with `rise_blocks` (peaks 96, slopes 64, plateau 64, crag
  highlands 96)
  is read at `base + (y - base) / scale`: its own density squashed toward the base height of its
  non-rising neighbours. The scale grows by a smoothstep from 0.02 at their border to 1 at the rise
  distance inward; the base is their base heights weighed by closeness over the same distance. A
  mountain keeps its own form, peaks and dips, at a smaller height near its edge, and two forms are
  never mixed in the air. Finished terrain still mixes over `blend_blocks` (24, mountains 64), where
  the squashed mountain is already near its neighbour's height.
- **Rising out of a lower mountain.** A rising relief also rises out of a rising neighbour with a
  smaller height scale (peaks out of slopes and plateau): at their border its scale is the ratio of
  the two height scales (1 / 1.8), so both stand as tall as unstretched there, and it grows to full
  height over its rise distance. Mixed at full height over 64 blocks, peaks lifted the slopes side to
  the build height (user: the snowy slopes to frozen peaks transition broken).
- **Build height** (user): the mod's `minecraft:overworld` dimension type builds from y -64 to 1023
  (height 1088), room for builds on high mountains and later floating islands, short of the 2032 other
  mods use, to keep worlds small. The noise settings compute terrain only up to y 447 (height 512):
  every block of noise range costs every chunk, and vanilla's top slide ends a relief's own terrain at
  y 256, so peaks stretched 1.8 stop near 410 (405 seen). At 320 the peaks were cut flat over wide
  areas. Worlds made before keep their old chunks at the old height.
- **Preliminary surface.** Vanilla lays surface blocks only above a preliminary surface, the highest
  y where `initial_density_without_jaggedness` passes 0.390625, sampled at chunk corners. The noise
  settings give it the blend doubled: the blend alone levels off near 0.3 under some plains, which left
  whole chunks bare stone (user: plains next to stony peaks with stone chunks).
- **Interpolated blend.** The noise settings wrap `relief_blend` in vanilla's `interpolated`, so it is
  computed at cell corners only; every relief is sampled through a point detached from the chunk
  (inside the blend's own interpolation the chunk's context made the reliefs' inner interpolators
  return stale values, striping the terrain).
- **Shipped reliefs**, generated by `tools/generate_relief_data.py` from vanilla's overworld density,
  caves removed, inputs remapped:
  - `plains`: continentalness -0.11 to 0.3, erosion -0.2225 to 0.45, ridges 0.3 to 0.4;
  - `peaks` (jagged, frozen and stony peaks): continentalness 0.3 to 1, erosion -1 to -0.375, ridges
    0 to 1, so summits alternate with valleys (user: a peak, a dip, a peak again); held from 0.2667
    up, the summits plateaued at the build height;
  - `slopes` (snowy slopes, grove): continentalness 0.03 to 0.55, erosion -0.78 to -0.2225, ridges
    0 to 1, vanilla's jaggedness replaced by 0, so it rolls instead of ending in sharp summits (user:
    about half the height of peaks, gently rolling);
  - `plateau` (meadow): continentalness 0.3 to 1, erosion -0.375 to -0.2225, ridges 0.2667 to
    0.5667, without jaggedness, where vanilla places meadows: a raised shelf with a rolling top, lower
    than mountains (user). Erosion up to 0.05 left it as low hills barely above flat land;
  - `crag_highlands`, used by no shipped biome: continentalness 0.03 to 1, erosion -1 to -0.375,
    ridges 0.4 to 0.9333, a steep even massif the user kept as a fantasy relief;
  - `flat` and `flat_ocean`, unchanged.
  Each relief has its own copies of the vanilla functions that read its inputs
  (`relief/<name>/...`); the functions and noises they share are frozen copies under
  `biomegraphworldgen:vanilla/...`, so another pack changing vanilla's own does not change a relief.
- **Tried and dropped in the Build:** ranks with a rise by weights and a noise on it (height followed
  region outlines; once high a region barely varied); reliefs as inputs of one shared vanilla terrain
  (user: it gave the whole world vanilla's shape, lakes in deserts, mountains ringed by water).
- **Other terrain mods.** Terralith and Tectonic replace `minecraft:overworld` noise settings too
  (Terralith as data only, Tectonic with its own Java code). When the overworld uses this mod's
  generator and its noise settings' final density is not `relief_blend`, the server stops at start
  with an error naming the settings (user: make the incompatibility explicit).
- **Distances** (`ReliefDistances`): for each relief on the map, the nearest quart of it from every
  quart, by an exact distance transform (Felzenszwalb and Huttenlocher) made when the world map is
  loaded; a column takes the nearest of the quarts its own and the 8 surrounding quarts point to
  (within a block of a full search, tested). A per-column search over a 96-block reach took the spawn
  area from 9 s to about 100 s; with the fields it takes about 4 s.
- **Height map images.** `/biomegraph heightmap at <x> <z> <radius>` and
  `/biomegraph heightmap biome <biome> <radius>` (operators) fill the noise of every chunk under the
  area on detached chunks, so nothing is saved and an edited relief shows on the same player world
  after a restart, and write `<player world>/biomegraph/heightmaps/heightmap_<x>_<z>_r<radius>.png`:
  water by depth, land coloured by height and lit from the north-west, black lines at relief borders.
  A radius of 384 takes about 7 s on the dev server. The command also reports each relief's highest
  surface in the image. Seed 1: peaks reach 285 (223 at a scale of 1.3), slopes 173, plateau 131.

## Roadmap (2026-12-26)

What the mod does not cover yet, ordered by what each piece needs from the others (user: "if it can't
physically be built correctly, it doesn't matter which one is wanted first"). Each item is one or more
increments, each run through the usual Spec, Build, Review, Commit and Report workflow; its needs are
settled in its own Spec, not here.

1. **World-creation progress on screen.** Done differently in increment 12: no screen of the mod's
   own; the world map is stored, and made after the client shows vanilla's loading screen.
2. **Terrain approach study.** Decide how the 3D terrain is made before making it. To discuss in
   detail at that point. Starting facts (Minecraft 1.18 and later, to verify in the study): a biome
   does not carry a terrain shape. The terrain comes from noise fields (continentalness, erosion,
   peaks and valleys, weirdness) and vanilla picks the biome from those same fields, which is why
   both match; a biome brings its surface blocks, features and mobs. Biome-only mods insert biomes into
   that climate table and inherit vanilla terrain; terrain mods replace the noise settings. Here the
   biome comes from the hex map, so vanilla noise would put mountains where the map does not want
   them unless its fields are driven by the map (for example continentalness from distance to the
   coast). A throwaway prototype answers whether vanilla generation, steered by the map, is good
   enough, or whether a generator of its own is needed.
3. **3D terrain**, by the chosen approach. Replaces the flat placeholder terrain.
4. **Structures.** The world is finite: count which vanilla and modded structures appear inside the
   map at their usual spacing; check that structure placement works with this biome source.
   Strongholds are placed in rings reaching far beyond the map (into the endless ocean) and must be
   brought inside it, since the End depends on them.
5. **Rivers, lakes, fissures.** Fissures (carvers) and lakes (features) may come with the terrain
   approach; rivers need a decision (river biome in the hex layout, or carved across the shaped map).
6. **Several islands.** The border stays ocean; the land splits into several islands, split freely by
   the generator as long as every rule holds (user decision), instead of one island with only
   ocean-linked biomes apart. A graph and generator change. Caution: the old pipeline's finite-land
   increments were all negative, with a different search; the full-map search may differ.
7. **Underground biomes.** A layer of biomes under the surface with rules of its own: allowed
   neighbours, minimum depth, and which biomes may lie above or below. Rules are set by the user in the
   graph editor, like the surface rules, not taken from the mod a biome comes from. Needs the terrain's
   surface height for depth.

## Editor feedback and "not broken"

A graph version is **not broken** when all of these hold:

- [ ] Tier 1 passes.
- [ ] Tier 2 finds a witness world at the chosen R, and chosen R ≤ `R_max`.
- [ ] Tier 3 shows 0 violations.
- [ ] Tier 3 shows 0 budget overruns and an acceptable 99th-percentile wall-clock time.
- [ ] Tier 3 diversity is within its threshold.

The editor reports the cost of each edit, not only pass or fail, so slow drift is visible before anything breaks:

```
R_min:        6 → 8      (+90 hexes)       this edit costs world size
fill at R:   48% → 71%                     variety will drop
depth:        forest 3 → 5                 forest pushed inland
status:       broken — no R ≤ R_max works
              conflicting rules: [rule A, rule B, rule C]
```

The editor also shows each biome's depth, so a new forbid rule that pushes a biome inland is obvious right away.

## Parameters, open questions, next steps

| Parameter | Starting value | Tuned by |
| --- | --- | --- |
| Builder step budgets | 5 000 placement, 5 000 000 repair | acceptable wait for the player; Tier 3 success rate |
| Copy fill | 0.8 | builder probe on real graphs |
| Fill target | 60% | Tier 3 diversity score |
| `max_perimeter_ratio` (compact) | 1.5 | rendered worlds |
| Same-region neighbors (compact) | ≥ 2 | rendered worlds |
| `min_perimeter_ratio` (elongated) | to decide | rendered worlds |
| Fuzz N | 1 000 per edit (background), 10 000 in CI | runtime cost |
| Diversity threshold | to decide | Tier 3 results on real graphs |
| Tier 2 R cap | `R_max` | measured |

**Open questions:**

- [x] Implementation language and stack: Java 21, Gradle, pure Java; OR-Tools CP-SAT only for later conflict naming (decided 2026-11-21, revised 2026-11-22).
- [ ] Builder step budgets for generation time.
- [ ] Width rule: not checked yet by the builder or the validator.

**Next steps:** see the Roadmap section. (Earlier steps here, builder gaps versus a stronger
relaxation and a seed-fuzz harness, were overtaken by the full-map search of increment 6 and the
generator of increment 7.)
