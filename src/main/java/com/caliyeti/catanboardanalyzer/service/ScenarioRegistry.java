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
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Registry that precomputes and caches static {@link ScenarioTopology} graphs, axial hex
 * coordinates, eligible coastal harbor slots, and official resource/token/harbor pools for every
 * supported {@link Scenario}.
 */
@Component
public class ScenarioRegistry {

    /**
     * Scaled cube-coordinate corner offsets for the canonical hexagon, which uses a pointy-top
     * orientation (matching the official CATAN rulebooks). Corners {@code i = 0..5} are ordered
     * clockwise starting from top-right ({@code -30°}); flat-top rendering in
     * {@link com.caliyeti.catanboardanalyzer.model.ScenarioMapLayout#compute} rotates these same
     * canonical corners {@code +30°} clockwise so topology IDs stay orientation-independent.
     */
    private static final int[][] CORNER_OFFSETS = {
            {  2, -1, -1 }, // i=0: top-right     (-30° pointy-top;   0° flat-top)
            {  1,  1, -2 }, // i=1: bottom-right  (+30° pointy-top; +60° flat-top)
            { -1,  2, -1 }, // i=2: bottom        (+90° pointy-top; +120° flat-top)
            { -2,  1,  1 }, // i=3: bottom-left   (+150° pointy-top; +180° flat-top)
            { -1, -1,  2 }, // i=4: top-left      (+210° pointy-top; +240° flat-top)
            {  1, -2,  1 }  // i=5: top           (+270° pointy-top; +300° flat-top)
    };

    /*
     * Canonical hexagon edge indices (edge i connects corner i -> (i + 1) % 6), named for the
     * canonical pointy-top orientation. In flat-top rendering (+30° clockwise), these same
     * canonical edge indices map to: 0=lower-right, 1=bottom, 2=lower-left, 3=upper-left, 4=top,
     * 5=upper-right.
     */
    private static final int EDGE_E = 0;
    private static final int EDGE_SE = 1;
    private static final int EDGE_SW = 2;
    private static final int EDGE_W = 3;
    private static final int EDGE_NW = 4;
    private static final int EDGE_NE = 5;

    private record CornerKey(int x, int y, int z) {}

    /**
     * Declarative harbor slot addressed on the canonical pointy-top hexagon grid by hex axial
     * coordinate {@code (q, r)} and canonical edge index {@code 0..5} ({@link #EDGE_E}–{@link
     * #EDGE_NE}).
     */
    private record HarborSlotSpec(int q, int r, int edgeIndex) {}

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
    private final Map<Scenario, List<Integer>> recommendedHarborSlots = new EnumMap<>(Scenario.class);
    private final Map<Scenario, List<String>> terrainPools = new EnumMap<>(Scenario.class);
    private final Map<Scenario, List<Integer>> numberTokenPools = new EnumMap<>(Scenario.class);
    private final Map<Scenario, List<HarborType>> harborPools = new EnumMap<>(Scenario.class);
    private final Map<Scenario, ScenarioPools> expectedPools = new EnumMap<>(Scenario.class);

    /**
     * Initializes and caches static topologies, coordinates, official recommended harbor slots,
     * and official pools for {@link Scenario#CATAN_3_4} and {@link Scenario#CATAN_5_6}.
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
                // Official 3-4P harbor slots on the canonical pointy-top hexagon grid (9 slots)
                List.of(
                    new HarborSlotSpec(0, -2, EDGE_NW),
                    new HarborSlotSpec(1, -2, EDGE_NE),
                    new HarborSlotSpec(2, -1, EDGE_NE),
                    new HarborSlotSpec(2, 0, EDGE_E),
                    new HarborSlotSpec(1, 1, EDGE_SE),
                    new HarborSlotSpec(-1, 2, EDGE_SE),
                    new HarborSlotSpec(-2, 2, EDGE_SW),
                    new HarborSlotSpec(-2, 1, EDGE_W),
                    new HarborSlotSpec(-1, -1, EDGE_W)
                ),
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
                // Official 5-6P harbor slots on the canonical pointy-top hexagon grid (11 slots)
                List.of(
                    new HarborSlotSpec(0, -3, EDGE_NW),
                    new HarborSlotSpec(1, -3, EDGE_NE),
                    new HarborSlotSpec(2, -2, EDGE_NE),
                    new HarborSlotSpec(2, 0, EDGE_E),
                    new HarborSlotSpec(1, 1, EDGE_SE),
                    new HarborSlotSpec(-1, 3, EDGE_E),
                    new HarborSlotSpec(-2, 3, EDGE_SE),
                    new HarborSlotSpec(-3, 3, EDGE_SW),
                    new HarborSlotSpec(-3, 2, EDGE_W),
                    new HarborSlotSpec(-3, 0, EDGE_SW),
                    new HarborSlotSpec(-2, -1, EDGE_W)
                ),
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
     * Returns the list of coastal path IDs eligible for unconstrained harbor placement in the given
     * scenario.
     *
     * @param scenario target scenario
     * @return immutable list of eligible coastal path IDs, or {@code null} if unregistered
     */
    public List<Integer> getHarborSlotPathIds(Scenario scenario) {
        return harborSlots.get(scenario);
    }

    /**
     * Returns the list of official evenly spaced coastal path IDs used when recommended harbor
     * placement is enabled for the given scenario.
     *
     * @param scenario target scenario
     * @return immutable list of recommended coastal path IDs, or {@code null} if unregistered
     */
    public List<Integer> getRecommendedHarborSlotPathIds(Scenario scenario) {
        return recommendedHarborSlots.get(scenario);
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
            List<HarborSlotSpec> recommendedHarborSpecs,
            List<String> terrainPool,
            List<Integer> numberTokenPool,
            List<HarborType> harborPool
    ) {
        Map<CornerKey, Integer> cornerToId = new LinkedHashMap<>();
        Map<Integer, List<Integer>> intersectionTiles = new LinkedHashMap<>();
        Map<Integer, List<Integer>> intersectionPaths = new LinkedHashMap<>();
        Map<EdgeKey, Integer> edgeToId = new LinkedHashMap<>();
        Map<Integer, List<Integer>> pathTiles = new LinkedHashMap<>();
        Map<AxialCoord, List<Integer>> coordToEdgePathIds = new LinkedHashMap<>();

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

            // Build the 6 canonical pointy-top corners (i=0..5) and edges (i -> (i+1) % 6)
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

            List<Integer> tileEdgePathIds = new ArrayList<>(6);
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
                tileEdgePathIds.add(pathId);
            }
            coordToEdgePathIds.put(coord, tileEdgePathIds);
        }

        List<PathTopology> paths = new ArrayList<>(edgeToId.size());
        Map<Integer, PathTopology> pathById = new LinkedHashMap<>(edgeToId.size());
        for (Map.Entry<EdgeKey, Integer> entry : edgeToId.entrySet()) {
            EdgeKey edge = entry.getKey();
            int pathId = entry.getValue();
            List<Integer> adjTiles = pathTiles.get(pathId);
            PathType type = (adjTiles.size() == 1) ? PathType.COASTAL : PathType.INLAND;
            PathTopology path = new PathTopology(pathId, type, edge.startId(), edge.endId(), adjTiles);
            paths.add(path);
            pathById.put(pathId, path);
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
        List<Integer> resolvedRecommendedSlots = resolveRecommendedHarborSlots(
                scenario,
                recommendedHarborSpecs,
                coordToEdgePathIds,
                pathById,
                harborPool.size()
        );

        topologies.put(scenario, new ScenarioTopology(scenario.key(), hexTiles, intersections, paths));
        axialCoords.put(scenario, Map.copyOf(tileCoords));
        harborSlots.put(scenario, List.copyOf(effectiveHarborSlots));
        recommendedHarborSlots.put(scenario, List.copyOf(resolvedRecommendedSlots));
        terrainPools.put(scenario, List.copyOf(terrainPool));
        numberTokenPools.put(scenario, List.copyOf(numberTokenPool));
        harborPools.put(scenario, List.copyOf(harborPool));
        expectedPools.put(scenario, ScenarioPools.fromLists(terrainPool, numberTokenPool, harborPool));
    }

    private List<Integer> resolveRecommendedHarborSlots(
            Scenario scenario,
            List<HarborSlotSpec> specs,
            Map<AxialCoord, List<Integer>> coordToEdgePathIds,
            Map<Integer, PathTopology> pathById,
            int requiredHarborCount
    ) {
        if (specs.size() < requiredHarborCount) {
            throw new IllegalStateException(
                    "Scenario " + scenario.key() + " defines only " + specs.size()
                            + " recommended harbor slots for " + requiredHarborCount + " harbors");
        }

        List<Integer> resolvedIds = new ArrayList<>(specs.size());
        Set<Integer> seenPathIds = new HashSet<>();
        Set<Integer> usedIntersections = new HashSet<>();

        for (HarborSlotSpec spec : specs) {
            List<Integer> edgePathIds = coordToEdgePathIds.get(new AxialCoord(spec.q(), spec.r()));
            if (edgePathIds == null || spec.edgeIndex() < 0 || spec.edgeIndex() >= edgePathIds.size()) {
                throw new IllegalStateException(
                        "Invalid recommended harbor slot " + spec + " for scenario " + scenario.key());
            }
            int pathId = edgePathIds.get(spec.edgeIndex());
            PathTopology path = pathById.get(pathId);
            if (path == null || path.type() != PathType.COASTAL) {
                throw new IllegalStateException(
                        "Recommended harbor slot " + spec + " (path #" + pathId
                                + ") is not COASTAL in scenario " + scenario.key());
            }
            if (!seenPathIds.add(pathId)) {
                throw new IllegalStateException(
                        "Duplicate recommended harbor slot path #" + pathId
                                + " in scenario " + scenario.key());
            }
            if (!usedIntersections.add(path.startIntersectionId())
                    || !usedIntersections.add(path.endIntersectionId())) {
                throw new IllegalStateException(
                        "Recommended harbor slot " + spec + " (path #" + pathId
                                + ") shares an intersection with another recommended harbor in scenario "
                                + scenario.key());
            }
            resolvedIds.add(pathId);
        }

        return resolvedIds;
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