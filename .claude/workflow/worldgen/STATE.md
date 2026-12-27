## 2026-12-27 12:45 — Increment 14 (mountain reliefs) — Phase: Report

**Status:** validated

**Pending documents:** none

**Phase & Gate:** Increment 14 done on branch increment-14-mountain-reliefs (19961e6, 92008b8, 2621758, b0bcdd2); not merged, not pushed. Gate: the user validates the report, which closes the increment, and names the next increment.

**What changed:**
- Reliefs are self-contained densities; mountains rise out of the land around them by vertical squash, and peaks out of lower mountains from their height ratio.
- Shipped reliefs: plains; peaks (jagged, frozen, stony peaks; stretched 1.8, up to about y 405); slopes (snowy slopes, grove; rolling, about half the peaks' height); plateau (meadow); crag_highlands (no biome); flat and flat ocean.
- The overworld builds up to y 1023, terrain noise up to y 447; plains no longer get bare stone chunks (preliminary surface).
- The server stops at start when another pack replaced the overworld noise settings (Terralith, Tectonic).
- /biomegraph heightmap renders surface heights to a PNG, with each relief's highest surface.
- 593 tests pass; the user checked DEV_TEST: peaks height and shape, rolling slopes, plateau, the slopes to peaks and plains to peaks borders, peaks above 320.
- User: main fast-forwarded to increment 14; every commit's email rewritten to the GitHub noreply address (all branches, so every commit id changed; ids quoted in older entries name the commits before the rewrite); this repo's commit email set to it. Remote origin on GitHub; the push is the user's (git push is denied in this session).

**Decisions made:**
- User: peaks height and shape locked in; slopes about half; meadow on a plateau; build height raised by this mod to y 1023, not 2032.
- Tried and dropped: weighted mixing of finished terrains with rises by weight and noise; reliefs as inputs of one shared vanilla terrain.

**State of known issues:**
- Contours crowd just inside a mountain's border (smoothstep growth); a mountain's low apron spreads 64 blocks into flat land; base heights fixed per relief.
- The terrain-mod error was not run with Terralith or Tectonic installed.
- Floating islands would need the noise range raised above y 447; worlds made before the height change keep their old chunks.
- Gradle does not see graphs/biome-graph.json as a test input; use --rerun-tasks.
- Stale builder diagrams under doc/Modelisation from an earlier increment.

**Next steps:**
1. The user validates the report and names the next increment (roadmap: structures; rivers, lakes, fissures; several islands; or more reliefs).

## 2026-12-27 12:40 — Increment 14 (mountain reliefs) — Phase: Commit

**Status:** validated

**Pending documents:** none

**Phase & Gate:** Commit on branch increment-14-mountain-reliefs, four commits on 189234f; not merged, not pushed. Gate: the user validates the commits, then Report closes the increment.

**What changed:**
- Review validated by the user.
- Class diagrams regenerated with DocGeneration (180 classes); the preview diagram deleted.
- Commits: 19961e6 feat(worldgen): raise mountain reliefs out of their neighbours (core weights, squash, distances, relief function and blend, terrain-mod check); 92008b8 feat(worldgen): ship mountain reliefs and a taller overworld (generator, datapack, graph, StaticCheckerTest); 2621758 feat(tooling): render relief height maps from a server command; b0bcdd2 docs(worldgen): record mountain reliefs and regenerate diagrams.
- NEEDS: rows checked in DEV_TEST marked met; the terrain-mod error row notes it was not run with Terralith or Tectonic installed.

**Decisions made:**
- The first commit picked up staged deletions of the generated datapack files; it was redone with a soft reset (local, unpushed) so the datapack change sits whole in the second commit.
- Stale diagrams of builder classes removed before increment 14 (Hole, RegionGrowth and others) left as they are: outside this increment.

**State of known issues:**
- Contours crowd just inside the border (smoothstep growth); base heights fixed per relief.
- Floating islands would need the noise range raised above y 447; worlds made before the height change keep their old chunks.
- Stale builder diagrams under doc/Modelisation from an earlier increment.

**Next steps:**
1. The user validates the commits.
2. Report: close increment 14 (workflow commit).

## 2026-12-27 12:22 — Increment 14 (mountain reliefs) — Phase: Review

**Status:** validated

**Pending documents:** doc/Modelisation/Packages/mountain_relief_preview.svg (redrawn as built; deleted at Commit after the diagrams are regenerated)

**Phase & Gate:** Review on branch increment-14-mountain-reliefs, uncommitted. 17 per-file reviews (one reviewer per changed file); the user chose fixes 1 to 7. 593 tests pass (forced rerun). Mod deployed to DEV_TEST; dev server unchanged: peaks 405, slopes 207 at -1075, 2522. Gate: the user validates the review, then Commit.

**What changed:**
- Build validated by the user: "it's all working, lock it in".
- Preview diagram redrawn for the structure as built.
- generate_relief_data.py: fails on a vanilla density name missing from the jar and on a relief marked without summits that got no own jaggedness copy; removes stale generated files no longer written; Relief a frozen dataclass; gradient densities named; slopes height comment corrected.
- ReliefBlending rejects an infinite height scale. ReliefWeights rejects a relief listed twice; loop body extracted; unit scale and unused base named; "weighted" spelled.
- HeightmapCommand: numbers formatted in Locale.ROOT; a relief missing from the order fails with the block; the write error names the centre, radius and pixel size. SurfaceHeights: a failed fill rethrows with the area. HeightImage: lighting comment corrected (code was right).
- Tests: ReliefBlendingTest split per case, messages pinned, height scale 0, -1, NaN and infinity rejected; new ReliefColumnTest; ReliefWeightsTest tolerances tightened, continuity split per map, tests for the clamped height ratio, a map relief missing from the order, a relief listed twice, a column of the wrong size; StaticCheckerTest typed biome sets and direct relief checks.

**Decisions made:**
- Dismissed as wrong: ReliefBlend min and max bounds (weights are a convex combination, so the min and max of the reliefs bound the blend); HeightImage shade sign (a slope rising to the south-east faces the north-west light); ReliefFunction's DetachedPoint (same package).
- Skipped (user agreed): linear relief lookups (7 reliefs), per-instance ThreadLocal, clamping outside the raster, ReliefColumn argument checks, the density dump in the WorldStart error, the height map blocking the server thread, aquifers off.

**State of known issues:**
- Contours crowd just inside the border (smoothstep growth); base heights fixed per relief.
- Floating islands would need the noise range raised above y 447; worlds made before the height change keep their old chunks.

**Next steps:**
1. The user validates the review.
2. Commit: regenerate diagrams with DocGeneration, delete the preview files, commit in logical parts.

## 2026-12-27 11:55 — Increment 14 (mountain reliefs: peaks over slopes, preliminary surface, build height) — Phase: Build

**Status:** validated

**Pending documents:** .claude/workflow/worldgen/NEEDS.md (rows added for the two fixes and the build height), doc/design.md ("Mountain reliefs": rising out of a lower mountain, build height, preliminary surface), doc/Modelisation/Packages/mountain_relief_preview.svg (to redraw for this structure)

**Phase & Gate:** Build continued on branch increment-14-mountain-reliefs, uncommitted; replaces the 10:44 entry. 577 tests pass (forced rerun). Mod deployed to DEV_TEST. Gate: the user checks the two spots and the peaks above 320 in a new DEV_TEST world and validates the build.

**What changed:**
- User verdict on the 10:44 build: peaks height and shape locked in; slopes clearly lower; plateau right. Two faults on DEV_TEST world 10: the snowy slopes to frozen peaks transition broken at -1075, 2522; plains next to stony peaks bare stone by whole chunks at 31, -830. Frozen peaks reach the build height; the user likes the height and considers a mod raising the limit.
- Diagnosis on a copy of world 10 (regenerated on the dev server, so not Distant Horizons): the preliminary surface (highest y where initial_density_without_jaggedness passes 0.390625, taken at chunk corners) was missing there, the plains density levelling off at 0.25 to 0.30 underground; and slopes within 64 blocks of peaks reached 320, mixed with peaks at full stretch.
- ReliefBlending gains heightScale and `risesOutOf`: a rising relief rises out of non-rising neighbours and out of rising ones with a smaller height scale. ReliefWeights squashes toward each lower neighbour from a border scale (0.02 for ground, the height-scale ratio for a lower mountain) to 1 over the rise.
- generate_relief_data.py: initial_density_without_jaggedness is the blend doubled.
- User: the mod raises the build height itself, to 1024 rather than other mods' 2032, to keep worlds small and leave room for floating islands and builds on mountains. generate_relief_data.py writes the dimension type (min_y -64, height 1088, top y 1023) and the noise settings' noise height 512 (top y 447). New world with world 10's seed: chunks hold 68 sections, peaks 405 uncut, spawn area 2.9 s, height map 8.8 s at radius 384.
- Regenerated: plains at 31, -830 grassed (a few stone columns left right at the peaks border); at -1075, 2522 slopes highest 207, peaks still 320 over wide areas.

**Decisions made:**
- Peaks rise out of slopes and plateau instead of mixing at full height: at the border both stand as tall as unstretched, as in the 2026-12-26 21:02 build whose peaks to slopes border the user found fine.
- Build top at y 1023 (height 1088) read as the user's 1024; terrain noise only to y 447, since its cost grows with range for every chunk and vanilla's top slide stops a relief's own terrain at y 256 (stretched peaks near 410).
- Doubling the preliminary surface density puts the preliminary surface a few blocks under the real one; vanilla's threshold stays.

**State of known issues:**
- Worlds made before the height change keep chunks at the old height; open them only to look, not as test worlds.
- Floating islands would need the noise range raised above y 447.
- The height-map colours stop at y 260, so everything above is white.
- A few stone surface columns remain in plains right at the peaks border; unchecked in game.
- Contours crowd just inside the border (smoothstep growth); base heights fixed per relief.

**Next steps:**
1. The user checks the two spots and the tall peaks in a new DEV_TEST world.
2. Review (redraw the preview diagram first).

## 2026-12-27 10:44 — Increment 14 (mountain reliefs: height scale, rolling slopes, plateau) — Phase: Build

**Status:** overridden

**Pending documents:** .claude/workflow/worldgen/NEEDS.md (row added for the height scale, slopes and plateau), doc/design.md ("Mountain reliefs": height scale, slopes, plateau), doc/Modelisation/Packages/mountain_relief_preview.svg (to redraw for this structure)

**Phase & Gate:** Build continued on branch increment-14-mountain-reliefs, uncommitted; replaces the 2026-12-26 21:02 entry. 573 tests pass (forced rerun). Mod deployed to DEV_TEST. Gate: the user checks peaks, slopes and meadow in a new DEV_TEST world and validates the build.

**What changed:**
- User verdict on the 21:02 build: mountains rise well out of flat land, the peaks and slopes border is fine, peaks go up and down; but peaks and slopes look alike, slopes are small mountains already, and the meadow became a huge mountain.
- ReliefFunction gains an optional `height_scale` (0.1 to 4, default 1): its density is read at `base_height + (y - base_height) / height_scale`, through a detached point. DetachedPoint is its own record, shared with ReliefBlend.
- generate_relief_data.py: peaks `height_scale` 1.8; slopes keep their ranges with vanilla's jaggedness replaced by 0; new `plateau` relief (continentalness 0.3 to 1, erosion -0.375 to -0.2225, ridges 0.2667 to 0.5667, no jaggedness, rise 64, blend 64).
- graph.json and the dev-server copy: meadow takes the plateau relief. StaticCheckerTest pins it.
- The height-map command reports each relief's highest surface in the image.
- Seed 1 height maps, radius 384: peaks 285 (223 at a scale of 1.3), slopes 173, plateau 131; images under the dev server's mountain-world-10 and mountain-world-9 worlds.

**Decisions made:**
- User: peaks higher with their shape kept; slopes about half the height of peaks and gently rolling; meadow on a plateau relief lower than mountains.
- Height by vertical stretch of the relief's own density: the shape stays, only taller or lower. Peaks at 1.8 keep the highest seen summit below the build height of 320.
- Slopes rolling by removing vanilla's jaggedness, at scale 1: they reach about half of the peaks' height above sea level.
- Plateau erosion held to vanilla's index 2: up to 0.05 it gave low hills barely above flat land.
- Grove stays on slopes (not asked).

**State of known issues:**
- Peaks at scale 1.8 reach 285 on seed 1; another seed's tallest summit could reach the build height of 320 and be cut flat.
- Contours crowd just inside the border (smoothstep growth); a mountain's low apron spreads 64 blocks into flat land.
- Base heights are fixed per relief (plains 66 is an estimate).

**Next steps:**
1. The user checks a new DEV_TEST world and validates the build.
2. Review (redraw the preview diagram first).

## 2026-12-26 21:02 — Increment 14 (mountain reliefs: self-contained reliefs, rising by vertical squash) — Phase: Build

**Status:** overridden

**Pending documents:** .claude/workflow/worldgen/NEEDS.md (rework rows rewritten), doc/design.md ("Mountain reliefs" rewritten), doc/Modelisation/Packages/mountain_relief_preview.svg (to redraw for this structure)

**Phase & Gate:** Build reworked a third time on branch increment-14-mountain-reliefs, uncommitted; replaces the 19:39 entry. 573 tests pass (forced rerun). Mod deployed to DEV_TEST. Gate: the user checks mountains in a new DEV_TEST world and validates the build.

**What changed:**
- User verdict on the 19:39 build: the stony peaks shape better but far lower; the shared vanilla terrain gave every biome a default shape, lakes in deserts, mountains ringed by water; back to self-contained reliefs, mountains from the relief alone.
- ReliefFunction (density, blend_blocks, optional rise_blocks, base_height). ReliefBlending (blendBlocks, riseBlocks, baseHeight). ReliefColumn holds per relief its weight, squash scale and base. ReliefWeights: increment 13's weights over the distance fields, plus the squash of every rising relief toward its non-rising neighbours (scale 0.02 at their border to 1 at the rise distance, base weighed by closeness).
- ReliefBlend samples each relief through a detached point, squashed for a rising one; the noise settings wrap the blend in `interpolated`. ReliefInput and ColumnReliefWeights removed.
- generate_relief_data.py: per-relief copies of the functions reading the inputs, shared frozen copies of the rest under `biomegraphworldgen:vanilla/`; reliefs plains, peaks, slopes, crag_highlands, flat, flat_ocean; graph.json back to flat and flat_ocean.
- The terrain-mod check unwraps the interpolated marker too.
- Height maps of seed 1, radius 384, same places: scratchpad peaks_squash.png and slopes_squash.png; 7 s each.

**Decisions made:**
- User: self-contained reliefs; peaks from vanilla's peak terrain copied into the relief; rising by vertical squash with a fixed base height per relief.
- Peaks and slopes ridges 0 to 1: held from 0.2667 up, the summits plateaued at the build height.
- Every relief sampled through a detached point: with the chunk's own context the reliefs' inner interpolators returned stale cell values and striped the terrain.

**State of known issues:**
- Contours crowd just inside the border: the smoothstep grows slowly at first, then steeply; a linear or square-root growth would spread it.
- The squashed mountain spreads over 64 blocks into flat land as a low apron (its blend width).
- Peaks against slopes mix finished terrains over 64 blocks; not yet looked at in game.
- Base heights are fixed per relief (plains 66 is an estimate).

**Next steps:**
1. The user checks a new DEV_TEST world and validates the build.
2. Review (redraw the preview diagram first).

## 2026-12-26 19:39 — Increment 14 (mountain reliefs: reliefs as terrain inputs) — Phase: Build

**Status:** overridden

**Pending documents:** .claude/workflow/worldgen/NEEDS.md (rise rows dropped, four rows added in the rework), doc/design.md ("Mountain reliefs" rewritten), doc/Modelisation/Packages/mountain_relief_preview.svg (rework structure)

**Phase & Gate:** Build reworked again on branch increment-14-mountain-reliefs, uncommitted; replaces the 20:15 entry (its clock time was written ahead). 570 tests pass (forced rerun). Mod deployed to DEV_TEST. Gate: the user checks mountains and borders in a new DEV_TEST world and validates the build.

**What changed:**
- User verdict on the 20:15 build: weighing finished terrains cannot blend two forms; peaks not mountainous (no peak, dip, peak again); keep that peaks profile as crag_highlands.
- A relief is now terrain inputs: ReliefFunction holds terrain, continents, erosion, ridges, blend_blocks. ReliefInput (`biomegraphworldgen:relief_input`) is the marker a terrain reads its inputs through, averaged over the reliefs of that terrain by their weights. ReliefBlend sums each terrain by its reliefs' weights. ColumnReliefWeights shares a column's weights between both.
- ReliefWeights in two layers: each terrain by a 24-block falloff from its nearest relief, each relief by a falloff over its own blend width within its terrain. ReliefBlending is (blendBlocks, terrain). Ranks, rise, RiseNoise removed.
- ReliefDistances kept for every relief on the map: the first rework searched per column over a 96-block reach and the spawn area took about 100 s; with the fields it takes about 4 s, and a radius-384 height map 24 s instead of 150 s.
- generate_relief_data.py writes `terrain/vanilla` (vanilla 1.21.1 terrain without caves, every density function and noise copied under the mod's ids) and six reliefs: plains, peaks (ridges free), slopes (ridges free), lowland and ocean (replace flat and flat_ocean), crag_highlands (no biome). graph.json: lowland for 50 biomes, ocean for 9.
- WorldStart.usesThisMod throws when the overworld noise settings' final density is not relief_blend (another pack replaced them). The first dev run tripped it on this mod's own settings (the router wraps inline densities in a holder); fixed by unwrapping.
- Lowland first sat near inland (continentalness -0.11 to 0.03) and flooded into lakes; raised to 0.03 to 0.3, erosion 0.45 to 1.
- Height maps of seed 1 at radius 384, same places as before: scratchpad peaks_inputs.png and slopes_inputs.png.

**Decisions made:**
- User: try the input design; stop with an error when another pack replaced the noise settings; replace flat reliefs; drop ranks and rise; blend width 96.
- Mix between different terrains over 24 blocks each side (the user's "short mix"), a fixed constant for now.
- Frozen terrain copy under the mod's ids (consistency over compatibility, user).

**State of known issues:**
- Height maps show a narrow bright wall winding through lowland in the slopes image and steep edges along some borders; cause not found yet (likely an erosion or jaggedness breakpoint in vanilla's splines inside the held ranges). Whether it reads badly in game is for the DEV_TEST check.
- Lowland still holds many small lakes (no aquifers, water fills below y 63).
- Distance fields: five for seed 1 (one per relief on the map), about 78 MB.
- Terralith and Tectonic are no longer in DEV_TEST mods, so the noise-settings error was seen only on the dev server's false alarm, not with a real terrain mod.

**Next steps:**
1. The user checks a new DEV_TEST world and validates the build.
2. Review.

## 2026-12-26 20:15 — Increment 14 (mountain reliefs: peaks and slopes, rising gradually) — Phase: Build

**Status:** overridden

**Pending documents:** .claude/workflow/worldgen/NEEDS.md (three rows added in Build), doc/design.md ("Mountain reliefs")

**Phase & Gate:** Build reworked on branch increment-14-mountain-reliefs, uncommitted; replaces the 19:15 Build entry. 573 tests pass (forced rerun). Mod deployed to DEV_TEST. Gate: the user checks mountains in a new DEV_TEST world and validates the build.

**What changed:**
- First DEV_TEST look (user): peaks and snowy slopes too clean, too mathematical, too regular; the snowy taiga to grove transition weird; peaks must climb far above grove. Height maps showed height bands parallel to every border, creases at concave corners and a near-cliff where slopes met peaks.
- Ranks: ReliefBlending gains rank and rise variation; ReliefWeights distributes a column's weight down the ranks (a relief rises out of every lower one, each lower one out of its own); ReliefFunction reads rank and rise_variation; a rank-0 relief with a rise fails loud with its name.
- RiseNoise (two octaves of value noise, seeded by the world seed) stretches the rise distance along the border.
- generate_relief_data.py: peaks rank 2, rise 96; slopes rank 1, rise 64; variation 0.6; wider peaks and slopes climate ranges; plains files unchanged.
- Height map command: `/biomegraph heightmap at|biome`, NearestBiome (core), SurfaceHeights (noise fill on detached chunks), HeightImage.
- Height maps of seed 1, radius 384, before and after: peaks around (174, -2002) and snowy slopes around (-1806, -1610), copied to the scratchpad as peaks_before.png, peaks_after.png, slopes_before.png, slopes_after.png.

**Decisions made:**
- User: peaks rise out of slopes through ranks; both noise on the rise and wider climate ranges; height map command first.
- Faster rises (64 and 96 instead of 160), as the user asked.
- The noise scales the distance (not adds to it), so it vanishes at the border and keeps the weights continuous.
- The height map fills chunk noise on detached chunks rather than calling vanilla's per-column height (27 ms a column) or generating real chunks (they would be saved with the relief of the moment).

**State of known issues:**
- After the change the foothills still read as a band along the border on the height maps, less regular than before; whether that looks right in game is for the DEV_TEST check.
- A height map blocks the server thread for its 2.5 minutes at radius 384 (operator debugging command).
- Distance fields: four now (every relief below rank 2), about 63 MB for seed 1.

**Next steps:**
1. The user checks a new DEV_TEST world and validates the build.
2. Review.

## 2026-12-26 19:15 — Increment 14 (mountain reliefs: peaks and slopes, rising gradually) — Phase: Build

**Status:** overridden

**Pending documents:** .claude/workflow/worldgen/NEEDS.md (increment 14 rows), doc/design.md ("Mountain reliefs")

**Phase & Gate:** Build on branch increment-14-mountain-reliefs, uncommitted. 569 tests pass (forced rerun). Mod deployed to DEV_TEST. Gate: the user checks mountains in a new DEV_TEST world and validates the build.

**What changed:**
- core: ReliefBlending (blend and rise per relief); ReliefDistances (nearest-quart fields by an exact distance transform, read through the 3 by 3 quarts around a column); ReliefWeights takes ReliefBlending and applies the rise. Tests: ReliefDistancesTest (against a full search, within a block), ReliefWeightsTest (rise at the border and at the rise distance, smooth growth, no reach outward, two rising reliefs blend half and half).
- mod: ReliefFunction gains optional rise_blocks (0 when absent); WorldStart passes blend and rise, and logs "measuring relief distances".
- tools/generate_relief_data.py: one table of held reliefs (plains, peaks, slopes); plains files regenerate unchanged; peaks and slopes written with rise_blocks 160.
- graphs/biome-graph.json: jagged_peaks, frozen_peaks, stony_peaks take relief/peaks; snowy_slopes, grove, meadow relief/slopes; StaticCheckerTest pins it.

**Decisions made:**
- Distances use nearest-quart fields only for the non-rising reliefs on the map (3 fields, about 47 MB for seed 1), made at map load (0.3 s), not stored in the world map file: they follow from it.
- Short blends keep increment 13's per-column search; only the rise reads the fields.
- A rising neighbour's weight inside another rising region is scaled by its own rise, so a three-way corner with low land does not put full mountain at the low land's edge.

**State of known issues:**
- Unverified until DEV_TEST: how the peaks and slopes ranges look; how 160 blocks of rise looks.
- Spawn area 9.4 s against 8.6 s in increment 13 (one run each).

**Next steps:**
1. The user checks a new DEV_TEST world (for example `/locate biome minecraft:stony_peaks`, `/locate biome minecraft:snowy_slopes`) and validates the build.
2. Review.

## 2026-12-26 18:30 — Increment 14 (mountain reliefs: peaks and slopes, rising gradually) — Phase: Spec

**Status:** validated

**Pending documents:** .claude/workflow/worldgen/NEEDS.md (four increment 14 rows), doc/Modelisation/Packages/mountain_relief.preview.puml, doc/Modelisation/Packages/mountain_relief_preview.svg, doc/Modelisation/Packages/mountain_relief_preview.png

**Phase & Gate:** Spec drafted on branch increment-14-mountain-reliefs (from increment-13-terrain-study c987abb; increment 13 is not on main). Gate: the user validates the needs rows, the diagram and the file list.

**What changed:**
- NEEDS: four rows (shared reliefs; peaks and slopes reliefs; gradual rise from the neighbour's own relief; distances computed once per world map).
- Diagram: new core ReliefBlending (blend and rise per relief) and ReliefDistances (per-relief distance fields over the raster); ReliefWeights gains the rise; mod ReliefFunction gains optional rise_blocks; WorldStart passes both; relief/peaks and relief/slopes written by the generator script; graph.json gives them to six biomes.
- Files: core warp ReliefBlending.java, ReliefDistances.java (new), ReliefWeights.java; tests ReliefDistancesTest, ReliefWeightsTest; mod ReliefFunction.java, WorldStart.java; tools/generate_relief_data.py; mod resources relief/peaks.json, relief/peaks/*, relief/slopes.json, relief/slopes/*; graphs/biome-graph.json; core StaticCheckerTest (graph pin); doc/design.md.

**Decisions made:**
- User: reliefs are shared, not one per biome; modded biomes use vanilla reliefs.
- User: mountains first. Peaks relief for jagged_peaks, frozen_peaks, stony_peaks; slopes relief for snowy_slopes, grove, meadow.
- User: mountains rise gradually from the neighbour's own relief; steep rises are fine, a straight cliff out of nowhere is not; a wider blend is the fallback if the rise looks wrong.
- User: rise distance 160 blocks first, tuned in DEV_TEST.
- Proposed: the rise is measured to the nearest relief that does not rise, so peaks next to slopes do not dip; between rising reliefs the usual blend applies. A rising relief never reaches out into a non-rising neighbour, which keeps the weights continuous at the border.
- Proposed climate ranges from vanilla OverworldBiomeBuilder: peaks at weirdness 0.5667 to 0.7667, erosion -1 to -0.78, mid to far inland continentalness; slopes at weirdness 0.4 to 0.5667, erosion -1 to -0.375, near inland. Final values tuned in DEV_TEST.

**State of known issues:**
- Unverified until Build: memory of one distance field per relief over the raster (float per quart); how 160 blocks of rise looks in 500-block regions; whether held peaks ranges give a mountain range or a uniform high block.
- Held climate ranges give no valleys inside a mountain region.

**Next steps:**
1. The user validates the needs rows, the diagram and the file list.
2. Build.

## 2026-12-26 18:00 — Increment 13 (biome reliefs: plains terrain and flat, blended) — Phase: Report

**Status:** validated

**Pending documents:** none

**Phase & Gate:** Increment 13 done on branch increment-13-terrain-study (a50795d, 871a7c6, 5e755bd, 400b8d1); not merged, not pushed. Gate: the user validates the report, which closes the increment.

**What changed:**
- Biomes carry reliefs (3D terrain forms, vanilla density functions) listed in graph.json; each region draws one from the seed, stored in the world map (format version 2).
- Terrain comes from vanilla's noise generator with the reliefs blended over each one's blend width; biomes get their real surface blocks and features. Placeholder terrain removed.
- Shipped reliefs: plains (vanilla density in the plains' climate ranges, no caves), flat land at y 63, flat ocean floor at y 50; tools/generate_relief_data.py regenerates them.
- All six increment 13 NEEDS rows met; 562 tests pass; the user checked DEV_TEST (plains rolls, real surfaces and features, smooth borders).

**Decisions made:**
- A relief is a density function type in vanilla's registry, so a modpack maker adds one with one JSON file (deviation from the Spec's separate registry).
- ReliefChunkGenerator subclasses vanilla's noise generator only to skip the pre-server biome check.

**State of known issues:**
- Gradle does not see graphs/biome-graph.json as a test input; a graph-only change can leave core tests up to date. Use --rerun-tasks until fixed.
- Only plains has a non-flat relief; every other land biome is flat at y 63, oceans at y 50.
- The graph editor does not edit reliefs yet.
- Spawn area takes 8.6 s on the dev server.

**Next steps:**
1. The user validates the report.
2. Next increment (user): more reliefs.

## 2026-12-26 17:50 — Increment 13 (biome reliefs: plains terrain and flat, blended) — Phase: Commit

**Status:** validated

**Pending documents:** none

**Phase & Gate:** Increment 13 committed on branch increment-13-terrain-study (a50795d, 871a7c6, 5e755bd, plus this workflow commit); not merged, not pushed. Gate: the user validates the commits.

**What changed:**
- a50795d feat(worldgen): reliefs in the graph, the per-region pick, world map format version 2, the relief blend, the relief noise generator and its datapack files; placeholder terrain removed.
- 871a7c6 feat(tooling): tools/generate_relief_data.py.
- 5e755bd docs(worldgen): doc/design.md relief vocabulary and "Biome reliefs"; class diagrams regenerated, those of the placeholder classes and the empty terrain package removed.
- The terrain_relief Spec preview files are removed from doc/Modelisation/Packages.

**Decisions made:**
- Four commits by concern: code with its data and tests, the generator script, the docs, the workflow state.

**State of known issues:**
- Unchanged from the Review: Gradle does not see graphs/biome-graph.json as a test input.

**Next steps:**
1. The user validates the commits.
2. Report.

## 2026-12-26 17:30 — Increment 13 (biome reliefs: plains terrain and flat, blended) — Phase: Review

**Status:** validated

**Pending documents:** none

**Phase & Gate:** Review of the uncommitted increment 13 diff on branch increment-13-terrain-study. Findings fixed; 562 tests pass. Gate: the user validates the review.

**What changed:**
- Fixed: BiomeGraph threw IllegalArgumentException for reliefs given to an unknown biome or listing a relief twice, which GraphReader reported as "is not valid JSON". Both are now GraphRuleException on field reliefs; GraphReaderTest checks the exact message; BiomeGraphTest covers the unknown biome and equality.
- Fixed: graphs/biome-graph.json had "reliefs" right after "id", not where GraphWriter puts it (last), so the editor's next save would have reordered every biome. StaticCheckerTest now pins the file as the legacy import with plains as spawn and the first reliefs; the file was reordered to match.
- Added tools/generate_relief_data.py (user); it regenerates the committed relief and noise-settings files byte for byte.

**Decisions made:**
- Kept: the "has no relief" check runs twice, in WorldStart before the 40 s of generation (with the registered-relief check) and in ReliefPick (core, for any caller).

**State of known issues:**
- The Build's 560-test run did not rerun the core tests after graphs/biome-graph.json changed: Gradle does not see that file as a test input, so the test task was up to date. The StaticCheckerTest failure showed up only once core sources changed. Not fixed here (build setup outside the increment); a forced rerun (--rerun-tasks) avoids it.

**Next steps:**
1. The user validates the review.
2. Commit: regenerate the class diagrams, delete the terrain_relief preview files, commit.

## 2026-12-26 16:50 — Increment 13 (biome reliefs: plains terrain and flat, blended) — Phase: Build

**Status:** validated

**Pending documents:** .claude/workflow/worldgen/NEEDS.md (increment 13 rows), doc/design.md ("Vocabulary", "Biome reliefs")

**Phase & Gate:** Build on branch increment-13-terrain-study, uncommitted. 560 tests pass. Mod deployed to DEV_TEST. Gate: the user checks a new DEV_TEST world (plains rolls, other land flat at y 63, oceans flat at y 50, slopes at plains borders, real surface blocks and features) and validates the build.

**What changed:**
- core: ReliefId; BiomeGraph reliefs per biome (graph.json "reliefs", read and written); ReliefPick (one relief per region from the seed); WorldMap holds each hex's relief; WorldMapFile format version 2 stores relief names and each hex's relief index; ReliefWeights (smoothstep falloff over each relief's blend width, normalised). PlaceholderBlocks removed.
- mod: ReliefFunction (density function type biomegraphworldgen:relief: density, blend_blocks); ReliefBlend (type biomegraphworldgen:relief_blend, weighs every registered relief per column, per-thread column cache); RegisteredReliefs; ReliefChunkGenerator (vanilla noise generator, pre-server biome check skipped); WorldStart checks every graph relief exists and picks reliefs at creation; ActiveWorld holds the relief weights. PlaceholderChunkGenerator and PlaceholderPalette removed.
- datapack: overworld noise settings overridden (final_density and initial_density_without_jaggedness = relief_blend, aquifers off, vanilla surface rule); reliefs relief/plains (+ relief/plains/* copies of vanilla's chain), relief/flat, relief/flat_ocean; dimension uses biomegraphworldgen:relief_noise.
- graphs/biome-graph.json: plains takes relief/plains, the 9 ocean biomes relief/flat_ocean, the rest relief/flat.

**Decisions made:**
- Deviation from the Spec diagram: a relief is a density function of a new type in vanilla's density_function registry, not a separate datapack registry. Same use for a modpack maker (one JSON file), and vanilla resolves its references.
- Deviation from the Spec diagram: a small NoiseBasedChunkGenerator subclass, since vanilla's validate reads the biome list on the world screens before any server exists.
- The blend is wired with every registered relief, since vanilla wires the noise settings before the world map exists; the world map is checked against the registered reliefs.
- User: the generator script is kept in the repo (tools/generate_relief_data.py); it reads vanilla's JSON from the client jar and regenerates the committed files byte for byte.
- Plains climate ranges: continentalness -0.11 to 0.3, erosion -0.2225 to 0.45, ridges 0.3 to 0.4 (ridges range chosen; tune if DEV_TEST shows it off).

**State of known issues:**
- DEV_TEST checked by the user (2026-12-26): plains rolls very well; biomes show their own surface blocks and features (TerraBlender's surface rules reach the overridden noise settings); blends at plains borders look fine.
- Same terrain in two runs: checked only through the stored world map and spawn position, not block by block (chunk files carry timestamps).
- Spawn area takes 8.6 s on the dev server.

**Next steps:**
1. The user checks a new DEV_TEST world and validates the build.
2. Review.

## 2026-12-26 16:00 — Increment 13 (biome reliefs: plains terrain and flat, blended) — Phase: Spec

**Status:** validated

**Pending documents:** .claude/workflow/worldgen/NEEDS.md (six increment 13 rows), doc/Modelisation/Packages/terrain_relief.preview.puml, doc/Modelisation/Packages/terrain_relief_preview.svg, doc/Modelisation/Packages/terrain_relief_preview.png

**Phase & Gate:** Spec drafted on branch increment-13-terrain-study (from main b6a835a). Gate: the user validates the needs rows, the diagram and the file list.

**What changed:**
- Roadmap item 2 (terrain study) turned into a first build by the user: feasibility is found by building.
- NEEDS: six rows (vocabulary; reliefs per biome in graph.json; one relief per region stored in the world map; plains, flat and flat ocean reliefs; relief blending; vanilla noise generator with real surface blocks and features).
- Diagram: new graph ReliefId and BiomeGraph reliefs, layout ReliefPick, WorldMap reliefs and WorldMapFile version 2, mod Relief (datapack registry), ReliefBlend (density function type), ReliefWeights; datapack dimension, noise settings and relief files; PlaceholderChunkGenerator, PlaceholderPalette and PlaceholderBlocks removed.

**Decisions made:**
- User: a biome takes one or more reliefs, set in the graph; the graph editor UI is a later increment, graph.json is edited directly here.
- User: reliefs are vanilla density functions; the mod only redistributes them per biome. A modpack maker adds a relief through a datapack.
- User: first reliefs: vanilla plains (overworld density held in the plains' climate ranges) and perfectly flat, plus a flat ocean relief; blending is tested between them.
- User: vocabulary relief, region shape, relief blending.
- User: blend width 24 blocks each side by default, per relief; width 0 is the opt-out.
- User: several reliefs: one picked at random per region (not per hex), stored in the world map.
- User: real surface blocks and features; TerraBlender dependency acceptable; slower generation than vanilla acceptable; caves out of scope.
- The generator becomes vanilla's NoiseBasedChunkGenerator with noise settings whose final density is the relief blend (user agreed).

**State of known issues:**
- Unverified until Build: whether a relief's density function can be wired by vanilla when the set of reliefs comes from a datapack registry (the blend maps every registered relief); whether TerraBlender's surface rules reach these noise settings; whether "plains held in its ranges" rolls like vanilla plains.
- The world map is made lazily during level creation; the noise settings' random state is wired in the same constructor, so the blend must not need the world map to be wired.

**Next steps:**
1. The user validates the needs rows and the diagram.
2. Build.

## 2026-12-26 15:15 — Increment 12 (player worlds keep their world map) — Phase: Report

**Status:** validated

**Pending documents:** none

**Phase & Gate:** Increment 12 done on branch increment-12-loading-progress (6970388, d3f92af, 3402a72, af6f4a7); not merged, not pushed. Gate: the user validates the report, which closes the increment.

**What changed:**
- A player world keeps its world map (layout, shaped raster, spawn hex) in biomegraph/minecraft/overworld.worldmap: made once at creation, read on every later load. Reopening seed 1 takes 0.5 s instead of about 44 s; the file is 405 KB.
- The map no longer depends on the graph or the mod's code: biomes by name, the nearest edge quart beyond the raster, the fingerprint removed; only an unregistered biome or a damaged or unknown-version file stops a load.
- The map is made while the server creates its levels: vanilla's loading screen shows and the window stays responsive; a failure crashes the game with the full message (checked in DEV_TEST by the user).
- Vocabulary: player world, library world, world map; saved worlds renamed to library worlds in code.
- 550 tests in 71 classes pass.

**Decisions made:**
- Roadmap item 1 (progress on screen) closed by this increment: no screen of the mod's own and no failure screen.

**State of known issues:**
- Graph independence is shown by structure rather than a test per kind of graph edit.
- Leftover untracked dev-server folders probe-world-5, probe-world-5-missing, probe-world-6.

**Next steps:**
1. The user validates the report; then a merge into main only if the user asks.
2. Next roadmap item: 2, the terrain approach study.

## 2026-12-26 15:00 — Increment 12 (player worlds keep their world map) — Phase: Commit

**Status:** validated

**Pending documents:** none

**Phase & Gate:** Commits made on branch increment-12-loading-progress; not merged, not pushed. Gate: the user validates the commits.

**What changed:**
- 6970388 refactor: rename saved worlds to library worlds (rename-only tree; core tests and builder and solver test compilation checked in a separate worktree).
- d3f92af feat(worldgen): keep each player world's world map in its save.
- 3402a72 docs(worldgen): document stored world maps and the vocabulary (design.md; regenerated diagrams; stale diagrams of removed and renamed classes deleted; preview files removed).
- This workflow commit.

**Decisions made:**
- The world map code goes in one commit across core and mod: BentWorld's change alone would leave the mod uncompilable.

**State of known issues:**
- Leftover dev-server folders mod/runs/server/probe-world-5, probe-world-5-missing and probe-world-6 (not tracked).

**Next steps:**
1. The user validates the commits.
2. Report, then a merge into main only if the user asks.

## 2026-12-26 14:30 — Increment 12 (player worlds keep their world map) — Phase: Review

**Status:** validated

**Pending documents:** core/src/main/java/biomegraph/io/WorldMapFile.java, core/src/main/java/biomegraph/warp/CellRaster.java, mod/src/main/java/biomegraph/mod/ActiveWorld.java, mod/src/main/java/biomegraph/mod/WorldStart.java, doc/design.md ("Player worlds keep their world map")

**Phase & Gate:** Review findings applied, uncommitted. Gate: the user validates the Review.

**What changed:**
- Three reviews (correctness of the diff; standards of the core files; standards of the mod files and design.md). Findings checked against the code; the user agreed to fixes A1-A10, B1-B3 and the tidiness fixes.
- A1: the active world (palette included) is built before the map is stored, so a map the mod cannot use is never kept.
- A2: a damaged file names itself for a bad biome name, a radius past 100 or a raster past 2^25 quarts, checked before allocating.
- A3: CellRaster rejects zero, negative and overflowing sizes.
- A4: ActiveWorld start, stop and preparing share one lock, so a stopping server's map cannot become the next server's.
- A5: a biome without a holder fails loud, naming the biome (ActiveWorld, PlaceholderPalette).
- A6: holders kept in biome name order (vanilla orders features by the biome list; Map.copyOf order varied per JVM run since increment 10).
- A7: WorldMapStore uses Files.notExists, so an unknown file state fails loud instead of overwriting.
- A8, B2: the write is forced to disk before the move, and a failed write deletes its part file.
- A9: PlaceholderBlocks rejects a biome listed twice.
- A10: tests for a wrong magic number in compressed data, a radius outside the limits, raster sizes outside the limits, a spawn hex outside the layout, a failed write leaving no file, and raster sizes.
- B1: FORMAT_VERSION documents that it also covers the hex cell order and the placeholder block order; WorldMapFileTest pins the cell order (hex centres at radius 40), PlaceholderBlocksTest the block order.
- Tidiness: loop bodies extracted, `in` renamed, header constants named, a Runnable timed step, shorter comments, the log names the library world file instead of its index (UsableLibraryWorlds gains usableNames), "player world" wording, design.md world map definition names the spawn hex.
- 550 tests in 71 classes pass. Dev server, new player world probe-world-6, seed 1: same layout 63ba4981… from library world biome-graph-r40-3.txt and raster aac5e61a…, generation 38.6 s; reopen done in 0.5 s; no part file left. DEV_TEST redeployed with this build.

**Decisions made:**
- User (B3): world creation still requires every graph biome to be registered, not only those the new map uses.
- Dropped: QUART_AREA_BLOCKS and isInsideMap(int) are used elsewhere; splitting ActiveWorld, WorldStart, WorldMapFile or the CellRaster fingerprint into more classes; the spawn at the hex centre after bending (increment 10 and 11 behaviour, checked in DEV_TEST).

**State of known issues:**
- Graph independence is shown by structure (reading takes no graph) rather than a test per kind of graph edit.
- Leftover dev-server folders mod/runs/server/probe-world-5, probe-world-5-missing and probe-world-6 (not tracked).

**Next steps:**
1. The user validates the Review.
2. Commit: the rename as its own commit, then the world map, the mod start-up, docs with regenerated diagrams (preview files removed), and workflow files.

## 2026-12-26 13:50 — Increment 12 (player worlds keep their world map) — Phase: Build

**Status:** validated

**Pending documents:** .claude/workflow/worldgen/NEEDS.md (increment 12 rows), doc/design.md ("Vocabulary", "Player worlds keep their world map"), core/src/main/java/biomegraph/warp/WorldMap.java, core/src/main/java/biomegraph/io/WorldMapFile.java, mod/src/main/java/biomegraph/mod/WorldMapStore.java, mod/src/main/java/biomegraph/mod/ActiveWorld.java, mod/src/main/java/biomegraph/mod/WorldStart.java

**Phase & Gate:** Build done on branch increment-12-loading-progress, uncommitted. Gate: the user checks DEV_TEST (seed 666 crashes with the message; a normal seed shows vanilla's loading screen and opens; reopening is quick) and validates the Build.

**What changed:**
- Rename to the vocabulary: SavedWorld, SavedWorlds, SavedWorldsReport, UsableSavedWorlds and their tests become LibraryWorld..., with variables, messages and docs (34 files).
- New WorldMap (layout, raster, spawn hex; nearest edge quart beyond the raster; biomes in name order) replacing BentMap; BentWorld holds the raster; CellRaster gains a public factory and bounds.
- New WorldMapFile (deflated, magic and version, biome names, atomic write) and WorldMapStore (one file per dimension in the player world).
- ActiveWorld makes or reads the map on first demand, while the server creates its levels; WorldStart reads the stored map or generates, shapes and stores it, logging each stage with its time.
- PlaceholderBlocks takes the map's biome list. FingerprintFile, GraphFingerprint and GraphBundle's fingerprint removed with their tests.
- Tests: WorldMapTest (5), WorldMapFileTest (7); PlaceholderBlocksTest, GraphBundleTest updated. 541 tests in 71 classes pass.
- Dev server, seed 1: creation 44.4 s with "world map stored" (405 KB, same hashes as increment 11); reopen 0.5 s with "world map read"; reopen after graph.json changed: same hashes; copy with a renamed biome: stops naming it.
- DEV_TEST: jar deployed with one local line making seed 666 fail ("LOCAL DEV_TEST FAILURE PROBE, NOT COMMITTED"), to be removed before the Commit phase.

**Decisions made:**
- User: the failure screen is dropped; a crash with a clear log is enough. Found from the 1.21.1 client source: the client waits without drawing until the server creates its levels, so work at ServerAboutToStart froze the window and a failure hung it; vanilla has no screen for a server failing at start-up.
- Following from it: the world map is made on first demand, inside level creation, after the client shows vanilla's loading screen; a failure then crashes the game with vanilla's crash report.
- The spawn hex is stored in the world map, so a player world whose creation stopped before Minecraft saved its spawn still spawns on the hex chosen at creation (not in the diagram).
- WorldMap is built from BentWorld's raster in the mod, not held by BentWorld: the bender does not know the spawn hex (deviation from the diagram).
- Biome order for the file and the placeholder blocks: name order.

**State of known issues:**
- The local failing line in WorldStart.created must be removed before the Commit phase and DEV_TEST redeployed.
- Graph independence is shown by structure (reading takes no graph) rather than a test per kind of graph edit.
- Leftover dev-server folders mod/runs/server/probe-world-5 and probe-world-5-missing (not tracked).

**Next steps:**
1. The user checks DEV_TEST and validates the Build.
2. Remove the failing line, redeploy, then Review.

## 2026-12-26 13:00 — Increment 12 (player worlds keep their world map) — Phase: Spec

**Status:** validated

**Pending documents:** .claude/workflow/worldgen/NEEDS.md (six increment 12 rows; two increment 10 rows marked replaced), doc/Modelisation/Packages/mod.preview.puml, doc/Modelisation/Packages/mod_preview.svg, doc/Modelisation/Packages/mod_preview.png

**Phase & Gate:** Spec drafted on branch increment-12-loading-progress (roadmap committed c905d57). Gate: the user validates the needs rows, the diagram and the file list.

**What changed:**
- Opened as roadmap item 1, loading-screen progress. The user narrowed it: no screen of the mod's own, vanilla's loading screen is kept, stage detail goes to the log, only on player-world creation (log is enough on servers).
- Asked why every load regenerates the world, the user decided that a player world keeps its world map, stored in its folder: made once at creation, read on every later load.
- NEEDS: six rows (vocabulary; stored world map; map independent of graph and code; loading stops only on a missing biome or a bad file; failure on vanilla's error screen; stage logging). The increment 10 rows "generation at every server start" and "changed graph stops loading" are marked replaced.
- Diagram: mod package extended with WorldMapStore, WorldMap (core warp), WorldMapFile (core io), changed ActiveWorld, WorldStart, PlaceholderPalette, BentWorld, CellRaster; FingerprintFile and GraphFingerprint removed; SavedWorlds and UsableSavedWorlds renamed.

**Decisions made:**
- User: vocabulary: player world (a Minecraft save), library world (a layout in the graph pack, formerly saved world), world map (a player world's final biome map). Code, messages and docs renamed to it, in a commit of its own; the graph pack's `worlds/` folder keeps its name.
- User: the whole world map is stored, layout and shaped raster, so neither a graph change nor a mod update changes an existing player world.
- User (option b): loading stops only when the stored map names a biome no loaded mod or datapack registers, or the file is bad; a changed graph pack no longer stops loading (new dimension graphs will come). The fingerprint file goes.
- User (option a): beyond the stored raster each block reads the raster's nearest edge quart; outer ocean borders run straight from the raster's edge, nothing is recomputed from code.
- User: failures show in full on vanilla's error screen with its back-to-menu button; checked in DEV_TEST with a local build made to fail on one seed, never committed.
- User: no migration of player worlds made before this increment (the mod is unreleased); a player world without a map file is treated as new.
- One map file per dimension, compressed, with a format version; biomes stored by name; placeholder blocks follow the stored map's biome order.

**State of known issues:**
- How a start-up failure reaches vanilla's error screen is not yet known; found in Build.
- Map file size not measured (layout 4,921 hexes, raster about 2,100 by 1,800 quarts before compression).

**Next steps:**
1. The user validates the needs rows and the diagram.
2. Build: rename to the vocabulary (own commit), WorldMap and WorldMapFile, WorldMapStore and the start-up path, the failure screen, tests, dev server checks, deploy to DEV_TEST.

## 2026-12-26 12:30 — Increment 11 (bent and jittered hex borders) — Phase: Report

**Status:** validated

**Pending documents:** none

**Phase & Gate:** The user validated the commits and asked to merge into main. Branch increment-11-border-bending merged into main (no push). Increment 11 closed.

**What changed:**
- Commits: 38ee72e feat(hex): map points between blocks, rim hexes and exact centres; a1aa7cb feat(warp): bend and jitter hex borders, checked against the graph; 3b31466 feat(builder): write images of bent and jittered worlds; f23a87b feat(mod): shape the world's borders at server start; 9817803 docs(worldgen): describe the bent and jittered borders; 55ee620 chore(workflow): record increment 11 spec, build, review and commit.
- NEEDS: the look row is met in DEV_TEST.

**Decisions made:**
- User: increment 11 is merged into main; no push.

**State of known issues:**
- Area bumps are uncapped (option A): 4.6% of sides push past their room, at most 43 blocks.
- Loading stops only when all five scales break a rule; 100 of 100 generated seeds kept scale 1.0.
- Every world load costs the generator's time, about 40 s in the dev server, plus about 3 s of shaping.

**Next steps:**
1. The user names the next increment.

## 2026-12-26 12:00 — Increment 11 (bent and jittered hex borders) — Phase: Commit

**Status:** validated

**Pending documents:** none

**Phase & Gate:** The user validated the review fixes. Committed on branch increment-11-border-bending in six commits (hex, warp, builder, mod, docs, workflow); nothing merged or pushed. Gate: the user validates the commits before Report.

**What changed:**
- 38ee72e feat(hex): points between blocks, rim hexes, exact centres, shared steps.
- a1aa7cb feat(warp): the bend, jitter, raster, specks, check and fallback.
- 3b31466 feat(builder): the image tool, shared seed generation and thread count.
- f23a87b feat(mod): shaping at server start, fallbacks logged.
- docs(worldgen): design.md section and regenerated class diagrams; the warp preview files are deleted.
- chore(workflow): NEEDS and STATE for increment 11.

**Decisions made:**
- Generated diagrams were written with CRLF; git stores them as LF, so only real changes are committed.

**State of known issues:**
- None new. The measurement probes stay in the scratchpad and are not committed.

**Next steps:**
1. The user validates the commits.
2. Report: close increment 11, update the memory note; merge into main only if the user says so.

## 2026-12-26 11:30 — Increment 11 (bent and jittered hex borders) — Phase: Review

**Status:** validated

**Pending documents:** doc/Modelisation/Packages/warp.preview.puml, doc/Modelisation/Packages/warp_preview.svg, doc/Modelisation/Packages/warp_preview.png (deleted at Commit, after the diagrams are regenerated)

**Phase & Gate:** The user validated the Build in DEV_TEST. Three reviews ran (warp classes; tests, builder and mod; architecture and docs). The user agreed to fix every finding but three dropped ones, the shared region labelling included, and chose option A for the uncapped area bumps. Fixed, tested, measured, re-checked on the dev server, redeployed. Gate: the user checks the fixes before Commit.

**What changed:**
- A sample no jittered outline takes, enclosed by outlines, is a gap: between border hexes it becomes border; next to a map hex it is read as that hex and breaks the scale (new rule GAP), so a weaker scale is tried. A bent point inside the map that no hex covers fails with its position (it used to crash with an index error or fall back silently).
- Specks read only neighbours in pieces that stay, in rounds, so touching specks no longer trade cells; one shared labelling (RegionPieces) serves SpeckAbsorber and RasterRegions (union-find removed); LayoutRegions is built once per attempt.
- BentMap: the world's biome map; past the raster's edge it reads the rim hex at the bent point, as the edge does, so no seam shows in the outer ocean. BentWorld holds it and lists why each stronger scale was rejected; WorldStart logs each fallback as a warning.
- WorldBender names seed, world and scale on any failure while shaping. The rasterizer's failure message keeps its cause.
- Settings: one finite, non-negative check (SettingRules) for WarpSettings, JitterSettings and BorderWarp's strength (NaN and infinity were let through).
- HexBlockMapping.rimCellAt fails at the map centre; exact hex centres and HexLattice.steps/stepAt are shared, so EdgeJitter no longer repeats hex geometry. HexOutline derives insideMap from its cell. The 5% and the quart area are one constant each.
- BorderWarp, CellRasterizer, DeterministicSine, BentPoint and BendCheck are package-private; CellRaster exposes a read view by quart. BentMapImage moved to builder (no image code in the mod jar). The tools' thread count lives in SeedGeneration; BendImageCommand rejects a repeated scale.
- Docs: design.md no longer claims no overlap, notes the gaps and the uncapped bumps, and its Known limits line is current; Javadoc fixes (hex area, "gains").
- Tests: pinned raster hash of a world shaped by the world setting; grid allowance just inside and outside; borderQuartEdges; rimCellAt west, north, beyond the map and at the centre; HexLattice steps; AreaBalance solution and wrong length; every settings check with its value in the message; nested specks, a border speck, the tie order; corner just under the limit; a missing outline recorded as gaps; the raster margin judged by bending the quarts just outside it; BentMap at and past the raster's edge; CommandArguments numbers. 544 tests pass in 72 classes.

**Decisions made:**
- User: area bumps stay uncapped (option A). Measured over 20 seeds: 4.6% of sides need more than their room, median 3.7 and at most 43 blocks beyond it (sides shortened by moved corners). Docs say so.
- User: the shared labelling is part of the fix.
- User: a crash while jittering must be measured and avoided; gaps by a map hex became a broken rule of the scale, not a crash.
- Dropped: a free core during world creation (the user wants all cores for the game), the old partial path in an earlier STATE entry, overlap of a few samples (decided at Build).

**State of known issues:**
- Measured: 0 of 1,000 seeds have a gap next to a map hex at any of the 5 scales (gaps occur only in the border ring: 15 samples over 20 seeds). 100 of 100 generated seeds land on scale 1.0 through the full game path, none falls back, none fails; shaping 4.0 s on average, 4.3 s at most on 6 threads; generation 53.9 s on average, 57.7 s at most with 6 seeds side by side.
- Loading stops only if all five scales break a rule, the last being plain hexagons with no bend or jitter.
- Dev server, fresh world, seed 1: world 63ba4981…, raster aac5e61a… as before the fixes, generation 37.5 s, shaping 2.9 s, Done in 41.6 s. Redeployed to DEV_TEST.
- Untested: AreaBalance's no-convergence throw (would need an injected iteration cap).

**Next steps:**
1. The user checks the fixes.
2. Commit: regenerate diagrams, delete the preview files.
3. Report, then merge into main if the user says so.

## 2026-12-25 22:00 — Increment 11 (bent and jittered hex borders) — Phase: Build

**Status:** validated

**Pending documents:** doc/Modelisation/Packages/warp.preview.puml, doc/Modelisation/Packages/warp_preview.svg, doc/Modelisation/Packages/warp_preview.png (deleted at Commit, after the diagrams are regenerated)

**Phase & Gate:** Build done on branch increment-11-border-bending, nothing committed. Gate: the user walks a new world in DEV_TEST (mod deployed) and validates the look and the build.

**What changed:**
- Core `warp`: JitterSettings, EdgeJitter, WavySide, AreaBalance, HexOutline, JitteredHexes, SpeckAbsorber added; WarpSettings now holds the bend strength, the jitter and the scales; CellRasterizer reads the jittered hex at each bent point; WorldBender tries scales; BendCheck's area rule gains the grid allowance; RasterRegions counts border quart edges; BentMapImage draws the raster.
- Core `hex`: HexBlockMapping gains cellAt and isInsideMap for points between blocks, the map extents, hex area and side, radius, width and rimCellAt.
- Builder: BendImageCommand and the `bendImages` task; SeedGeneration taken out of GenerateCommand for both commands; CommandArguments reads non-negative numbers.
- Mod: WorldStart bends and jitters after generating, on all processors, and logs scale, raster hash and time; ActiveWorld reads the raster, the unshaped mapping beyond it.
- Tests for every new class; doc/design.md section "Bent and jittered borders".

**Decisions made:**
- User: area rule loosened by the grid's rounding along each region's border (option b): 1.5 quarts per square root of its border length in quart edges, on top of 5% of one hexagon. Every area failure in the 5-seed run was this rounding (450 to 690 blocks² against 433); the shapes keep area exactly.
- Waves fade with a squared sine near corners: with a plain sine, sides crossed each other at corners (44 outlines of 4921).
- Wave plus area bump stays within the side's room: the bump takes its share first.
- Where neighbouring outlines still overlap by a few grid samples (0 to 16 per world, from moved corners and bumps), the hex drawn last takes them; the check judges the resulting map. Not a rule of its own (a deviation from the drawn diagram, which had none either).
- Border points, also inside the jittered border ring, read the rim hex in their direction, so the endless ocean beyond the map is unchanged.

**State of known issues:**
- `JitteredHexes.draw` takes no thread count (diagram showed one): 0.35 s single-threaded.
- Generation alone ran up to 63 s in the 20-seed probe with 6 seeds side by side; in the dev server one seed took 40.5 s.
- An error line about spawn placements comes from the added biome mods, not from this mod.

**Next steps:**
1. The user starts a new world in DEV_TEST, flies over borders, and validates.
2. Review, Commit (regenerate diagrams, delete the warp.preview files), Report.

## 2026-12-25 10:00 — Increment 11 (bent and jittered hex borders) — Phase: Spec

**Status:** validated

**Pending documents:** doc/Modelisation/Packages/warp.preview.puml, doc/Modelisation/Packages/warp_preview.svg, doc/Modelisation/Packages/warp_preview.png (deleted at Commit, after the diagrams are regenerated)

**Phase & Gate:** Spec reopened during Build. The user rejected the look of the bend alone (strengths 14 to 60: swirls and strands) and asked for the old mod's edge jitter. Probe images were rendered for jitter alone and for a bend under the jitter; the user picked bend strength 10 with a jitter of 4 wave points, 28 blocks per side and 20 blocks per corner. Gate: the user validates the amended rows, the amended diagram and the proposals below.

**What changed:**
- NEEDS: rows for the look, legality, fail loud and the image tool now name the bend plus jitter setting instead of a bend strength.
- Diagram draft amended: new EdgeJitter, JitteredHexes and SpeckAbsorber in `warp`; JitterSettings next to WarpSettings; CellRasterizer reads the jittered hex at each bent point.
- Built so far and kept: DeterministicSine, WarpSettings, BentPoint, BorderWarp, CellRaster, CellRasterizer, RasterRegions, BendCheck, BendViolation, WorldBender, BentWorld, BentMapImage, BendImageCommand, the mod wiring; their tests pass.

**Decisions made:**
- User: the look is a gentle bend (strength 10) under the edge jitter (4 points, 28 blocks per side, 20 blocks per corner); stronger jitter leaves specks cut off from their region.
- User: corners move as well as sides.
- Approach: each hex side becomes a wavy line through 4 offset points, smoothed 3 times, between its moved corners; both hexes on a side compute the same line from the corner positions, so no gap or overlap. The jittered hexes are drawn once on a 2-block grid; each quart reads the jittered hex at its bent point.
- Proposed, to confirm: each side's wave adds no net area, and each corner's move is evened out across its 3 hexes by small extra bumps on its 3 sides, so the area rule can hold; measured, not assumed.
- Proposed, to confirm: specks are prevented at the source (each side's wave fades out near the corners) and any piece still smaller than 5% of a hexagon (27 quarts) takes the cell around it before the check runs; the check stays strict.
- Proposed, to confirm: fallback settings scale bend and jitter together, 100%, 75%, 50%, 25%, then none; a world that fails every one stops loading.

**State of known issues:**
- In the probe, every setting breaks the area rule (about 80 regions) and splits 41 to 65 regions into small specks; the area-neutral jitter and the speck rule above are untested.
- Probe timing on the saved world at 6 threads: jitter 0.5 s, bend plus lookup 3.3 s.

**Next steps:**
1. The user validates the amended rows, the diagram and the three proposals.
2. Build test first: EdgeJitter (shared sides, area-neutral), JitteredHexes, SpeckAbsorber; wire into CellRasterizer and WorldBender; image run over 5 generated seeds; then the 20-seed probe, timing, determinism and DEV_TEST.

## 2026-12-23 10:00 — Increment 11 (bent hex borders) — Phase: Spec

**Status:** validated

**Pending documents:** doc/Modelisation/Packages/warp.preview.puml, doc/Modelisation/Packages/warp_preview.svg, doc/Modelisation/Packages/warp_preview.png (deleted at Commit, after the diagrams are regenerated)

**Phase & Gate:** The user opened increment 11 with its needs: the hexagons cannot be guessed, bending does not make a world invalid by changing neighbours or sizes, bent borders look like natural borders. Choices settled in discussion; NEEDS rows drafted (7); class diagram drafted. Gate: the user validates the rows, the diagram and the open proposals.

**What changed:**
- NEEDS: seven rows for bent borders (hidden hexagons, legality kept, polygonal worlds unchanged, fail loud, 60 s, determinism, image tool).
- Diagram draft: new core package `warp` (WarpSettings, BorderWarp, BentPoint, DeterministicSine, CellRaster, CellRasterizer, RasterRegions, BendCheck, BendViolation, WorldBender, BentWorld); builder BendImageCommand; mod WorldStart and ActiveWorld changed.
- Branch increment-11-border-bending cut from main.

**Decisions made:**
- User: saved worlds and generated worlds stay polygonal; the generated world is bent only on its way into Minecraft.
- User: the shape rule is judged on the hex layout; bending must not change a biome's general shape.
- User: every world is checked at server start; if no strength passes, loading stops with a message (fail loud).
- User: the strength is picked by looking at generated images over several worlds.
- User: "natural" means the shape of the border line; terrain blending stays for terrain shaping.
- User: the area tolerance is absolute, 5% of one hexagon (433 blocks² at 100-block hexes), not a share of the region, so larger biomes get no more leeway.
- User: world creation stays within 60 s in total, bending included; compromise only if that proves impossible.
- Approach (from the old mod, adapted): a sum of divergence-free sine waves, each point carried along the flow (cannot fold, keeps area); waves not snapped to a tile (the map is finite); strengths tried strongest first. The checked quart raster of hex cells becomes the world's biome map, so chunk generation looks cells up instead of bending again. Beyond the raster, the unbent rim mapping.
- Proposed, to confirm: a required contact is kept when the region still shares at least one hex edge's length (58 blocks) of border with one of its alternatives; the probe for the legality row uses 20 seeds, as the generator measurement does.

**State of known issues:**
- Unmeasured cost: about 3.5 million quarts over the R40 map; a rough estimate is 70 to 110 s on one thread, about 8 s on 12. To fit, the sine must be fast and deterministic and the flow steps few; the old mod used 40 waves and 8 steps.
- The beach is the only elongated biome; a one-hex-wide strip can be pinched in two by a strong bend; the check catches it, and the strength picked must keep beaches whole.

**Next steps:**
1. The user validates the NEEDS rows, the diagram and the two proposals.
2. Build test first: warp field and determinism, raster, check, bender, image tool; then the mod; then timing on the dev server and the image review.

## 2026-12-22 10:00 — Increment 10 (the mod in Minecraft, placeholder terrain) — Phase: Report

**Status:** validated

**Pending documents:** none

**Phase & Gate:** The user validated the review fixes and asked to go ahead. Committed on branch increment-10-minecraft-mod; merged into main as the user decided (no push). Increment 10 closed.

**What changed:**
- Commits: 26019c0 feat(core): mark spawn biomes in the graph; 2b59694 refactor(core): check a world's hex count when it is built; 8d90f1e feat(core): map block columns to hexes; 9688ff5 feat(core): choose the spawn hex; 076b24a feat(core): fingerprint a graph and its saved worlds; 115c7b5 feat(core): pick the saved worlds a game can start from; b585375 feat(core): assign a placeholder block per biome; 94317db build(mod): add the NeoForge mod module; 00b1cd5 feat(mod): place the generated world in Minecraft; ddeb393 docs(worldgen): describe the Minecraft integration; 248fc73 docs(worldgen): regenerate class diagrams for the mod.
- Diagrams regenerated with the mod sources (new mod and terrain packages); mod.preview.puml, mod_preview.svg and mod_preview.png deleted.
- NEEDS: the seven mod rows are met.

**Decisions made:**
- User: increment 10 is merged into main (increments 2 to 10 arrive with it); no push.
- User: next increment is border jitter (increment 11), with the old mod's needs: strong bends that hide the hexagons entirely, sizes not changed enough to break a rule.

**State of known issues:**
- Hex borders are perfect hexagons until increment 11.
- Every world load costs the generator's time, about 40 s on the current graph.
- The mod's overworld file replaces the overworld for every world preset, superflat included; only a world datapack replacing the overworld opts a world out.

**Next steps:**
1. Increment 11 Spec: border jitter, starting from the old mod's DivergenceFreeWarp (flow mode, no folding).

## 2026-12-20 20:00 — Increment 10 (the mod in Minecraft, placeholder terrain) — Phase: Review

**Status:** validated

**Pending documents:** doc/Modelisation/Packages/mod.preview.puml, doc/Modelisation/Packages/mod_preview.svg, doc/Modelisation/Packages/mod_preview.png (deleted at Commit, after the diagrams are regenerated)

**Phase & Gate:** The user validated the Build in DEV_TEST (same seed gives the same world, different seeds differ, endless ocean beyond the edge). Three reviews ran (mod classes; core changes and tests; architecture and build). The user agreed to fix findings 1 to 20. Fixed, tested, re-checked on the dev server, redeployed. Gate: the user checks the fixes before Commit.

**What changed:**
- Worlds whose overworld uses another generator get no map, no graph read, no fingerprint (WorldStart.prepare) (finding 1).
- deployToDevTest replaces only the graph pack's data folder and pack file, and fails when the graph or every saved world is missing (2).
- GraphFingerprint makes line endings uniform; pinned value test; LayoutFile writes LF on every system (3).
- An ocean spawn biome is refused at server start (4); every graph biome is resolved against the biome registry at server start (5).
- One owner of the quart-centre point (ActiveWorld) for biomes, blocks and F3 (6).
- FingerprintFile writes atomically and refuses an empty or garbled file (7).
- Core: UsableSavedWorlds (rejected worlds named with their first broken rule) (8); GraphBundle (worlds in name order, fingerprint input) (9); HexBlockMapping.standard with the 100-block width and PlaceholderBlocks (block per biome by graph order) (11); HexLattice.steps shared (12); WorldLayout checks its hex count (15).
- Mod: WorldStart holds start-up (resources, fingerprint, biome checks, generation, log); ActiveWorld keeps the map and lookups (10). GraphBiomeSource takes its holders from ActiveWorld (unit codec). PlaceholderChunkGenerator.getBaseHeight uses the column rule directly, no array (18).
- Tests: HexBlockMappingTest samples the whole map and its surroundings, checks the rim beyond the map, uses sqrt(3)/2, rejects widths below 2 and checks the smallest width (13); LayoutFileTest checks a bad biome line (14); new failure-path tests for fingerprint files, layout length, GraphReader fixtures that fail on a missing anchor (15); new GraphBundleTest, UsableSavedWorldsTest, PlaceholderBlocksTest, WorldLayoutTest.
- Style: blockX/blockZ names, extracted loop bodies, WHY comment for the missing structures, equals on the dimension key, centre computed once in SpawnHex, spawn ids parsed once in GraphReader, source parameter names in LayoutFile, unused minecraft_version removed (16, 17, 19).
- doc/design.md: Minecraft integration section and status line (20); it names the fingerprint as SHA-256.
- 466 tests pass.

**Decisions made:**
- User: border jitter is increment 11, after increment 10 closes; same needs as the old mod: strong bends that hide the hexagons entirely, without changing sizes enough to break a rule.
- User: increment 10 is merged into main when it closes (main is at increment 1, so increments 2 to 10 arrive with it); no push.
- The writer's hex-count check in LayoutFile was removed: WorldLayout now refuses a wrong count when built, so the check could not fire.

**State of known issues:**
- The stronger HexBlockMappingTest found a mapping bug: a block inside a rim hex, near its outer side, was pulled into a neighbouring rim hex. Fixed: a block is rounded to its hex first, and only a block beyond the map is pulled toward the centre. Only rim hexes (border ocean) change.
- Dev server, fresh world, seed 1: hash 63ba4981… as before, 39.2 s, spawn (150, 64, -87), plains 0 blocks away. A superflat world still gets the mod's map: the mod's overworld file replaces the overworld for every preset. A world datapack replacing the overworld with vanilla noise is skipped (no map, no fingerprint, started in 8.5 s).
- Fingerprints of the user's DEV_TEST worlds are unchanged: the graph and saved-world files have no CR.
- Redeployed to DEV_TEST.

**Next steps:**
1. The user checks the fixes.
2. Commit: regenerate diagrams (mod sources included), delete the preview files.
3. Report, then merge into main.

## 2026-12-20 19:00 — Increment 10 (the mod in Minecraft, placeholder terrain) — Phase: Build

**Status:** validated

**Pending documents:** doc/Modelisation/Packages/mod.preview.puml, doc/Modelisation/Packages/mod_preview.svg, doc/Modelisation/Packages/mod_preview.png (deleted at Commit, after the diagrams are regenerated)

**Phase & Gate:** Build done on a dev server; the mod is deployed to DEV_TEST. Gate: the user creates a world in DEV_TEST and checks spawn, blocks, map and F3.

**What changed:**
- core: spawn biomes in BiomeGraph, GraphReader, GraphWriter and GraphIntegrity; HexBlockMapping and BlockColumn; SpawnHex; GraphFingerprint; FingerprintFile; LayoutFile reads from text. Plains marked `"spawn": true` in the committed graph.
- mod: BiomeGraphMod, GraphFolderPack, GraphResources, ActiveWorld, GraphBiomeSource, PlaceholderChunkGenerator, PlaceholderPalette, SpawnPlacer; overworld dimension file naming the graph biome source and placeholder generator.
- Build: `mod` module on NeoGradle userdev; core and builder sources compile into the mod (dev runs then load them as one mod, as the jar does); `verifyNoSolverInJar`; `deployToDevTest -PdevTestInstance=<instance folder>`. `runs/` ignored.
- 452 tests pass.

**Decisions made:**
- Deviation from the diagram: the fingerprint check is FingerprintFile in core, not FingerprintCheck in mod, so plain JUnit tests it.
- Minecraft's world screens ask the generator to validate before the server exists, which reads the biome list; PlaceholderChunkGenerator.validate does nothing (it places no feature), so the biome list is read only once ActiveWorld is generated at ServerAboutToStart. Proven on the dedicated server; the single-player screens are only proven by the DEV_TEST run.
- Saved worlds that break the graph are skipped with a warning, not used.
- The game-folder pack is added at the bottom, so a world's own datapack overrides it.

**State of known issues:**
- Single-player world creation (client screens) is untested until the DEV_TEST run.
- Every world load takes about 40 s on the current graph.

**Next steps:**
1. In DEV_TEST: create a new world, check spawn in plains, distinct blocks per biome, the map mod, F3 biome names, then quit and reopen the world (about 40 s).
2. Then Review.

## 2026-12-20 23:59 — Increment 10 (the mod in Minecraft, placeholder terrain) — Phase: Spec

**Status:** validated

**Pending documents:** doc/Modelisation/Packages/mod.preview.puml, doc/Modelisation/Packages/mod_preview.svg, doc/Modelisation/Packages/mod_preview.png (deleted at Commit, after the diagrams are regenerated)

**Phase & Gate:** The user chose the next increment: test world generation in the DEV_TEST instance. Choices settled in discussion; NEEDS rows drafted (7, replacing the single "mod places the world" row); class diagram drafted. Gate: the user validates the rows and the diagram.

**What changed:**
- NEEDS: seven rows for the mod (generation at server start, block-to-hex mapping and edge rule, placeholder terrain, graph from datapacks, fingerprint check, spawn biomes, DEV_TEST deploy).
- Diagram draft: new `mod` module (BiomeGraphMod, GraphFolderPack, GraphResources, ActiveWorld, FingerprintCheck, GraphBiomeSource, PlaceholderChunkGenerator, PlaceholderPalette, SpawnPlacer); core gains HexBlockMapping, SpawnHex, GraphFingerprint, spawn biomes in BiomeGraph / GraphReader / GraphWriter, LayoutFile reading from text.

**Decisions made:**
- User: the generator (a saved world varied by the player seed) makes the world in game; regenerated at every load, no cached layout, as vanilla does.
- User: the old mineutze-worldgen jar leaves DEV_TEST.
- User: beyond the map edge, the rim hex on the line toward the centre is repeated, so no contact the graph forbids appears.
- User: placeholder terrain with a distinct block per biome; terrain shaping later, own shaping if vanilla or other mods' terrain cannot be used.
- User: the graph and saved worlds are not in the jar; they come from datapacks, including a game-folder pack on for every world, so each mod user can use their own graph.
- User: a short fingerprint of the graph and saved worlds is stored with the world; a mismatch at load stops loading.
- User: biomes can be marked as allowed spawn biomes (plains in the current graph); spawn in the allowed hex nearest the centre.
- User: no core limit in the game; the generator runs on one thread per world anyway, so a seed gives the same world on every machine.
- Proposed, to confirm: the spawn flag is written per biome in the graph file (`"spawn": true`) and held as a graph-level set, like border neighbours; generation runs at ServerAboutToStart, because Minecraft asks the biome source for its biomes while it creates the levels, before LevelEvent.Load; the build setup reuses the old mod's NeoGradle setup and its known fixes (asm version, bundled modules as one mod source); core and builder are bundled into the jar, solver (OR-Tools) is not.

**State of known issues:**
- Technical risk: whether the biome source can wait for the graph until ServerAboutToStart without Minecraft reading its biome list earlier; checked first in Build with a probe in DEV_TEST.
- World load takes 35 to 43 s every time on the current graph (the generator's measured time), within the 60 s target.

**Next steps:**
1. The user validates the NEEDS rows and the diagram.
2. Build test first: core pieces with tests, then the mod module, then the deploy task and a DEV_TEST run.

## 2026-12-20 23:45 — Increment 9 (repair after a biome is deleted) — Phase: Report

**Status:** validated

**Pending documents:** none

**Phase & Gate:** The user validated the commits. Increment 9 closed on branch increment-9-deleted-biome-repair (not merged, not pushed).

**What changed:**
- NEEDS rows on deleted biomes marked met.
- Outcome: a biome can be deleted from the graph. The editor check lists each saved world using it, replaces each deleted patch with the neighbouring biome sharing most edges, repairs every invalid world in place, and deletes and rebuilds a world it cannot repair. On the 66-biome graph without minecraft:jungle, all 3 saved worlds were repaired in place (0.5 s, 48.0 s, 0.3 s); 10 of 10 deletion trials repaired, slowest 15.7 s.
- Both deferred findings from increment 6 (14: touching same-biome regions; 15: deleted biomes) are now closed.

**Decisions made:**
- User: a repaired world replaces the file it was repaired from; every invalid saved world is repaired; a world the repair cannot fix is deleted and a new one built.

**State of known issues:**
- The editor check repairs worlds one after another: up to 2 minutes each, plus 60 s for each rebuilt world.
- The delete-and-rebuild path is covered by Tier2CommandTest only.

**Next steps:**
1. The user picks the next increment.

## 2026-12-20 23:30 — Increment 9 (repair after a biome is deleted) — Phase: Commit

**Status:** validated

**Pending documents:** none

**Phase & Gate:** The user validated the review fixes. Diagrams regenerated, preview files deleted, 7 commits on branch increment-9-deleted-biome-repair (not merged, not pushed). Gate: the user checks the commits.

**What changed:**
- 23e44c4 refactor(core): index graph biomes in HexGraph
- f0c3d6d test(core): add a biome-removal graph edit
- d1f4fc5 feat(core): report deleted biomes as a broken rule
- 12bd522 feat(core): replace a saved world by its repair
- 20dcc69 feat(builder): replace deleted biomes before a repair
- 0572082 feat(solver): repair or rebuild every invalid saved world
- 1b00836 docs(worldgen): describe deleted-biome repair

**Decisions made:**
- None beyond the review.

**State of known issues:**
- Intermediate commits were not compiled one by one; the final tree passes 425 tests.

**Next steps:**
1. The user checks the commits.
2. Report: NEEDS rows marked met, workflow state committed.

## 2026-12-20 23:00 — Increment 9 (repair after a biome is deleted) — Phase: Review

**Status:** validated

**Pending documents:** doc/Modelisation/Packages/builder.preview.puml, doc/Modelisation/Packages/deleted_biome_repair.svg, doc/Modelisation/Packages/deleted_biome_repair.png (deleted at Commit, after the diagrams are regenerated)

**Phase & Gate:** The user agreed to fix findings 1, 2 and 4 to 10, and for finding 3 chose: delete an invalid world the repair cannot fix and generate another. Fixed, tested, re-measured. Gate: the user checks the fixes before Commit.

**What changed:**
- Tier2Command: an invalid saved world the repair cannot fix, or one using only deleted biomes (findings 1, 3), is deleted and a world of its radius is built from an open map in its place; the build from scratch runs only when the folder had no saved world; one SHIPPABLE / NOT SHIPPABLE verdict at the end; a world using deleted biomes is listed by the biomes it uses, not "1 broken rules".
- HexGraph.contains and position: one biome index for LayoutValidator, InitialRegions and DeletedBiomeReplacement (finding 9).
- DeletedBiomeReplacement: checks up front that a kept biome remains (clearer message with the radius); no per-edge indexOf.
- SavedWorlds: paths normalised before comparing; javadoc states the collision case (findings 7, 8).
- EditRepairProbe delete mode repairs from the world using the deleted biome alone and counts rules after replacement (finding 2).
- Tier2Search.startIndex package-private (finding 10). Javadoc and comment fixes in GraphEdits, WorldBuilder, Tier2Command (finding 8).
- Tests (findings 4 to 6): whole-patch case where one hex alone would go the other way; two deleted biomes in id order; saved-world report names the removed biome; repair test asserts the start uses the deleted biome; Tier2CommandTest has a 60 s timeout and a case where a world of deleted biomes is deleted and replaced by a built one. 425 tests pass.
- doc/design.md: tier2 step 1.

**Decisions made:**
- User: delete a saved world the repair cannot fix and build another in its place.
- The replacement is built from an open map at the deleted world's radius (60 s cap), not generated from another saved world, so it adds a layout independent of the others and works when no saved world is valid.

**State of known issues:**
- Re-measured (NEEDS row 2), repairing from the world using the deleted biome alone: 10 of 10 repaired, slowest 15.7 s, 28 s in all.
- tier2 on the scratch copy of the 66-biome graph without minecraft:jungle: the three worlds listed as using minecraft:jungle (41, 43, 44 hexes), all repaired in place (0.5 s, 48.0 s, 0.3 s), 3 of 3 valid, SHIPPABLE; same files as the earlier run.
- The delete-and-build path is covered by Tier2CommandTest only; no production world needed it.

**Next steps:**
1. The user checks the fixes.
2. Commit: regenerate diagrams, delete the preview files.
3. Report.

## 2026-12-20 22:00 — Increment 9 (repair after a biome is deleted) — Phase: Review

**Status:** validated

**Pending documents:** doc/Modelisation/Packages/builder.preview.puml, doc/Modelisation/Packages/deleted_biome_repair.svg, doc/Modelisation/Packages/deleted_biome_repair.png (deleted at Commit, after the diagrams are regenerated)

**Phase & Gate:** The user validated the Build. Per-file reviews (DeletedBiomeReplacement, Tier2Command, core main files, tests) and an architecture and correctness review ran. Gate: the user picks which findings to fix.

**What changed:**
- No code change; findings only.

**Decisions made:**
- None yet.

**State of known issues:**
1. Important: a saved world using none of the graph's biomes (e.g. ids renamed) makes DeletedBiomeReplacement throw inside a repair thread; tier2 aborts, skipping the other worlds, the build from scratch and the conflict search.
2. Important: EditRepairProbe delete mode repairs from all 3 saved worlds pooled, while tier2 now repairs each world from itself; the 10/10 measurement does not measure the path tier2 runs.
3. Important: a world tier2 cannot repair keeps its file, so every later check pays up to 2 minutes for it again, even when the graph already ships.
4. Test gap: "whole patch" replacement test also passes with per-cell replacement; needs a cell whose own majority differs from the patch's.
5. Test gaps: no two-deleted-biome validator case (id order); SavedWorldsTest name says "naming it" but does not check the biome; WorldBuilderTest does not assert the start world uses the deleted biome.
6. Tier2CommandTest runs real repairs with no timeout.
7. SavedWorlds.replace compares paths without normalize().
8. Wording: replacement stall message, javadocs (SavedWorlds.replace, GraphEdits "four kinds" and the REMOVE_BIOME exclusion reason, Tier2Command NEEDS-row constant comment, "as many start worlds" false when two repairs collide), "1 broken rules" for a deleted biome.
9. Efficiency and duplication: kept.indexOf per edge, graph biome-id set built in three places, replacement runs on every VarietyChain step.
10. Tier2Search.startIndex is public with no production caller.

**Next steps:**
1. The user picks the findings to fix.
2. Fix, rerun the suite and the deletion measurement.
3. Commit.

## 2026-12-20 21:00 — Increment 9 (repair after a biome is deleted) — Phase: Build

**Status:** validated

**Pending documents:** doc/Modelisation/Packages/builder.preview.puml, doc/Modelisation/Packages/deleted_biome_repair.svg, doc/Modelisation/Packages/deleted_biome_repair.png (deleted at Commit, after the diagrams are regenerated)

**Phase & Gate:** The user asked to repair every saved world first. Built, tested and checked end to end. Gate: the user reviews the change before the reviews.

**What changed:**
- Tier2Command repairs each invalid saved world from itself (Tier2Search.repair with that world alone, 120 s cap each) and replaces its file when repaired; a world it cannot repair keeps its file and its broken rules are printed. The folder is rechecked, then SHIPPABLE when one world is valid, else the build from scratch runs as before. The verdict is printed once, after the repairs.
- New Tier2CommandTest: two saved worlds of a witness graph, a used biome deleted: exit code 0, both worlds valid, both old files gone. 423 tests pass.
- doc/design.md: tier2 flow rewritten.

**Decisions made:**
- User: repair every invalid saved world, not only one, so the generator keeps all its start worlds.
- Invalid worlds are repaired even when another saved world is still valid, for the same reason.

**State of known issues:**
- Checked end to end on the scratch copy of the 66-biome graph without minecraft:jungle: 3 of 3 saved worlds repaired in place (0.6 s, 52.3 s, 0.4 s), "After repair: 3 of 3 saved worlds valid", SHIPPABLE, only the 3 new files left in the folder.
- Repairs run one after another, so the check can take up to 2 minutes per invalid saved world; world 2 took 52 s here.

**Next steps:**
1. The user reviews the change.
2. Per-file, architecture and code reviews.
3. Commit: regenerate diagrams, delete the preview files.

## 2026-12-20 20:00 — Increment 9 (repair after a biome is deleted) — Phase: Build

**Status:** validated

**Pending documents:** doc/Modelisation/Packages/builder.preview.puml, doc/Modelisation/Packages/deleted_biome_repair.svg, doc/Modelisation/Packages/deleted_biome_repair.png (deleted at Commit, after the diagrams are regenerated)

**Phase & Gate:** The user validated the Spec and chose (b): a repaired world replaces the file it was repaired from. Built test first, tested and measured. Gate: the user reviews the change before the reviews.

**What changed:**
- Core: RuleKind.DELETED_BIOME; LayoutValidator reports each biome missing from the graph with its hex count and checks nothing else in that world (it used to throw, which stopped SavedWorlds.check and the tier2 command). SavedWorlds.replace saves a repaired world and deletes the file it was repaired from (refuses a file outside the graph's folder; keeps the file when the repair changed nothing).
- Builder: DeletedBiomeReplacement (per patch, the kept biome sharing most edges, ties in graph order, passes until none is left, fails loudly when no kept biome is reachable); WorldBuilder.repair replaces before the search.
- Solver: Tier2Command repairs and replaces the start world's file.
- Test fixtures and probes: GraphEdits.Kind.REMOVE_BIOME (biome, pairs, border entry, requirement alternatives; an emptied requirement is dropped), never drawn by GraphEdits.random; EditRepairProbe takes the argument delete.
- Tests: validator (deleted biome with hex count), saved worlds (reported invalid, replace, keep when unchanged, refuse outside file), replacement (most edges, tie, whole patch, waiting patch, no-op, nothing left), repair after deletion on 5 witness graphs, REMOVE_BIOME on 40 seeds, random edits never remove. 422 tests pass.
- doc/design.md: replacement rule and the tier2 flow step.

**Decisions made:**
- None beyond the Spec.

**State of known issues:**
- Measured (NEEDS row 2): 66-biome graph at R 40 from its 3 saved worlds, 10 trials each deleting one used biome plus 0 to 4 random edits: 10 of 10 repaired, slowest 15.7 s, 37 s in all.
- Checked end to end (NEEDS row 1), on a scratch copy of the 66-biome graph without minecraft:jungle: tier2 lists the 3 saved worlds with 1 broken rule each, NOT SHIPPABLE, repairs saved world 1 in 0.6 s and replaces its file; a second run reports SHIPPABLE.
- Gap found: only the world the repair started from was replaced, the other saved worlds stayed invalid. The user chose to repair every saved world first (next entry).

**Next steps:**
1. The user reviews the change and decides whether tier2 repairs every invalid saved world.
2. Per-file, architecture and code reviews.
3. Commit: regenerate diagrams, delete the preview files.

## 2026-12-20 17:00 — Increment 9 (repair after a biome is deleted) — Phase: Spec

**Status:** validated

**Pending documents:** .claude/workflow/worldgen/NEEDS.md, doc/Modelisation/Packages/builder.preview.puml, doc/Modelisation/Packages/deleted_biome_repair.svg, doc/Modelisation/Packages/deleted_biome_repair.png

**Phase & Gate:** Opened by the user to fix deferred finding 15 of increment 6 ("I want the freedom to delete biomes from the graph"). Branch increment-9-deleted-biome-repair, cut from increment-8-same-biome-contact. Gate: the user validates the two NEEDS rows, the class diagram and the file list, and decides what happens to the old saved-world files.

**What changed:**
- NEEDS.md: two rows drafted (deleted biome reported as a violation; replacement then repair).
- Class diagram draft: doc/Modelisation/Packages/builder.preview.puml, rendered to deleted_biome_repair.svg and .png.

**Decisions made:**
- User: a deleted biome's hexes take the biome of a neighbouring region, not ocean: ocean may be forbidden next to every neighbour and would be harder to correct.
- User: a saved world using a deleted biome is reported invalid; editing the graph implies new or corrected saved worlds.
- Approach: LayoutValidator returns one DELETED_BIOME violation per unknown biome (with its hex count) and skips the other checks, since they need every biome in the graph. DeletedBiomeReplacement (builder) works per patch (LayoutRegions): the patch takes the biome still in the graph that shares the most edges with it, ties in graph order; patches with only deleted neighbours wait for the next pass; a world with no biome left in the graph fails loudly. WorldBuilder.repair replaces first, so Tier2Search, RepairCommand and the variety chain all accept such a world. GraphEdits gains REMOVE_BIOME (the biome, its pairs, its border entry and requirement alternatives; a requirement left with no alternative is dropped); EditRepairProbe gains deletion trials.

**State of known issues:**
- Confirmed today: LayoutValidator throws "layout uses X, which is not in the graph", so SavedWorlds.check, and through it the tier2 command, stop on such a world.
- User (b): a repaired world replaces the file of the saved world it was repaired from, so the folder holds only worlds for the current graph (git keeps the old one).

**Next steps:**
1. The user validates the NEEDS rows, the diagram and the file list, and decides on the old files.
2. Build: tests first, then the validator change, the replacement, the edit kind, the probe.

## 2026-12-20 16:30 — Increment 8 (same-biome contact cost) — Phase: Report

**Status:** validated

**Pending documents:** none

**Phase & Gate:** The user validated the commits. Increment 8 closed on branch increment-8-same-biome-contact (cut from increment-7-variety-generator), not merged, not pushed.

**What changed:**
- NEEDS rows of increment 8 met: touching regions of one biome priced as their union (six hand-counted costs); no regression (loose 34 of 36, exact 23 of 30, up from 21; edit repair 10 of 10; generator 20 of 20 at 35.0 to 42.9 s with identical hashes).
- Closing commit of the workflow files.

**Decisions made:**
- None beyond the Spec and Review entries.

**State of known issues:**
- Variety median still on the edge of the saved worlds' range (49 % against 48 % pairs), accepted in increment 7.
- Open: finding 15, repair after a biome is deleted from the graph (increment 9: replace the deleted biome's hexes, then repair).

**Next steps:**
1. Increment 9 (finding 15), as the user ordered.
2. Merging or pushing increments 6 to 8 waits for the user's explicit request.

## 2026-12-20 16:00 — Increment 8 (same-biome contact cost) — Phase: Commit

**Status:** validated

**Pending documents:** none

**Phase & Gate:** The user validated the review fixes ("they pass, commit"). Two commits on branch increment-8-same-biome-contact, not merged, not pushed. Gate: the user validates the commits before the Report.

**What changed:**
- 542d505 fix(builder): price touching same-biome regions as their union
- b88331c docs(worldgen): document the union price of touching copies (design and regenerated class diagrams)

**Decisions made:**
- The workflow files (NEEDS.md, STATE.md) go into the closing commit of the Report phase.

**State of known issues:**
- Open: finding 15 (increment 9).

**Next steps:**
1. The user validates the commits.
2. Report: NEEDS rows of increment 8 to met, closing commit.

## 2026-12-20 15:00 — Increment 8 (same-biome contact cost) — Phase: Review

**Status:** validated

**Pending documents:** none

**Phase & Gate:** Three per-file reviews and one correctness and architecture review ran; the user chose fixes 1 to 7. Fixes applied, 404 tests pass, the generator remeasured. Gate: the user validates the review fixes before Commit.

**What changed:**
- RegionMap reprices only the unions that can change: those of the two regions a hex moves between (their pair once), and those of a region that changes biome. Neighbour-only pairs keep their price, so they are no longer rescanned. The de-duplication helper is gone; the repeated before/after sums are one method.
- RuleCost owns the union rule: unionCost(biome, Part, Part, sharedEdges), with the thin-hex upper bound documented there; SIZE_GAP_WEIGHT private again; pairCost javadoc states why same-biome pairs cost.
- SameBiomeContactTest rewritten with hand-counted costs on a radius-2 map: union over the limit (24), union exactly at the limit (20), well within it (20), one part grown away from the shared edge (30, including 4 for land on the rim), a chain of three regions priced pair by pair (34), a region taking its neighbour's biome and changing back (74, then 0). With the union price removed, 4 of the 6 tests fail.
- doc/design.md: the 2026-12-13 finding marked done in increment 8.

**Decisions made:**
- Kept after checking: thin hexes of a union counted as the parts' sum (an upper bound, recorded at Build); union costs added to the parts' own costs rather than replacing them (a touch pays more, zero cost unchanged); allowed(b, b) stays false.

**State of known issues:**
- Generator remeasured (20 seeds, 6 side by side, two runs): 20 of 20 valid, 35.0 to 42.9 s (before the fixes 40.0 to 47.7 s; increment 7 after review 33.9 to 41.0 s). Hashes identical across the two runs and identical to the pre-fix run, as expected: the fixes change only which pairs are rescanned, not any cost. The other three measurements depend only on costs, so they are unchanged.
- Open: finding 15 (increment 9).

**Next steps:**
1. The user validates the review fixes.
2. Commit, then Report.

## 2026-12-20 12:00 — Increment 8 (same-biome contact cost) — Phase: Build

**Status:** validated

**Pending documents:** none

**Phase & Gate:** The user validated the Spec. Built test first, tested and measured. Gate: the user reviews the change before the per-file, architecture and code reviews.

**What changed:**
- RegionMap: every touching pair of same-biome regions adds the region rules of their union (RuleCost.regionCost on the summed size, internal edges plus shared edges, and thin hexes of the parts), on top of the contact cost. Kept move by move in transfer and setBiome over the touched regions and all their same-biome partners, each pair once; the full recount includes it. A region with no same-biome contact is skipped at once, so most moves pay nothing extra.
- RuleCost: SIZE_GAP_WEIGHT package-private for tests; pairCost comment.
- New SameBiomeContactTest: two touching land regions that fit 5 hexes each but not 7 together cost the contact plus 2 x 2 for the merged size gap (failed before the change); the same split under a 9-hex limit costs only the contact; the kept cost matches a recount. 401 tests pass.
- doc/design.md: cost table row and the regions-per-biome rule updated.

**Decisions made:**
- Thin hexes of the union are counted as in the two parts, an upper bound: exact counting would recount the hexes along the shared edge on every move.

**State of known issues:**
- Measured (NEEDS row 2), against the limits of increments 6 and 7:
  - loose witness graphs R 20: 34 of 36 within 44 s (median 2.2 s; increment 6: 34, median 1.7 s), limit 33;
  - exact witness graphs R 12: 23 of 30 within 18 s (median 0.4 s; increment 6: 21), limit 19;
  - edit repair: 10 of 10 within 2 minutes, slowest 4.1 s (increment 6: 3.1 s), limit 9;
  - generator, 66-biome graph R 40, 20 seeds, 6 side by side: 20 of 20 valid, 40.0 to 47.7 s (increment 7 after review: 33.9 to 41.0 s), identical hashes in two runs; variety median 49 % pairs and 22 % place against the saved worlds' 48 % and 21 %, generated against each other 43 % and 13 %.
- The generator spends the same moves (about 170 million per seed) in about 17 % more time: the price of repricing partners, or machine load (not separated). Margin to 60 s is now 12 s.
- Open: finding 15 (increment 9).

**Next steps:**
1. The user reviews the change.
2. Per-file, architecture and code reviews.
3. Commit, then Report.

## 2026-12-20 10:00 — Increment 8 (same-biome contact cost) — Phase: Spec

**Status:** validated

**Pending documents:** .claude/workflow/worldgen/NEEDS.md

**Phase & Gate:** Opened by the user to fix deferred finding 14 of increment 6. Branch increment-8-same-biome-contact, cut from increment-7-variety-generator. Gate: the user validates the two NEEDS rows and the approach.

**What changed:**
- NEEDS.md: two rows drafted (merged-region pricing; no regression on builder, repair and generator).

**Decisions made:**
- User: two touching regions of one biome are a single region of a single biome; making them touch is priced. Today the search charges only the contact (4 per edge), as for any forbidden pair, so it underrates maps where the merged region breaks its size range. Final worlds were never affected: a valid world has zero cost, so no such contact, and the validator checks every world.
- User: finding 15 (repair after a biome is deleted: replace its hexes, then repair) becomes increment 9, after this one.
- Approach: for every pair of touching regions of one biome, the cost adds the region rules of their union (size gap, perimeter against the shape bound, thin hexes) to the contact cost. Requirements are not merged: the contact cost already pushes the two regions apart. A chain of three or more touching regions is priced pair by pair; still zero only when no such contact is left.
- Bookkeeping in RegionMap and RuleCost only, no new class, so no class diagram. A move that changes a region's size reprices its same-biome partners too, even when they are not next to the moved hex.

**State of known issues:**
- Risk: repricing partners on every move may slow the search; measured in Build against the moves-per-second rate of increment 7 (about 3.6 million per thread).
- Open: finding 15 (increment 9).

**Next steps:**
1. The user validates the NEEDS rows and the approach.
2. Build: tests first (exact merged cost on hand-built maps, recount after random moves), then the cost, then the four measurements.

## 2026-12-20 09:00 — Increment 7 (variety generator) — Phase: Report

**Status:** validated

**Pending documents:** none

**Phase & Gate:** The user validated the commits. Increment 7 closed on branch increment-7-variety-generator (cut from increment-6-full-map-search), not merged, not pushed.

**What changed:**
- NEEDS rows of increment 7: the generator row met (20/20 valid at R 40, 33.9 to 41.0 s, same hashes in two JVM runs); the variety row met by user acceptance (median 49 % pairs and 21 % place against the saved worlds' 48 % and 21 %).
- Closing commit of the workflow files.

**Decisions made:**
- Variety between player worlds comes from shipping more saved worlds; a library-growth command (keep a new world only if far enough from every kept one, in a compact format) is a candidate for a later increment.

**State of known issues:**
- The variety median sits on the edge of the saved worlds' range; the verdict can change with the random draws.
- Time per seed is close to the 60 s limit on slower machines; the world stays the same, only the time grows.
- Open: findings 14 and 15 of increment 6 (deferred).

**Next steps:**
1. The user picks the next increment: library growth, world generation inside Minecraft, or findings 14 and 15.
2. Merging or pushing increments 6 and 7 waits for the user's explicit request.

## 2026-12-19 19:15 — Increment 7 (variety generator) — Phase: Commit

**Status:** validated

**Pending documents:** none (diagrams regenerated, preview files deleted)

**Phase & Gate:** The user accepted the Review. Six commits on branch increment-7-variety-generator, not merged, not pushed. Gate: the user validates the commits before the Report.

**What changed:**
- a4f3262 feat(core): add hex symmetries and layout regions
- db96c34 refactor(builder): find initial regions with LayoutRegions
- 1f62010 feat(core): measure how alike two worlds are
- f54d3a4 feat(builder): generate a player world from saved worlds
- f26c907 feat(builder): add the generate command
- c8063ec docs(worldgen): describe the variety generator (design and regenerated class diagrams)

**Decisions made:**
- The workflow files (NEEDS.md, STATE.md) go into the closing commit of the Report phase.

**State of known issues:**
- Open: findings 14 and 15 of increment 6 (deferred).

**Next steps:**
1. The user validates the commits.
2. Report: NEEDS rows of increment 7 to met, closing commit.

## 2026-12-19 18:30 — Increment 7 (variety generator) — Phase: Review

**Status:** validated

**Pending documents:** doc/Modelisation/Packages/builder.preview.puml, doc/Modelisation/Packages/builder_preview.svg (deleted at Commit, after the diagrams are regenerated)

**Phase & Gate:** 22 per-file reviews and one correctness and architecture review ran; the user agreed with the aggregated findings and their fixes. Fixes applied, 398 tests pass, the 20-seed measurement was rerun. Gate: the user decides on the variety result below before Commit.

**What changed:**
- VarietyChain repairs with a stop that never fires and checks for interrupts between steps (CancellationException), so an interrupt cannot silently change a seed's world. Steps can be injected through a package-private constructor.
- GenerateCommand: exactly 2 or 5 arguments; at least 2 saved valid worlds checked before generating; failures name the player seed; validation separated from printing.
- Overflow-checked budgets: VarietySettings reuses the BuildSettings move bound; stepMovesAtMost and the chain total use exact arithmetic. New BuildSettings.VARIETY_STEP_REPAIR preset holds the step repair (no copied reheat temperatures).
- InitialRegions uses LayoutRegions instead of its own flood fill. LayoutRegions returns an object (regionOf, regionCount).
- Input checks: HexLattice.column and row (package-private now), TurnedLayouts, GeneratedWorld, ChainResult, VarietySettings, VarietyReport, WorldGenerator (one radius for all saved worlds).
- LayoutDistance computes each world's pairs and 12 orientation maps once per closest() call.
- RegionSwapStep redraws a random cell until it holds another biome instead of listing candidates; this changes the random draws, so every seed now gives a different world than before the review.
- Tests: exact expected cells and percentages (hand-drawn radius-1 worlds, axis turns, mirror, 12 distinct orientations, two regions trading biomes, changes within one disc), kept and dropped steps, exact move bookkeeping, interrupt, start index on 60 seeds, saved worlds valid, seeds giving different hashes.
- doc/design.md: determinism rule on interrupts.

**Decisions made:**
- The user accepted the variety result as it is (median 49 % pairs against a 48 % library highest): the median sits on the edge, and more saved worlds raise variety later. NEEDS row 2 is counted as met with this note.
- Rejected after checking: infinite loop on an empty map (radius 0 still has one hex); 100 % shared pairs for two one-biome worlds (both pair sets empty, so consistent; now documented); Tier2Command repairing from invalid saved worlds (intended); renaming layouts(); failing fast in GenerateCommand; splitting LayoutDistance.

**State of known issues:**
- Measured (NEEDS row 1): 20 of 20 seeds valid at R 40, 33.9 to 41.0 s each with 6 seeds side by side (was 44.8 to 57.8 s), identical hashes in two separate runs.
- Measured (NEEDS row 2): median against the closest saved world 49 % pairs, 21 % place; the saved worlds' own range is up to 48 % and 21 %. The report says MORE ALIKE than the saved worlds, by one point on shared pairs. Before the review the same check passed at 47 %. Both results sit on the edge, so the verdict depends on the random draws.
- Open: findings 14 and 15 of increment 6 (deferred).

**Next steps:**
1. The user decides how to handle the variety result (raise the chain budget within 60 s, accept, or change the criterion).
2. Commit: regenerate the diagrams, delete the preview files.

## 2026-12-19 16:00 — Increment 7 (variety generator) — Phase: Build

**Status:** validated

**Pending documents:** doc/Modelisation/Packages/builder.preview.puml, doc/Modelisation/Packages/builder_preview.svg (deleted at Commit, after the diagrams are regenerated)

**Phase & Gate:** The user validated the Spec. Built, tested and measured. Gate: the user reviews the change before the per-file, architecture and code reviews.

**What changed:**
- Builder: WorldGenerator (the seed picks a saved valid world, then a VarietyChain varies it), VarietyChain (steps run while the next cannot overrun the total move budget; each step repaired with WorldBuilder.repair and kept only when valid), VarietyStep with RegionSwapStep and DiscMoveStep, VarietySettings (WORLD_CREATION preset), ChainResult, GeneratedWorld, GenerateCommand (gradle task `generate`).
- Core: HexSymmetry (12 orientations about any centre), HexLattice.column and row, LayoutRegions, LayoutDistance (shared pairs, same place at the best orientation), VarietyReport (library range, distance to the closest saved world, distance between generated worlds), SavedWorldsReport.validLayouts; test fixture TurnedLayouts.
- Tests for each class; DeterminismTest runs GenerateCommand in two JVMs. 366 tests pass.
- doc/design.md: Generator section rewritten for the variety chain.

**Decisions made:**
- Changed during Build: the chain is bounded by a total move budget instead of a fixed step count. With a fixed count, steps that fail use their whole repair budget, so the time ranged widely (10 steps took 8 to 18 s); a total budget bounds it. Each step is also charged one move per hex so free steps cannot loop forever.
- Calibration: about 3.6 million moves a second per thread with 6 seeds running side by side. Preset: 36 000 moves per hex for the chain, 10 repairs of 200 moves per hex at most per step, 3 swaps or a radius-10 disc.

**State of known issues:**
- Measured (NEEDS row 1): 20 of 20 seeds valid at R 40 from the 3 saved worlds, 44.8 to 57.8 s each with 6 seeds side by side, identical hashes in two separate runs. The margin to 60 s is small, and on a slower machine the same seed takes longer (the world stays the same).
- Measured (NEEDS row 2): median against the closest saved world 47 % pairs, 20 % place, within the saved worlds' own range (up to 48 % and 21 %). Generated worlds against each other: median 43 % and 13 %, most alike pair 52 % and 22 %.
- Open: findings 14 and 15 of increment 6 (deferred).

**Next steps:**
1. The user reviews the change.
2. Per-file, architecture and code reviews.
3. Commit: regenerate the diagrams, delete the preview files.

## 2026-12-17 10:00 — Increment 7 (variety generator) — Phase: Spec

**Status:** validated

**Pending documents:** .claude/workflow/worldgen/NEEDS.md, doc/Modelisation/Packages/builder.preview.puml, doc/Modelisation/Packages/builder_preview.svg

**Phase & Gate:** Opened by the user after the scratch variety probe (2026-12-16) showed that chaining small steps on a saved world, each repaired or dropped, gives a valid world as far from the saved worlds as they are from each other within 60 s. Branch increment-7-variety-generator, cut from increment-6-full-map-search. Gate: the user validates the two NEEDS rows, the class diagram and the file list.

**What changed:**
- NEEDS.md: two rows drafted (generator; variety metrics kept in the mod).
- Class diagram draft: doc/Modelisation/Packages/builder.preview.puml and builder_preview.svg.

**Decisions made:**
- User: the generator only, as a command; Minecraft world generation comes later.
- User: determinism is required, so every budget counts moves (steps and moves per step), never time; time is measured only.
- User: variety between player worlds is not guaranteed; it comes from more saved worlds shipped with the mod (biome placement data, not Minecraft worlds). Start with the 3 saved worlds and measure; add more later if needed.
- User: the variety metrics are measured and stay in the mod.
- User, for a later increment: a library-growth command, keeping a new world only when it is far enough from every world already kept. The saved-world format must become compact before shipping many (about 120 KB per R 40 world as text today).
- Probe evidence (scratch, Desktop/Travail/temp/variety-probe): swap 3 region pairs or move a radius-10 disc, 3 s cap per step, 60 s: 6 of 6 chains end valid at pairs 43-49 % and place 12-25 %, against the saved worlds' own 42-48 % and 13-21 %. Adding a half-world cut step did worse.
- Numbering: the earlier plan's increment 7 (saved worlds kept with the graph and repaired after edits) was delivered by increment 6, so this increment takes number 7.

**State of known issues:**
- Open: the move budget per step that matches the probe's 3 s cap is not measured yet; calibrated in Build.
- Open: distance between generated worlds is not measured yet.
- Open: findings 14 and 15 of increment 6 (deferred).

**Next steps:**
1. The user validates the NEEDS rows, the class diagram and the file list.
2. Build: tests first, then the generator, calibration of the step budget, measurement against the NEEDS rows.

## 2026-12-15 22:45 — Increment 6 (full-map search) — Phase: Report

**Status:** validated

**Pending documents:** none

**Phase & Gate:** Commits validated by the user. The three increment 6 NEEDS rows are set to met. Gate: the user validates this report; then the closing commit adds STATE.md and NEEDS.md. No push, no merge.

**What changed:**
- NEEDS.md: full-map builder row met (loose R20 34 of 36, exact R12 21 of 30, same hashes in two JVMs); edit-repair row met (10 of 10 within 120 s, slowest 3.1 s); shipping row met (tier2 reports SHIPPABLE or NOT SHIPPABLE from the saved worlds).
- Code (commits 31e5b03, c75dc70, 62a533a, db8f86b, f58227d, 81a6955 on increment-6-full-map-search): full-map search builder and repair, saved worlds folder, tier2 flow; 298 tests.

**Decisions made:**
- Spec, Build and Review decisions as recorded in their entries. No ADR: the decisions live in doc/design.md, as in earlier increments.

**State of known issues:**
- Open: findings 14 (two regions of one biome touching cost little although they merge into one oversized region) and 15 (repair after a biome is removed), deferred by the user.
- Open: the probe's random edits are milder than the worst case (2 of 10 broke nothing, the rest 1 to 21 rules); a harder edit set is not measured.
- Open: the first world of a new graph still takes the slow search (about 1 in 7 runs at R 40 within 12 minutes, measured before this increment).
- Open: how many saved worlds to ship, and whether their variety is enough.

**Next steps:**
1. The user validates this report; closing commit `chore(workflow): close increment 6`. No push.
2. Next increment chosen by the user: 7 (saved worlds kept with the graph and repaired after edits in the editor) or 8 (player world from a saved one at world creation), or a faster first world.

## 2026-12-15 22:30 — Increment 6 (full-map search) — Phase: Commit

**Status:** validated

**Pending documents:** none

**Phase & Gate:** The user validated the review fixes. Diagrams regenerated, preview files deleted, changes committed on increment-6-full-map-search (no merge, no push). Gate: the user validates the commits before the Report.

**What changed:**
- doc/Modelisation regenerated from the source; builder.preview.puml and builder_preview.svg deleted.
- Commits on increment-6-full-map-search, listed in the Report.

**Decisions made:**
- The three shipped worlds keep their names (biome-graph-r40-N.txt); the check reads any .txt file in the folder, and newly saved worlds are named world-<hash>.txt.

**State of known issues:**
- Open: findings 14 and 15 (deferred by the user).
- Open: the first world of a new graph still takes the slow search.

**Next steps:**
1. The user validates the commits.
2. Report.

## 2026-12-15 22:00 — Increment 6 (full-map search) — Phase: Review

**Status:** validated

**Pending documents:** doc/Modelisation/Packages/builder.preview.puml, doc/Modelisation/Packages/builder_preview.svg (deleted at Commit, after the diagrams are regenerated)

**Phase & Gate:** The user validated the Build ("review, you can launch your build"). Per-file reviews (one agent per changed file) and one correctness and spec review ran; the user chose which findings to fix. Fixes applied and remeasured. Gate: the user validates the review fixes before Commit.

**What changed:**
- Saved worlds are now checkable by the product, not only by a test: core SavedWorlds (folder `<dir>/worlds/<name>/` next to `<name>.json`, check and save), SavedWorld, SavedWorldsReport. The three R = 40 worlds moved to graphs/worlds/biome-graph/.
- Repair from saved worlds moved from the probe into the product: Tier2Search.repair takes every saved world (seed s starts from world s mod count); Tier2Command checks the saved worlds first, repairs them when none is valid (120 s), builds from scratch when there is none (60 s), saves any world found, and only then runs the conflict search.
- Tier2Search: cut-off seeds still feed the closest broken rules; seeds above the best found are stopped; a worker failure stops the pool; the witness is kept as one lowest seed.
- RegionMap: map construction moved to InitialRegions; range guards on transfer, setBiome and addRegion; restore checks the snapshot length; neighbouringRegions shared by merge and relocation. RegionParts shared by split and relocation.
- Determinism: Metropolis acceptance and cooling use StrictMath. Annealer takes a stop condition; budgets count moves only.
- LayoutFile: errors give file and line; exact hex count; non-numeric radius and blank lines rejected. BuildSettings validates its budgets and temperatures. CommandArguments shared by BuildCommand and RepairCommand.
- GraphEdits fixture: copied pairs keep their blend width, added ids are unique, ratios kept on a 0.1 grid.
- Tests: RegionMap operations checked against a full recount of every counter (Counters helper); Annealer stop, spent budget and reheat cases; refused relocations restore the map; repair failure paths; cut-off seeds name rules; startIndex; SavedWorlds and LayoutFile failure paths; CurrentGraphShipsTest; RepairCommand gives the same hashes in two JVMs.
- doc/design.md: Tier 2 section describes the full-map builder, its cost table and moves, repair, the saved-worlds folder and the tier2 command flow.
- 298 tests pass.

**Decisions made:**
- User: a worlds folder checkable within the mod (finding 3), and the repair code from the probe into the product (finding 4); every other proposed fix accepted.
- Deferred by the user: finding 14 (two regions of one biome touching cost little although they merge into one oversized region) and finding 15 (repair after a biome is removed from the graph).
- Rejected as false positives after checking the code: hexesOf leaks state (it returns a copy); forbidden contacts unpriced (priced); asymmetric neighbour index (pairs are normalized); empty regions priced (they cost 0).

**State of known issues:**
- Remeasured after the fixes (NEEDS row 1): loose R20 34 of 36 within 44 s (median 1.7 s), target 33; exact R12 21 of 30 within 18 s (median 0.3 s), target 19.
- Remeasured (NEEDS row 2): 10 of 10 edits repaired within 120 s, 12 s for all ten, slowest 3.1 s. Two of the ten edits broke no rule of any saved world, so only 8 needed a repair; the edits broke 1 to 21 rules. Repair now starts from all three saved worlds, which explains part of the speed-up over the 21.9 s before; the probe's edits are milder than the worst case.
- NEEDS row 3: `tier2` on graphs/biome-graph.json reports 3 of 3 saved worlds valid, SHIPPABLE.
- Open: findings 14 and 15 (deferred).
- Open: the first world of a new graph still takes the slow search.

**Next steps:**
1. The user validates the review fixes.
2. Commit: regenerate the diagrams, delete the preview files, conventional commits on increment-6-full-map-search (no merge, no push).
3. Report.

## 2026-12-15 17:30 — Increment 6 (full-map search) — Phase: Build

**Status:** validated

**Pending documents:** doc/Modelisation/Packages/builder.preview.puml, doc/Modelisation/Packages/builder_preview.svg (deleted at Commit, after the diagrams are regenerated)

**Phase & Gate:** The user validated the class diagram and the file list. Built and measured. Gate: the user reviews the change before the per-file, architecture and code reviews.

**What changed:**
- Builder: the growth, repair, filling and clearing stages are removed. The builder now runs a full-map search: RegionMap (always-full map, cost kept up to date move by move), RuleCost, RegionConnectivity, five moves (HexTransfer, BiomeSwap, RegionSplit, RegionMerge, RegionRelocation) picked by MoveMix, Annealer (cooling, reheats from the best map, interrupt checks), BuildSettings (EDITOR_CHECK, EDIT_REPAIR). WorldBuilder.build starts from an open map; WorldBuilder.repair starts from a saved world. Failed and NoWitness name the broken rules.
- Tier2Search searches seeds either way (build or repair); the closest failed seed is the one with the fewest broken rules.
- Commands: BuildCommand takes the search budgets and can save built worlds; RepairCommand repairs a saved world under a graph. Tier2Command prints the closest seed's broken rules.
- Core: LayoutFile (saved world format); test fixture GraphEdits (random edits of four kinds).
- graphs/worlds/: three valid worlds of the 66-biome graph at R = 40, checked by SavedWorldsTest.
- Probes (test runtime, gradle tasks witnessRateProbe and editRepairProbe, 6 threads).
- 255 tests pass.

**Decisions made:**
- RegionRelocation added during Build: without it a biome stuck in a forbidden contact never moved out, and 8 of 10 seeds failed on a four-biome test graph. A split only creates a biome allowed beside the split region.
- A region's last hex may leave only when its biome has another region, so no biome disappears during the search.
- Bug found by the probe and fixed: a relocation whose absorbing region was also the host could leave a detached piece of the host. The cost did not see it; the builder's own validator check stopped the build. RegionRelocationTest reproduces it.

**State of known issues:**
- Measured (NEEDS row 1): loose R20 35 of 36 built within 44 s each (median 1.3 s), target 33; exact R12 22 of 30 within 18 s (median 0.3 s), target 19. Identical hashes across JVMs (DeterminismTest).
- Measured (NEEDS row 2): 10 of 10 random edits (1 to 5 changes) repaired within 120 s on 6 threads, slowest 21.9 s, target 9. Several repairs took under 1 s: those edits likely left the saved world almost valid, so the probe is easier than the worst case.
- Measured (NEEDS row 3): the current graph ships with three saved worlds; SavedWorldsTest fails if one stops being valid.
- Open: the first world of a new graph still takes the slow search (1 of 7 at R = 40 within 12 minutes before this increment; not remeasured).
- Open: how many saved worlds to ship, and whether the variety is enough for the user.

**Next steps:**
1. The user reviews the change.
2. Per-file, architecture and code reviews.
3. Commit: regenerate the diagrams, delete the preview files.

## 2026-12-14 09:00 — Increment 6 (full-map search) — Phase: Spec

**Status:** awaiting-validation

**Pending documents:** doc/Modelisation/Packages/builder.preview.puml, doc/Modelisation/Packages/builder_preview.svg

**Phase & Gate:** Opened by the user after the full-map search found the first valid worlds for the 66-biome graph. The user gives their own view of the need first. Gate: the user validates the NEEDS rows, the class diagram and the file list.

**What changed:**
- NEEDS.md: three increment 6 rows added and validated by the user; the increment 5 row is marked replaced by the full-map builder.
- Class diagram draft: doc/Modelisation/Packages/builder.preview.puml and builder_preview.svg (the user left the structure to the draft and will validate it).

**Decisions made:**
- The user approved opening this increment to replace the builder's search with the full-map search.
- User's need: a player's seed deterministically gives a world that follows the whole graph, at world creation, in 60 s (2 minutes at most). Every Minecraft seed must work. No upper limit on map size. Creating and validating a graph takes minutes at worst; a one-off run of up to four hours for variety is acceptable. A graph that cannot be built must come with a hint on what to change.
- Accepted by the user: worlds may start from saved valid worlds, varied by the seed (doc/design.md, "Varying a saved world per seed").
- User: rotation and mirroring alone would be noticed by players; they are only used combined with the seed's shuffle, never as the variation itself.
- User (2026-12-15): the work is split into increments. 6 = full-map search in the builder and a fast first world; 7 = saved worlds kept with the graph and repaired after edits; 8 = player world from a saved one at world creation. The 5-minute first-world target was dropped: 1 of 36 runs found a world within 5 minutes (aimed moves and R = 45 or 50 did not help; scratch probe out7).
- User (2026-12-15): increment 6 = the full-map search becomes the builder, and an edited graph is repaired from its previous valid world within 2 minutes. A graph with no saved valid world is not shippable. Three NEEDS rows drafted, awaiting validation.

**State of known issues:**
- Open: the first world of a new graph takes the slow search; the target is minutes at worst.
- Open: how many saved worlds to ship, and whether the variety is enough for the user.
- Open: 2 of 14 runs valid at R = 40 (12 minutes each), 0 of 8 at R = 35.
- Open: the scratch search paces itself by the clock, so a seed does not reproduce its world.

**Next steps:**
1. The user validates the class diagram and the file list.
2. Test plan, then Build.

## 2026-12-14 08:45 — Increment 5 (hard-to-build graphs) — Phase: Commit

**Status:** validated

**Pending documents:** none

**Phase & Gate:** The user approved committing increment 5 as a checkpoint on branch increment-5-gap-filling. Not merged, not pushed.

**What changed:**
- Committed hole filling, hole clearing, hole reports, witness graph fixtures, design findings and regenerated diagrams. 369 tests pass. Preview files deleted; scratch probes not committed.

**Decisions made:**
- Checkpoint only: increment 6 is expected to replace growth, repair, hole filling and clearing.

**State of known issues:**
- Open: the NEEDS row of increment 5 is not met (34 holes with no legal filler on the 66-biome graph at R = 30).
- Open: the clearing loop does not check for interruption and keeps the last state instead of the best one.
- Open: per-file, architecture and code reviews did not run.

**Next steps:**
1. Increment 6 spec.

## 2026-12-13 12:00 — Increment 5 (hard-to-build graphs) — Phase: Review

**Status:** validated

**Pending documents:** .claude/workflow/worldgen/STATE.md

**Phase & Gate:** Build validated by the user ("move on to review"). The user reviews the diff against 69acc74 first and gives their findings; only then do the per-file, architecture and code reviews run. Gate: the user resolves or accepts every finding.

**What changed:**
- Scratch probe tests moved out of the repo, so the diff holds only what will be committed. No source change yet.

**Decisions made:**
- The user validated the review on 2026-12-13 ("I validate the increment 5 review"). The per-file, architecture and code reviews did not run, and the known issues below were left open. No commit yet.
- A full-map search that switches rules on gradually (user's idea, scratch probe outside the repo) found the first valid world for the 66-biome graph: R = 40, 91 regions, 0 validator violations. 1 of 8 runs succeeded.
- Comparison done 2026-12-13, recorded in doc/design.md ("Full-map search"): loose R 20 33-35 of 36 (builder 22), exact R 12 19-20 of 30 (builder 6), 66-biome graph R 40 2 of 14, R 35 0 of 8. Gradual rules show no advantage over all rules on. The user calls this search "our best chance at making this work".
- Proposed, not decided: increment 6 replaces growth, repair, hole filling and clearing with this search.

**State of known issues:**
- Open: the NEEDS row asks for 0 holes with no legal filler on the 66-biome graph at R = 30, seeds 0-4. Not met with tuned clearing (vanilla/real-graph-r30-clearing.txt): 0 of 5 built, 46 holes, 34 of them with no legal filler, 207 unclaimed hexes. Without clearing the same seeds left 120: the rounds keep the last state, not the best one.
- Open: a failing seed takes 132-159 s there (one took 1477 s, cause unknown), over the 60 s editor-check budget, and the clearing loop does not check for interruption.
- Open: the default copy fill 0.4 leaves the small TRIO graph unbuilt (its regions' maxima cannot cover the map without copies); its tests pin 0.8.
- Open: loose witness graphs at R 20 build 22 of 36 seeds, at R 30 6 of 12.

**Next steps:**
1. Commit phase.
2. The user decides the NEEDS row and the copy fill default.
3. The user decides whether increment 6 replaces the builder's search, and whether increment 5 is committed as a checkpoint first.

## 2026-12-05 11:45 — Increment 5 (hard-to-build graphs) — Phase: Build

**Status:** validated

**Pending documents:** doc/Modelisation/Packages/builder.preview.puml, doc/Modelisation/Packages/builder_preview.svg

**Phase & Gate:** Spec validated by the user (NEEDS row, builder.preview diagram, file list). Building test-first. Gate: the user validates the build and the re-run hole probe.

**What changed:**
- `FillerDomains` (new): per unclaimed cell, a bitset of the biomes that could fill it; dead-cell count. `Partition` updates it on assign/clear and exposes `deadCells()`, `wouldKillNeighbour`, `fillers`.
- `RegionGrowth.canTake` refuses a claim that kills a neighbour; `DefectCost` adds `DEAD_CELL_WEIGHT` (= illegal contact weight).
- `Hole`, `HoleVerdict`, `HoleCensus`, `HoleReport` (new); `Failed` carries `List<Hole>`; `NoWitness` carries the holes of the closest failed seed; `BuildCommand` and `Tier2Command` print the report.
- `core/build.gradle`, `builder/build.gradle`: JavaExec tasks use the build toolchain (`buildProbe` launched Java 8 from PATH; confirmed).
- `HoleFilling`, `UnclaimedPatches` (new); `Partition.addRegion/target/regionsPerBiome/wouldBiomeKillNeighbour`; `RegionGrowth.grow(partition, random, firstRegion)` and targets read from the partition; `DefectCost.trial` (cost and dead-cell change); `LocalRepair` skips moves that raise the dead-cell count; `BuildStats.addedRegions`; `WorldBuilder` runs filling and a second repair when holes remain.
- Tests: `FillerDomainsTest`, `DefectCostTest`, `HoleCensusTest`, `HoleReportTest`, `HoleFillingTest` (new); `Recount` recounts dead cells; growth, partition, repair (red without the rule: 5 of 27 fail), WorldBuilder and Tier2Search cases added. 310 tests pass (core 108, builder 156, solver 46).

**Decisions made:**
- D (user): repair refuses dead cells, and holes get new regions after growth.
- Q10: growth, then hole filling (one new region per hole growth could not take), growth of the new regions, repeated until no region is added or 3 passes; then repair.
- Q11: the new region seeds at the hole's deepest cell; biome from that cell's filler set, preferring the one legal in most hole cells, then one whose minimum fits, ties at random; target = hole size capped at the biome's maximum.
- Q12: holes smaller than every legal minimum also get a region; repair enlarges it from its neighbours.
- Q13: `Partition.addRegion(biome, target)` grows the region arrays; `RegionPlan` stays the drawn plan; `BuildStats` counts per-biome regions from the partition.
- Q14: repair skips a move that raises the dead-cell count; the dead-cell cost stays for cells already dead.
- Q15: the probe prints regions added by hole filling; the NEEDS row is unchanged.
- Deviation from Q10, kept by the user ("on the basis we work on a limited world, I believe I should allow repair passes": extra repair time is acceptable): hole filling runs after repair, only if repair leaves unclaimed cells, then repair runs again with the same step budget. Filling before repair broke the soundness builds (TRIO 4/5, COAST 1/5): it seeded regions in holes repair used to close by reshaping, and they stayed below their minimum. With filling after repair, every soundness build passes and TRIO builds 5/5.

**State of known issues:**
- Re-run, current graph, R = 30, seeds 0-4 (`buildProbe`, output in the session scratchpad, probe5/r30-after.txt): 0 of 5 built. Unclaimed 61/54/148/130/78 (471 hexes, was 503). Holes 167 (was 224): NO_FILLER 54 (was 174), TOO_SMALL 113 (was 50). NEEDS row not met (indicator wants 0 NO_FILLER).
- Reading: the remaining NO_FILLER holes are mostly large (up to 52 hexes) and ringed by 4-8 biomes. The hole-level verdict asks for one biome legal beside all of them, which the per-cell check does not guarantee; several biomes could share such a hole, but the region plan is fixed after placement, so no new region can take it. Small NO_FILLER holes may also come from repair, which only pays a cost for a dead cell.

- Re-run with hole filling (probe5/r30-filling.txt): 0 of 5 built. Unclaimed 19/40/73/13/18 (163 hexes, was 471 then 503). Holes 27: NO_FILLER 18, TOO_SMALL 9. 27-45 regions added per seed; final cost 792-2446, so even the filled maps are far from valid. NEEDS row still not met.
- Unknown: why the remaining holes got no region (no live cell, no usable biome, or the 3-pass cap) and which defects make up the final cost.

- Next step chosen by the user: A, a scratch probe (not committed) that breaks the final cost down by defect type and gives the reason each remaining hole got no region.

- Breakdown probe (scratch `CostBreakdownProbeTest`, not to be committed; output probe5/r30-breakdown.txt; its sum matches DefectCost.total on every seed): final cost 9003 over 5 seeds = size below minimum 6066 (67 %; planned regions 2906, added regions 3160), illegal contacts 1730 (173 contacts), unclaimed 652, shape 555, unmet requirements 0, dead cells 0. Remaining 27 holes: 9 got no region only because filling tries the deepest live cell alone, 7 have no usable biome at any live cell, 11 were seedable (3-pass cap hit, or the second repair re-opened them).

- User chose A (fewer, smaller regions). Minima measured: planned regions' minima take 2235-2258 of 2791 cells; hole filling added 593-1525 more, so every seed overfilled the map. `HoleFilling` now adds a region only if its minimum fits the cells the regions' minima leave spare, and prefers a minimum that fits the hole, then the smallest minimum, then the most legal hole cells (replaces Q11's order, per option A). Tests red first (budget, preference over 10 seeds); 321 tests pass.
- Re-run with the budget, copy fill 0.8 (probe5/r30-budget.txt): cost 9003 to 5938; size below min 6066 to 1340; illegal contacts 1730 to 2210; unclaimed hexes 163 to 355; 0 built.
- Copy-fill sweep with the budget (probe5/r30-fill0.4.txt, r30-fill0.6.txt), total cost over 5 seeds: 0.8 = 5938, 0.6 = 4170, 0.4 = 4021 (best seed 437). At 0.4 the plan has no copies (66 regions) and hole filling adds 30-36. Still 0 built. At 0.4: illegal contacts 1220, size below min 1236, shape 841, unclaimed 724.

- User chose C (illegal contacts); default copy fill not decided, stays 0.8. Scratch `ContactProbeTest` (probe5/r30-contacts0.8.txt, r30-contacts0.4.txt): placement and growth leave 0 illegal contacts on every seed; the first repair creates 42-80 while 114-228 cells are still unclaimed; hole filling adds none; the second repair removes some (14-50 left). Final contacts are spread over many pairs (top pair 9 of 221 at 0.8; at 0.4, 35 of 122 are two copies touching, mostly ocean). No single biome pair stands out to loosen: the contacts come from repair trading them for other costs.

- User chose A (hard rule): `LocalRepair` skips a move that adds an illegal contact, as it already did for dead cells; `DefectCost.Trial` carries the illegal-contact change. Test `repairNeverAddsAnIllegalContact` (a dead centre hex ringed by SEA and HILLS) is red without the rule (2 of 5 seeds) and green with it; 328 tests pass (core 108, builder 174, solver 46).
- Re-run (probe5/r30-hardcontact0.8.txt, r30-hardcontact0.4.txt; breakdowns r30-hardcontact-breakdown0.8.txt, r30-hardcontact-breakdown0.4.txt): 0 illegal contacts after every stage on every seed. Total cost over 5 seeds: 0.8 = 5020 (was 5938), 0.4 = 4068 (was 4021). Cost is now mostly unclaimed hexes: 0.8 = 851 hexes (cost 3404), size below min 408, shape 1208; 0.4 = 766 hexes (cost 3064), size below min 0, shape 1004. Still 0 built. Remaining holes at 0.8 / 0.4: 17 / 13 where only a cell other than the deepest has a usable biome, 19 / 16 where every filler would copy a neighbouring region or kill a neighbour, 3 / 13 seedable (pass cap or re-opened).

- User chose A and C. `HoleFilling` tries the hole's cells deepest first and seeds at the first with a usable biome (was: the deepest live cell only); its 3-pass cap is gone, since the minima budget bounds the passes. `WorldBuilder` alternates filling and repair while filling adds regions. Tests `aHoleWhoseDeepestHexHasNoUsableBiomeIsSeededElsewhere` and `fillingStopsOnlyWhenNoHoleCanTakeARegion` are red on the old code; 332 tests pass (core 108, builder 178, solver 46).
- Re-run (probe5/r30-anycell-Contact0.8.txt, r30-anycell-Contact0.4.txt, r30-anycell-CostBreakdown0.8.txt, r30-anycell-CostBreakdown0.4.txt): 0 illegal contacts throughout; 1-4 filling rounds per seed. Total cost over 5 seeds: 0.8 = 4736 (was 5020), 0.4 = 1218 (was 4068). Unclaimed hexes: 0.8 = 494 (was 851), 0.4 = 120 (was 766; 15-35 per seed). Still 0 built. At 0.4 every one of the 51 remaining holes is one where every filler would copy a neighbouring region or kill a neighbour; at 0.8, 54 such holes plus 22 where a usable biome exists but the minima budget refused it or repair re-opened the hole.

- User chose B and D. Before building B, the breakdown probe was extended to ask, for each live cell of a blocked hole, what stops the same-biome region beside it from taking the cell (probe5/r30-joins0.4.txt): of 120 such cells at 0.4, 84 would kill a neighbouring hex, 35 have no same-biome region beside them (every filler kills), 1 would add a contact; none is blocked by a region at its maximum. B (grow a neighbouring region past its target) would therefore reach none of them; B not built. The blocked holes are local dead ends: no legal assignment of the hole's cells exists with the surrounding regions as they are.
- D applied: `RegionPlan.DEFAULT_COPY_FILL` 0.4 (was 0.8). Side effect found by the tests: TRIO (3 biomes, maxima 75 hexes, map 91 hexes) builds 0 of 10 seeds at 0.4 and 10 of 10 at 0.6 and 0.8 (scratch `TrioFillProbeTest`, not to be committed). At 0.4 the plan draws no copy, repair overfills the regions past their maxima instead of leaving holes, and hole filling only acts on unclaimed cells, so no copy is ever added. `BuilderFixtures.TRIO_COPY_FILL` pinned to 0.8 so the TRIO tests keep testing plan copies; 332 tests pass.
- Current graph at 0.6 (probe5/r30-joins0.6.txt): total cost 2838 over 5 seeds, 188 unclaimed hexes, 80 blocked holes (149 cells kill a hex). 0.4 stays the better of the two on this graph (1218, 120 hexes).

- User redirected: stop tuning for the 66-biome graph; establish whether the builder reliably builds a graph known to have a world. Vanilla-only graphs tried first (scratchpad vanilla/): the 48-biome vanilla subset of the current graph builds 0 of 9 seeds (R 20/25/30; best R 30 seed 9-12 hexes unclaimed), a hand-made 14-biome vanilla graph 0 of 30 (R 12/15/20); Tier 2 at R 12 gives "relaxation feasible: no proof", so neither graph is known to have a world.
- User chose witness graphs. `RandomLayouts` (core test fixture, new): a random world with one connected region per biome, vanilla names. `WitnessGraphs` (core test fixture, new): exact graph (only the contacts, rim biomes, sizes and outlines the world shows; minimum under 3 hexes when a region has a thin hex) and loose graph (plus 25 % random extra pairs and border biomes, widths x1.3, perimeter ratio +0.5). Tests: `WitnessGraphsTest` (the world passes the validator under both graphs; loose contains exact), `WitnessBuildTest` (R 8, 8 biomes, 5 exact and 5 loose graphs: some seed of 5 builds each; 8.6 s). 367 tests pass (core 131, builder 190, solver 46).
- Witness build rates (scratch `WitnessProbeTest`, not to be committed; vanilla/witness-r12-r20.txt):
  - R 8, 8 biomes, 200k repair steps: exact 5/5 graphs, 8/25 seeds; loose 5/5 graphs, 19/25 seeds.
  - R 12, 14 biomes, 1M steps: exact 1/5 graphs, 1/15 seeds; loose 3/5 graphs, 5/15 seeds. Most loose failures leave exactly 2 unclaimed hexes and nothing else (cost 8).
  - R 20, 25 biomes, 2M steps: exact 0/4 graphs (19-93 hexes unclaimed); loose 1/4 graphs, 3/12 seeds (4-16 hexes unclaimed otherwise).
  - Reading: the builder is not reliable on graphs known to have a world, and gets worse with size. Its failures are almost all unclaimed hexes with no other violation.
- User chose E (clear and refill). `HoleClearing` (new): releases the claimed cells within a radius of every hole, nearest first, only where the region keeps a cell and stays connected. `RegionConnectivity` (new): that removability check, moved out of `LocalRepair`. `WorldBuilder`: after the first settle (repair, then fill and repair until filling adds none), up to 8 rounds of clear, grow all regions, settle; radius 2, widening by 1 every 2 rounds. `HoleClearingTest` (3 cases). 372 tests pass (core 131, builder 195, solver 46).
- Witness build rates with clearing (vanilla/witness-clearing.txt), before → after:
  - R 8 exact 8/25 → 8/25 seeds (failures are now size and shape violations, 0 unclaimed); loose 19/25 → 20/25.
  - R 12 exact 1/15 → 1/15; loose 3/5 → 5/5 graphs, 5/15 → 9/15 seeds.
  - R 20 exact 0/12 (unclaimed 19-93 → 4-40); loose 3/12 → 3/12 (unclaimed 2-15). R 20 probe takes 1200 s: each round repeats the full repair budget.
  - The 2-hex failures that remain are holes whose two hexes each have a filler, but no biome fits both (census verdict NO_FILLER): filling either hex kills the other, and regrowth after clearing rebuilds the same pattern.

- User asked to tune E. Many short clearing rounds beat few long ones. `ClearingSettings` (new record: rounds, radius, repair steps per round) is part of `BuildSettings`; default 1500 rounds, radius 3, 25k steps. The widening radius is gone (no gain). Once the holes are gone, `WorldBuilder` runs one full repair if defects remain. `WitnessBuildTest` gains a seed that builds only with clearing.
- Held-out witness graphs (seeds from 101, not used for tuning; vanilla/clearing-holdout.txt), no clearing → tuned clearing, graphs then seeds:
  - Loose: R 8 16/20, 42/60 → 20/20, 59/60. R 12 15/20, 27/60 → 20/20, 57/60. R 20 1/12, 1/36 → 9/12, 22/36. R 30 with 40 biomes: 4/6, 6/12 (no baseline).
  - Exact: R 8 17/20, 34/60 → 18/20, 37/60. R 12 3/10, 3/30 → 4/10, 6/30. Failures are now mostly full maps with size or shape defects.
- The hand-written basic vanilla graph (14 biomes) still builds 0 seeds, because it has no world at any radius: only ocean touches both land and deep ocean, and two ocean regions may not touch, so one ocean region must ring every island. Desert needs 64 hexes; a ring around that needs a perimeter ratio of at least 2.05, the limit is 1.5. (Paper argument plus arithmetic, not checked by Tier 2.)
- Scratch copy with coasts corrected (the three coast biomes may touch each other and deep ocean; stony shore may touch plains and forest; ocean ratios 1.5 → 3): 7/10 seeds at R 12, 4/10 at R 14, 8/10 at R 16 (vanilla/vanilla-coast3-clearing.txt).

**Next steps:**
1. The user decides whether the tuned builder is reliable enough to close Build, and whether a check for contacts with no legal end (a pair with no common neighbour) is worth an increment.
2. The user decides on D given the TRIO regression (keep 0.4 with a floor so the regions' maxima always cover the map, go back to 0.6/0.8, or other), and chooses the lever for the kill-blocked holes (B does not reach them).

## 2026-12-05 10:00 — Increment 5 (hard-to-build graphs) — Phase: Spec

**Status:** validated

**Pending documents:** .claude/workflow/worldgen/NEEDS.md, doc/Modelisation/Packages/builder.preview.puml, doc/Modelisation/Packages/builder_preview.svg

**Phase & Gate:** Increment 5 chosen by the user: treat the current graph as possible but hard to build, and work on the builder's unclaimed holes. Branch `increment-5-gap-filling` cut from `increment-4-conflict-naming`. First step agreed: a probe that classifies every hole a failed build leaves. Probe done; design questions next. Gate: NEEDS amendment (if any) validated, then the class diagram and file list.

**What changed:**
- `builder/src/test/java/biomegraph/builder/HoleProbeTest.java`: scratch probe, not to be committed. Replays a failed build (editor-check budgets) and, per connected unclaimed patch, lists its size, the biomes around it, and which biome could fill it: extend a neighbouring region (legal beside all others, room under its max), a new copy (legal beside all, min fits), legal but min too large, or none.

**Decisions made:**
- Q1: look-ahead check. Each unclaimed hex keeps the set of biomes still legal beside all its claimed neighbours; growth refuses a claim that empties a neighbour's set, repair counts such hexes as a cost.
- Q2: "legal beside all neighbours" only, no reachability; the probe is re-run afterwards to decide whether the too-small holes need more.
- Q3: new NEEDS row "the builder never leaves a hex that no biome may fill"; indicator 0 no-filler holes at R = 30, seeds 0-4; a missing world is reported, not a failure.
- Q4: the hole report becomes a feature: a failed build carries its holes (biomes around, why nothing fits), printed by BuildCommand and Tier2Command.
- Q5: the look-ahead applies to growth (refusal) and repair (cost) only; seed placement unchanged unless the re-run probe points at it.
- Q6: a new FillerDomains class, updated by Partition.assign/clear, keeps per hex a bitset of biomes that are deep enough, border-legal on the rim, and equal or legal beside every claimed neighbour, plus a count of unclaimed hexes with an empty set.
- Q7: DefectCost gains a dead-hex weight of 10, equal to an illegal contact.
- Q8: Hole record (size, rim, biomes around, verdict NO_FILLER / TOO_SMALL / FILLABLE, candidates), built by HoleCensus; Failed carries List<Hole> in place of its unclaimed count; NoWitness carries the holes of the seed with the fewest unclaimed hexes.
- Q9: HoleReport prints holes grouped by the biomes around them, holes and hexes per group, largest first, top 10 groups.

**State of known issues:**
- Probe, current graph, R = 30, seeds 0-4 (65-145 unclaimed hexes each), 224 holes, 503 hexes: 174 holes (418 hexes) have NO biome legal beside every biome around them; 50 holes (85 hexes) have a legal biome only with a minimum far above the hole (e.g. ocean, min 43, for 1-5 hexes). No hole could be filled by extending a neighbour or by a new copy. 88 of the no-filler holes are single hexes; 63 holes touch only two biomes. Output in the session scratchpad (probe5/r30.txt).
- Reading: the holes are strips too thin for any buffer between regions that may not touch. They are made during placement and growth, and nothing afterwards can fill them; the region plan and repair are not the bottleneck.

**Next steps:**
1. The user validates the NEEDS row, the class diagram (builder.preview) and the file list.
2. Build, test-first.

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
