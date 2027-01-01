package com.caliyeti.catanboardanalyzer.service;

import com.caliyeti.catanboardanalyzer.model.*;
import com.caliyeti.catanboardanalyzer.model.ScenarioMapLayout.AxialCoord;
import com.caliyeti.catanboardanalyzer.model.ScenarioMapLayout.Point2D;
import com.caliyeti.catanboardanalyzer.model.ScenarioTopology.HexTileTopology;
import com.caliyeti.catanboardanalyzer.model.ScenarioTopology.IntersectionTopology;
import com.caliyeti.catanboardanalyzer.model.ScenarioTopology.PathTopology;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;

/**
 * Service that orchestrates the 4-stage Catan board generation pipeline:
 *
 * <ol>
 *   <li>Fetch cached static {@link ScenarioTopology} and pools from {@link ScenarioRegistry}.</li>
 *   <li>Compute canvas coordinates via {@link ScenarioMapLayout#compute}.</li>
 *   <li>Shuffle terrains, number tokens, and harbors via {@link ScenarioPool#shuffle}.</li>
 *   <li>Assemble immutable {@link Board}, {@link HexTile}, {@link Intersection}, {@link Harbor},
 *       and {@link Path} DTOs.</li>
 * </ol>
 */
@Service
public class BoardService {

    /**
     * Golden-ratio Weyl constant mixed into the board seed to derive an independent deterministic
     * RNG stream for harbor placement so future terrain/token restriction solvers cannot perturb
     * harbor assignments.
     */
    private static final long HARBOR_SEED_SALT = 0x9E3779B97F4A7C15L;

    private final ScenarioRegistry scenarioRegistry;

    /**
     * Creates a new {@code BoardService} using the provided {@link ScenarioRegistry}.
     *
     * @param scenarioRegistry registry supplying cached scenario topologies and resource pools
     */
    public BoardService(ScenarioRegistry scenarioRegistry) {
        this.scenarioRegistry = scenarioRegistry;
    }

    /**
     * Generates a complete immutable {@link Board} for the specified scenario, orientation,
     * geometry, and deterministic numeric random seed.
     *
     * @param orientation hex orientation ({@code "pointy"} or {@code "flat"})
     * @param scenarioKey scenario key (for example {@code "catan-3-4"} or {@code "catan-5-6"})
     * @param hexRadius outer radius of each hexagon in pixels
     * @param canvasWidth target canvas width in pixels
     * @param canvasHeight target canvas height in pixels
     * @param seed deterministic numeric seed controlling terrain, number-token, and harbor
     *     shuffling
     * @return assembled {@link Board} DTO ready for JSON serialization
     * @throws IllegalArgumentException if {@code scenarioKey} is not a supported {@link Scenario}
     */
    public Board generateBoard(
            String orientation,
            String scenarioKey,
            double hexRadius,
            double canvasWidth,
            double canvasHeight,
            long seed
    ) {
        return generateBoard(
                orientation,
                scenarioKey,
                hexRadius,
                canvasWidth,
                canvasHeight,
                Long.toString(seed),
                BoardGenerationRestrictions.NONE
        );
    }

    /**
     * Generates a complete immutable {@link Board} for the specified scenario, orientation,
     * geometry, deterministic numeric random seed, and generation restrictions.
     *
     * @param orientation hex orientation ({@code "pointy"} or {@code "flat"})
     * @param scenarioKey scenario key (for example {@code "catan-3-4"} or {@code "catan-5-6"})
     * @param hexRadius outer radius of each hexagon in pixels
     * @param canvasWidth target canvas width in pixels
     * @param canvasHeight target canvas height in pixels
     * @param seed deterministic numeric seed controlling terrain, number-token, and harbor
     *     shuffling
     * @param restrictions optional generation constraints ({@code null} is treated as
     *     {@link BoardGenerationRestrictions#NONE})
     * @return assembled {@link Board} DTO ready for JSON serialization
     * @throws IllegalArgumentException if {@code scenarioKey} is not a supported {@link Scenario}
     */
    public Board generateBoard(
            String orientation,
            String scenarioKey,
            double hexRadius,
            double canvasWidth,
            double canvasHeight,
            long seed,
            BoardGenerationRestrictions restrictions
    ) {
        return generateBoard(
                orientation,
                scenarioKey,
                hexRadius,
                canvasWidth,
                canvasHeight,
                Long.toString(seed),
                restrictions
        );
    }

    /**
     * Generates a complete immutable {@link Board} for the specified scenario, orientation,
     * geometry, and optional numeric or named string seed with no active generation restrictions.
     *
     * @param orientation hex orientation ({@code "pointy"} or {@code "flat"})
     * @param scenarioKey scenario key (for example {@code "catan-3-4"} or {@code "catan-5-6"})
     * @param hexRadius outer radius of each hexagon in pixels
     * @param canvasWidth target canvas width in pixels
     * @param canvasHeight target canvas height in pixels
     * @param seed optional seed string (numeric {@code Long} or arbitrary text; generates a random
     *     seed when {@code null} or blank)
     * @return assembled {@link Board} DTO ready for JSON serialization
     * @throws IllegalArgumentException if {@code scenarioKey} is unsupported or {@code seed}
     *     exceeds {@link SeedResolver#MAX_SEED_LENGTH} characters
     */
    public Board generateBoard(
            String orientation,
            String scenarioKey,
            double hexRadius,
            double canvasWidth,
            double canvasHeight,
            String seed
    ) {
        return generateBoard(
                orientation,
                scenarioKey,
                hexRadius,
                canvasWidth,
                canvasHeight,
                seed,
                BoardGenerationRestrictions.NONE
        );
    }

    /**
     * Generates a complete immutable {@link Board} for the specified scenario, orientation,
     * geometry, optional numeric or named string seed, and generation restrictions.
     *
     * @param orientation hex orientation ({@code "pointy"} or {@code "flat"})
     * @param scenarioKey scenario key (for example {@code "catan-3-4"} or {@code "catan-5-6"})
     * @param hexRadius outer radius of each hexagon in pixels
     * @param canvasWidth target canvas width in pixels
     * @param canvasHeight target canvas height in pixels
     * @param seed optional seed string (numeric {@code Long} or arbitrary text; generates a random
     *     seed when {@code null} or blank)
     * @param restrictions optional generation constraints ({@code null} is treated as
     *     {@link BoardGenerationRestrictions#NONE})
     * @return assembled {@link Board} DTO ready for JSON serialization
     * @throws IllegalArgumentException if {@code scenarioKey} is unsupported or {@code seed}
     *     exceeds {@link SeedResolver#MAX_SEED_LENGTH} characters
     */
    public Board generateBoard(
            String orientation,
            String scenarioKey,
            double hexRadius,
            double canvasWidth,
            double canvasHeight,
            String seed,
            BoardGenerationRestrictions restrictions
    ) {
        Scenario scenario = Scenario.fromKey(scenarioKey);
        SeedResolver.ResolvedSeed resolvedSeed = SeedResolver.resolve(seed);
        BoardGenerationRestrictions activeRestrictions =
                restrictions == null ? BoardGenerationRestrictions.NONE : restrictions;

        // 1. Static Topology (cached once per scenario — IDs & adjacencies never change)
        ScenarioTopology topology = scenarioRegistry.getTopology(scenario);
        Map<Integer, AxialCoord> tileAxialCoords = scenarioRegistry.getAxialCoords(scenario);

        // 2. Map Layout (recomputed only from orientation, hexRadius, and canvas size)
        Map<Integer, List<Integer>> tileIntersectionIds = new LinkedHashMap<>();
        List<Integer> tileIds = new ArrayList<>(topology.hexTiles().size());
        for (HexTileTopology tile : topology.hexTiles()) {
            tileIds.add(tile.id());
            tileIntersectionIds.put(tile.id(), tile.intersectionIds());
        }

        ScenarioMapLayout layout = ScenarioMapLayout.compute(
                scenario.key(),
                orientation,
                hexRadius,
                canvasWidth,
                canvasHeight,
                tileAxialCoords,
                tileIntersectionIds
        );

        // 3. Resource Pool Allocation (deterministic per scenario + seed + restrictions)
        ScenarioPool tilePool = ScenarioPool.shuffleTiles(
                scenario.key(),
                resolvedSeed.numericSeed(),
                tileIds,
                scenarioRegistry.getTerrainPool(scenario),
                scenarioRegistry.getNumberTokenPool(scenario)
        );
        Map<Integer, ScenarioPool.HarborType> pathHarbors =
                generateHarbors(scenario, activeRestrictions, resolvedSeed.numericSeed());

        // 4. Assemble final Board DTOs
        List<HexTile> hexTiles = new ArrayList<>(topology.hexTiles().size());
        for (HexTileTopology t : topology.hexTiles()) {
            AxialCoord axialCoord = layout.tileAxialCoords().get(t.id());
            Point2D center = layout.tileCenters().get(t.id());
            Terrain terrain = Terrain.valueOf(tilePool.tileTerrains().get(t.id()));
            Integer numberToken = tilePool.tileNumberTokens().get(t.id()); // null for DESERT

            hexTiles.add(new HexTile(
                    t.id(),
                    axialCoord.q(),
                    axialCoord.r(),
                    terrain,
                    numberToken,
                    center.x(),
                    center.y(),
                    t.intersectionIds()
            ));
        }

        List<Intersection> intersections = new ArrayList<>(topology.intersections().size());
        for (IntersectionTopology i : topology.intersections()) {
            Point2D pt = layout.intersectionPoints().get(i.id());

            intersections.add(new Intersection(
                    i.id(),
                    pt.x(),
                    pt.y(),
                    i.adjacentHexTileIds(),
                    i.adjacentPathIds()
            ));
        }

        List<Harbor> harbors = new ArrayList<>(pathHarbors.size());
        Map<Integer, Harbor> harborByPathId = new LinkedHashMap<>();
        int nextHarborId = 1;

        for (PathTopology p : topology.paths()) {
            ScenarioPool.HarborType harborType = pathHarbors.get(p.id());
            if (harborType != null) {
                Harbor harbor = new Harbor(
                        nextHarborId++,
                        p.id(),
                        HarborType.valueOf(harborType.name()),
                        List.of(p.startIntersectionId(), p.endIntersectionId())
                );
                harbors.add(harbor);
                harborByPathId.put(p.id(), harbor);
            }
        }

        List<Path> paths = new ArrayList<>(topology.paths().size());
        for (PathTopology p : topology.paths()) {
            paths.add(new Path(
                    p.id(),
                    p.type(),
                    p.startIntersectionId(),
                    p.endIntersectionId(),
                    p.adjacentHexTileIds(),
                    harborByPathId.get(p.id()) // null if no harbor on this edge
            ));
        }

        return new Board(
                orientation,
                scenario.key(),
                resolvedSeed.displaySeed(),
                hexRadius,
                canvasWidth,
                canvasHeight,
                hexTiles,
                intersections,
                harbors,
                paths,
                scenarioRegistry.getExpectedPools(scenario)
        );
    }

    /**
     * Deterministically generates coastal harbor placements ({@code pathId -> HarborType}) for the
     * specified scenario, generation restrictions, and 64-bit seed.
     *
     * <p>Centralizing harbor placement here keeps full board generation and future harbor-only
     * shuffles aligned as new scenarios and harbor restrictions are added.
     *
     * @param scenario target scenario (must not be {@code null})
     * @param restrictions optional generation constraints ({@code null} is treated as
     *     {@link BoardGenerationRestrictions#NONE})
     * @param seed deterministic 64-bit seed controlling harbor slot and type assignment
     * @return immutable map from coastal path ID to assigned {@link ScenarioPool.HarborType}
     */
    public Map<Integer, ScenarioPool.HarborType> generateHarbors(
            Scenario scenario,
            BoardGenerationRestrictions restrictions,
            long seed
    ) {
        Objects.requireNonNull(scenario, "scenario must not be null");
        BoardGenerationRestrictions activeRestrictions =
                restrictions == null ? BoardGenerationRestrictions.NONE : restrictions;

        List<Integer> candidateSlotPathIds =
                activeRestrictions.isEnabled(BoardGenerationRestriction.RECOMMENDED_HARBOR_PLACEMENT)
                        ? scenarioRegistry.getRecommendedHarborSlotPathIds(scenario)
                        : scenarioRegistry.getHarborSlotPathIds(scenario);
        List<ScenarioPool.HarborType> harborPool = scenarioRegistry.getHarborPool(scenario);

        Random harborRandom = new Random(seed ^ HARBOR_SEED_SALT);
        return ScenarioPool.shuffleHarbors(candidateSlotPathIds, harborPool, harborRandom);
    }
}