package com.caliyeti.catanboardanalyzer.service;

import com.caliyeti.catanboardanalyzer.model.PathType;
import com.caliyeti.catanboardanalyzer.model.Scenario;
import com.caliyeti.catanboardanalyzer.model.ScenarioMapLayout.AxialCoord;
import com.caliyeti.catanboardanalyzer.model.ScenarioPool.HarborType;
import com.caliyeti.catanboardanalyzer.model.ScenarioPools;
import com.caliyeti.catanboardanalyzer.model.ScenarioTopology;
import com.caliyeti.catanboardanalyzer.model.ScenarioTopology.HexTileTopology;
import com.caliyeti.catanboardanalyzer.model.ScenarioTopology.IntersectionTopology;
import com.caliyeti.catanboardanalyzer.model.ScenarioTopology.PathTopology;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Registry that precomputes and caches static {@link ScenarioTopology} graphs, axial hex
 * coordinates, eligible coastal harbor slots, and official resource/token/harbor pools for every
 * supported {@link Scenario}.
 */
@Component
public class ScenarioRegistry {

    private static final int[][] CORNER_OFFSETS = {
            {  2, -1, -1 }, // i=0: top-right     (-30°)
            {  1,  1, -2 }, // i=1: bottom-right  (+30°)
            { -1,  2, -1 }, // i=2: bottom        (+90°)
            { -2,  1,  1 }, // i=3: bottom-left   (+150°)
            { -1, -1,  2 }, // i=4: top-left      (+210°)
            {  1, -2,  1 }  // i=5: top           (+270°)
    };
    private record CornerKey(int x, int y, int z) {}

    private record EdgeKey(int startId, int endId) {
        EdgeKey {
            if (startId > endId) {
                int tmp = startId;
                startId = endId;
                endId = tmp;
            }
        }
    }

    private final Map<Scenario, ScenarioTopology> topologies = new EnumMap<>(Scenario.class);
    private final Map<Scenario, Map<Integer, AxialCoord>> axialCoords = new EnumMap<>(Scenario.class);
    private final Map<Scenario, List<Integer>> harborSlots = new EnumMap<>(Scenario.class);
    private final Map<Scenario, List<String>> terrainPools = new EnumMap<>(Scenario.class);
    private final Map<Scenario, List<Integer>> numberTokenPools = new EnumMap<>(Scenario.class);
    private final Map<Scenario, List<HarborType>> harborPools = new EnumMap<>(Scenario.class);
    private final Map<Scenario, ScenarioPools> expectedPools = new EnumMap<>(Scenario.class);

    /**
     * Initializes and caches static topologies, coordinates, and official pools for
     * {@link Scenario#CATAN_3_4} and {@link Scenario#CATAN_5_6}.
     */
    public ScenarioRegistry() {
        register(
                Scenario.CATAN_3_4,
                hexRows(new int[][] {
                    { -2,  0,  2 },
                    { -1, -1,  2 },
                    {  0, -2,  2 },
                    {  1, -2,  1 },
                    {  2, -2,  0 }
                }),
                List.of(),
                List.of(
                    "FOREST", "FOREST", "FOREST", "FOREST",
                    "PASTURE", "PASTURE", "PASTURE", "PASTURE",
                    "FIELDS", "FIELDS", "FIELDS", "FIELDS",
                    "HILLS", "HILLS", "HILLS",
                    "MOUNTAINS", "MOUNTAINS", "MOUNTAINS",
                    "DESERT"
                ),
                List.of(2, 3, 3, 4, 4, 5, 5, 6, 6, 8, 8, 9, 9, 10, 10, 11, 11, 12),
                List.of(
                    HarborType.GENERIC, HarborType.GENERIC, HarborType.GENERIC, HarborType.GENERIC,
                    HarborType.WOOD, HarborType.SHEEP, HarborType.WHEAT, HarborType.BRICK, HarborType.ORE
                )
        );

        register(
                Scenario.CATAN_5_6,
                hexRows(new int[][] {
                    { -3,  0,  2 },
                    { -2, -1,  2 },
                    { -1, -2,  2 },
                    {  0, -3,  2 },
                    {  1, -3,  1 },
                    {  2, -3,  0 },
                    {  3, -3, -1 }
                }),
                List.of(),
                List.of(
                    "FOREST", "FOREST", "FOREST", "FOREST", "FOREST", "FOREST",
                    "PASTURE", "PASTURE", "PASTURE", "PASTURE", "PASTURE", "PASTURE",
                    "FIELDS", "FIELDS", "FIELDS", "FIELDS", "FIELDS", "FIELDS",
                    "HILLS", "HILLS", "HILLS", "HILLS", "HILLS",
                    "MOUNTAINS", "MOUNTAINS", "MOUNTAINS", "MOUNTAINS", "MOUNTAINS",
                    "DESERT", "DESERT"
                ),
                List.of(
                    2, 2, 3, 3, 3, 4, 4, 4, 5, 5, 5, 6, 6, 6,
                    8, 8, 8, 9, 9, 9, 10, 10, 10, 11, 11, 11, 12, 12
                ),
                List.of(
                    HarborType.GENERIC, HarborType.GENERIC, HarborType.GENERIC, HarborType.GENERIC, HarborType.GENERIC,
                    HarborType.WOOD, HarborType.SHEEP, HarborType.SHEEP, HarborType.WHEAT, HarborType.BRICK, HarborType.ORE
                )
        );
    }

    /**
     * Returns the cached static {@link ScenarioTopology} for the given scenario.
     *
     * @param scenario target scenario
     * @return immutable {@link ScenarioTopology}, or {@code null} if unregistered
     */
    public ScenarioTopology getTopology(Scenario scenario) {
        return topologies.get(scenario);
    }

    /**
     * Returns the cached mapping from hex tile ID to {@link AxialCoord} for the given scenario.
     *
     * @param scenario target scenario
     * @return immutable map of tile IDs to axial coordinates, or {@code null} if unregistered
     */
    public Map<Integer, AxialCoord> getAxialCoords(Scenario scenario) {
        return axialCoords.get(scenario);
    }

    /**
     * Returns the list of coastal path IDs eligible for harbor placement in the given scenario.
     *
     * @param scenario target scenario
     * @return immutable list of eligible coastal path IDs, or {@code null} if unregistered
     */
    public List<Integer> getHarborSlotPathIds(Scenario scenario) {
        return harborSlots.get(scenario);
    }

    /**
     * Returns the official terrain multiset for the given scenario.
     *
     * @param scenario target scenario
     * @return immutable list of terrain names, or {@code null} if unregistered
     */
    public List<String> getTerrainPool(Scenario scenario) {
        return terrainPools.get(scenario);
    }

    /**
     * Returns the official dice-roll number token multiset for the given scenario.
     *
     * @param scenario target scenario
     * @return immutable list of number tokens ({@code 2}–{@code 12}), or {@code null} if
     *     unregistered
     */
    public List<Integer> getNumberTokenPool(Scenario scenario) {
        return numberTokenPools.get(scenario);
    }

    /**
     * Returns the official harbor type multiset for the given scenario.
     *
     * @param scenario target scenario
     * @return immutable list of {@link HarborType} values, or {@code null} if unregistered
     */
    public List<HarborType> getHarborPool(Scenario scenario) {
        return harborPools.get(scenario);
    }

    /**
     * Returns the official expected item count maps ({@link ScenarioPools}) for the given scenario.
     *
     * @param scenario target scenario
     * @return immutable {@link ScenarioPools} count summary, or {@code null} if unregistered
     */
    public ScenarioPools getExpectedPools(Scenario scenario) {
        return expectedPools.get(scenario);
    }

    private List<Integer> getPossibleHarborPathIds(List<PathTopology> paths) {
        List<Integer> ids = paths.stream()
                .filter(p -> p.type() == PathType.COASTAL)
                .map(PathTopology::id)
                .toList();
        if (ids.isEmpty()) {
            throw new IllegalStateException("No COASTAL paths found for harbor placement");
        }
        return ids;
    }

    private void register(
            Scenario scenario,
            List<AxialCoord> coords,
            List<Integer> harborSlotPathIds,
            List<String> terrainPool,
            List<Integer> numberTokenPool,
            List<HarborType> harborPool
    ) {
        Map<CornerKey, Integer> cornerToId = new LinkedHashMap<>();
        Map<Integer, List<Integer>> intersectionTiles = new LinkedHashMap<>();
        Map<Integer, List<Integer>> intersectionPaths = new LinkedHashMap<>();
        Map<EdgeKey, Integer> edgeToId = new LinkedHashMap<>();
        Map<Integer, List<Integer>> pathTiles = new LinkedHashMap<>();

        List<HexTileTopology> hexTiles = new ArrayList<>(coords.size());
        Map<Integer, AxialCoord> tileCoords = new LinkedHashMap<>();

        int nextTileId = 1;
        int nextIntersectionId = 1;
        int nextPathId = 1;

        for (AxialCoord coord : coords) {
            int tileId = nextTileId++;
            int q = coord.q();
            int r = coord.r();
            int s = -q - r;
            tileCoords.put(tileId, coord);

            List<Integer> tileIntersectionIds = new ArrayList<>(6);
            for (int[] offset : CORNER_OFFSETS) {
                CornerKey key = new CornerKey(
                        3 * q + offset[0],
                        3 * r + offset[1],
                        3 * s + offset[2]
                );
                Integer intersectionId = cornerToId.get(key);
                if (intersectionId == null) {
                    intersectionId = nextIntersectionId++;
                    cornerToId.put(key, intersectionId);
                    intersectionTiles.put(intersectionId, new ArrayList<>());
                    intersectionPaths.put(intersectionId, new ArrayList<>());
                }
                tileIntersectionIds.add(intersectionId);
                intersectionTiles.get(intersectionId).add(tileId);
            }
            hexTiles.add(new HexTileTopology(tileId, tileIntersectionIds));

            for (int i = 0; i < 6; i++) {
                EdgeKey edgeKey = new EdgeKey(
                        tileIntersectionIds.get(i),
                        tileIntersectionIds.get((i + 1) % 6)
                );
                Integer pathId = edgeToId.get(edgeKey);
                if (pathId == null) {
                    pathId = nextPathId++;
                    edgeToId.put(edgeKey, pathId);
                    pathTiles.put(pathId, new ArrayList<>());
                    intersectionPaths.get(edgeKey.startId()).add(pathId);
                    intersectionPaths.get(edgeKey.endId()).add(pathId);
                }
                pathTiles.get(pathId).add(tileId);
            }
        }

        List<PathTopology> paths = new ArrayList<>(edgeToId.size());
        for (Map.Entry<EdgeKey, Integer> entry : edgeToId.entrySet()) {
            EdgeKey edge = entry.getKey();
            int pathId = entry.getValue();
            List<Integer> adjTiles = pathTiles.get(pathId);
            PathType type = (adjTiles.size() == 1) ? PathType.COASTAL : PathType.INLAND;
            paths.add(new PathTopology(pathId, type, edge.startId(), edge.endId(), adjTiles));
        }

        List<IntersectionTopology> intersections = new ArrayList<>(intersectionTiles.size());
        for (int id = 1; id < nextIntersectionId; id++) {
            intersections.add(new IntersectionTopology(
                    id,
                    intersectionTiles.get(id),
                    intersectionPaths.get(id)
            ));
        }
        List<Integer> effectiveHarborSlots = harborSlotPathIds.isEmpty()
                ? getPossibleHarborPathIds(paths)
                : harborSlotPathIds;

        topologies.put(scenario, new ScenarioTopology(scenario.key(), hexTiles, intersections, paths));
        axialCoords.put(scenario, Map.copyOf(tileCoords));
        harborSlots.put(scenario, List.copyOf(effectiveHarborSlots));
        terrainPools.put(scenario, List.copyOf(terrainPool));
        numberTokenPools.put(scenario, List.copyOf(numberTokenPool));
        harborPools.put(scenario, List.copyOf(harborPool));
        expectedPools.put(scenario, ScenarioPools.fromLists(terrainPool, numberTokenPool, harborPool));
    }

    private static List<AxialCoord> hexRows(int[][] rowBounds) {
        List<AxialCoord> coords = new ArrayList<>();
        for (int[] bounds : rowBounds) {
            int r = bounds[0];
            for (int q = bounds[1]; q <= bounds[2]; q++) {
                coords.add(new AxialCoord(q, r));
            }
        }
        coords.sort(Comparator.comparingInt(AxialCoord::r).thenComparingInt(AxialCoord::q));
        return List.copyOf(coords);
    }
}