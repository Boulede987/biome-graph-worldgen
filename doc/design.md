# Biome Graph World Generation — Design

As of 2026-11-16. Design only, no code written yet.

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

## Decisions

| Topic | Decision |
| --- | --- |
| Regions per biome | A biome may appear as several regions. Size and width limits apply per region. Two regions of the same biome must never touch (they would merge). |
| Required adjacency | "A must touch Y" applies to **every** A region. |
| Map coverage | Every hex inside the map holds a real biome. No gaps. |
| Outside the map | `border_deep_ocean`: a built-in, endless filler. Its allowed-neighbor list is editable and defines which biomes may sit on the border. It starts legal next to every ocean and deep ocean type, and nothing else (decided 2026-11-16). |
| Deep ocean variants | `deep_ocean`, `deep_cold_ocean`, `deep_frozen_ocean`… are normal biomes. They may appear anywhere, including inside the map. |
| Map shape | Hexagon of radius R. |
| World size | Derived from the graph, not set by hand. One fixed R per graph version; every seed uses it. |
| Size limit | A deterministic solver work budget `W_max` (CP-SAT `max_deterministic_time`), never wall-clock seconds, so a seed behaves the same on every machine. Wall-clock time is measured and reported only. The largest usable R is measured, not configured. |
| Budget exhausted | No retry. At edit time Tier 2 UNKNOWN makes the graph not shippable; at generation time the seed fails loudly. Tier 3 must show zero overruns (decided 2026-11-21). |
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

**Border interaction:** border biomes can no longer form a 1-hex-wide ring unless they are elongated. Compact border regions must bulge inward, so they use more hexes than the `6R` border ring. The static budget check keeps counting only the ring (still a valid lower bound); the solver finds the real cost.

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
2. **`R_min` (solver):** run the solver at R = `R_lb`, `R_lb + 1`, … until it finds a world.
3. **Chosen R:** the smallest R ≥ `R_min` where `fill = Σ min_hexes / total_hexes` ≤ the fill target (start at 60%). At `R_min` the graph barely fits, so every seed would give nearly the same world.
4. **`R_max` (measured):** the largest R where Tier 3 shows zero budget overruns under `W_max` and an acceptable 99th-percentile wall-clock time. If chosen R > `R_max`, the graph is broken.

**Feasibility is not monotonic.** A world at R does not guarantee one at R + 1. Example: the only border biome has a max region size of 24 hexes and must wrap the ring. That works at R = 4 (24 border hexes) and fails at R = 5 (30). The solver must check the R actually chosen.

## Validation tiers

Every edit runs three tiers, from instant necessary checks to an exact solver proof to statistical seed testing.

```
ON EACH GRAPH EDIT
  Graph edit ─▶ Tier 1 static ─▶ Tier 2 solver ─▶ Choose R ─▶ Tier 3 fuzz
                (ms, R_lb)       (s, R_min)       (fill ≤ target)  (N seeds, CI)
                                                      │
                                                      │ chosen R
AT GENERATION TIME                                    ▼
  Seed ─▶ CP-SAT (1 worker, W_max) ─▶ Validator (independent) ─▶ World
                 │
                 └─▶ budget exhausted: fail loudly (no retry)
```

The chosen R from the edit-time pipeline is the only thing runtime needs; the same solver model runs in both rows.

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

### Tier 2: solver feasibility (seconds)

The full problem is encoded for OR-Tools CP-SAT at a given R.

- `x[h,b]`: hex h holds biome b. Exactly one per hex. Biome b is excluded from hexes closer than depth(b) to the outside.
- Region slots: each biome gets optional slots up to `floor(total_hexes / min_hexes)`, each with an active flag. Slots activate in order and roots are ordered by hex index, to break symmetry.
- Contiguity per region: flow-based or distance-label encoding from a root hex.
- Size per region within its hex range. Width per region bounded along the 3 hex axes, or checked after solving and cut.
- Shape per region: perimeter-ratio bounds and the same-region neighbor rule (see "Shape constraints").
- Forbidden pairs: no two adjacent hexes hold a forbidden pair. Two regions of the same biome never touch.
- Required pairs: every active A region has at least one hex adjacent to a Y region.
- Border: the virtual `border_deep_ocean` neighbors every border hex.

Each user rule gets an assumption literal. Results:

| Result | Meaning | Editor shows |
| --- | --- | --- |
| SAT | a world exists (the world is the proof) | ok, plus R, fill and solve time |
| UNSAT | proven impossible | broken, plus the minimal set of conflicting rules (unsat core) |
| UNKNOWN | work budget exhausted, no answer | not shippable: too complex to verify within the budget. No rule list. Never shown as ok. |

If nothing is SAT up to `R_max`, the unsat core at `R_max` explains the conflict. A larger map removes size noise, so the core points at the real clash.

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

The generator is the Tier 2 solver steered by the seed. CP-SAT is complete only without a budget, so per-seed success under `W_max` is measured by Tier 3, not assumed.

Greedy region growing or plain wave function collapse cannot guarantee this: they dead-end on global rules (size, contiguity, at least once) with no way back.

**Runtime flow:**

1. Load the graph and its chosen R.
2. Run CP-SAT with the seed driving a random objective and solution hints, 1 worker, fixed solver seed, work budget `W_max`.
3. If the budget runs out, fail loudly. No retry.
4. Run the independent validator on the result before returning it.

If hand-written generation is preferred later, it can be seeded region growing with backtracking that falls back to the solver on failure.

**Determinism rules:**

- Own PRNG (PCG or xoshiro), never the language default.
- No iteration over unordered maps or sets; sort first.
- Integer hex counts in generation logic, no floats.
- CP-SAT: `num_workers = 1`, fixed `random_seed`. Multi-worker runs are not deterministic.
- Golden tests: a few fixed seeds with their world hashes checked in. A changed hash is either a regression or an intended change.

## Editor feedback and "not broken"

A graph version is **not broken** when all of these hold:

- [ ] Tier 1 passes.
- [ ] Tier 2 returns SAT at the chosen R, and chosen R ≤ `R_max`.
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
| `W_max` | to decide (target 2–5 s wall-clock on a typical PC) | acceptable wait for the player |
| Fill target | 60% | Tier 3 diversity score |
| `max_perimeter_ratio` (compact) | 1.5 | rendered worlds |
| Same-region neighbors (compact) | ≥ 2 | rendered worlds |
| `min_perimeter_ratio` (elongated) | to decide | rendered worlds |
| Fuzz N | 1 000 per edit (background), 10 000 in CI | runtime cost |
| Diversity threshold | to decide | Tier 3 results on real graphs |
| Tier 2 R cap | `R_max` | measured |

**Open questions:**

- [x] Implementation language and stack: Java 21, Gradle, OR-Tools CP-SAT Java bindings (decided 2026-11-21).
- [ ] Exact value of `W_max`.
- [ ] Width encoding: axis-bounded in the solver, or checked after solving with cuts.

**Next steps:**

1. Graph file schema, including `border_deep_ocean` and shape profiles.
2. Tier 1 static checker and `R_lb`.
3. CP-SAT feasibility model with unsat-core explanation.
4. Independent validator.
5. Seeded generator and seed-fuzz harness.
