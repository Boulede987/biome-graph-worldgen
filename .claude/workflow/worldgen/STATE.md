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
