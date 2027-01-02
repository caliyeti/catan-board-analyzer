// ============================================================================
// TYPE DEFINITIONS (JSDoc)
// ============================================================================

/**
 * @typedef {Object} Point2D
 * @property {number} x
 * @property {number} y
 */

/**
 * @typedef {'FOREST'|'PASTURE'|'FIELDS'|'HILLS'|'MOUNTAINS'|'DESERT'|'SEA'} TerrainType
 */

/**
 * @typedef {'GENERIC'|'WOOD'|'SHEEP'|'WHEAT'|'BRICK'|'ORE'} HarborType
 */

/**
 * @typedef {HarborType|'NONE'|'REMOVE'} HarborBrushValue
 */

/**
 * @typedef {'INLAND'|'COASTAL'|'SEA'|'RIVER'} PathType
 */

/**
 * @typedef {'pointy'|'flat'} BoardOrientation
 */

/**
 * @typedef {'RECOMMENDED_HARBOR_PLACEMENT'} BoardGenerationRestriction
 */

/**
 * @typedef {BoardOrientation|'best-fit'} OrientationOption
 */

/**
 * @callback CssColorReader
 * @param {string} varName
 * @returns {string}
 */

/**
 * @typedef {Object} TerrainStyle
 * @property {string} fill
 * @property {string} text
 * @property {string} label
 */

/**
 * @typedef {Object} HarborStyle
 * @property {string} ratio
 * @property {string} fill
 * @property {string} text
 * @property {string} label
 */

/**
 * @typedef {Object} PathStyle
 * @property {string} stroke
 * @property {string} hover
 * @property {string} selected
 * @property {number} widthFactor
 */

/**
 * @typedef {Object} BoardColors
 * @property {string} terrainDefaultFill
 * @property {string} hexSelectedStroke
 * @property {string} hexLabelText
 * @property {string} tokenChitFill
 * @property {string} tokenChitStroke
 * @property {string} tokenTextNormal
 * @property {string} tokenTextHighProb
 * @property {string} intersectionFill
 * @property {string} intersectionSelectedFill
 * @property {string} intersectionSelectedStroke
 * @property {string} harborStroke
 * @property {string} harborSelectedStroke
 */

/**
 * @typedef {Object} Theme
 * @property {Object.<TerrainType, TerrainStyle>} terrains
 * @property {Object.<HarborType, HarborStyle>} harbors
 * @property {Object.<PathType, PathStyle>} paths
 * @property {BoardColors} board
 */

/**
 * @typedef {Object} HexTile
 * @property {number} id
 * @property {number} q
 * @property {number} r
 * @property {TerrainType|string} terrain
 * @property {number|null} numberToken
 * @property {number} centerX
 * @property {number} centerY
 * @property {number[]} intersectionIds
 */

/**
 * @typedef {Object} Intersection
 * @property {number} id
 * @property {number} x
 * @property {number} y
 * @property {number[]} adjacentHexTileIds
 * @property {number[]} adjacentPathIds
 */

/**
 * @typedef {Object} Harbor
 * @property {number} id
 * @property {number} edgeId
 * @property {HarborType|string} type
 * @property {number[]} intersectionIds
 * @property {Point2D[]} [_screenPoly] - Client-side cached polygon vertices for hit-testing
 * @property {number} [_screenX] - Client-side cached center X for hit-testing
 * @property {number} [_screenY] - Client-side cached center Y for hit-testing
 * @property {number} [_screenR] - Client-side cached bounding radius for hit-testing
 */

/**
 * @typedef {Object} Path
 * @property {number} id
 * @property {PathType|string} type
 * @property {number} startIntersectionId
 * @property {number} endIntersectionId
 * @property {number[]} adjacentHexTileIds
 * @property {Harbor|null} harbor
 */

/**
 * @typedef {Object} ScenarioPools
 * @property {Object.<string, number>} terrains
 * @property {Object.<string, number>} numberTokens
 * @property {Object.<string, number>} harbors
 */

/**
 * @typedef {Object} PoolItemDiff
 * @property {string} key
 * @property {number} actual
 * @property {number} expected
 * @property {number} delta
 */

/**
 * @typedef {Object} PoolDiffSummary
 * @property {boolean} hasExpectedPools
 * @property {boolean} hasMismatches
 * @property {number} totalMismatches
 * @property {Map<string, PoolItemDiff>} terrains
 * @property {Map<string, PoolItemDiff>} tokens
 * @property {Map<string, PoolItemDiff>} harbors
 * @property {PoolItemDiff[]} terrainMismatches
 * @property {PoolItemDiff[]} tokenMismatches
 * @property {PoolItemDiff[]} harborMismatches
 */

/**
 * @typedef {Object} BoardData
 * @property {BoardOrientation|string} orientation
 * @property {string} scenario
 * @property {string} seed
 * @property {number} hexRadius
 * @property {number} [radius]
 * @property {number} canvasWidth
 * @property {number} canvasHeight
 * @property {HexTile[]} hexTiles
 * @property {Intersection[]} intersections
 * @property {Harbor[]} harbors
 * @property {Path[]} paths
 * @property {ScenarioPools} [expectedPools]
 */

/**
 * @typedef {Object} BoardSelection
 * @property {HexTile|null} [hexTile]
 * @property {Path|null} [path]
 * @property {Intersection|null} [intersection]
 * @property {Harbor|null} [harbor]
 */

/**
 * @typedef {Object} HarborPolygon
 * @property {Point2D[]} points
 * @property {Point2D} center
 * @property {Point2D} anchor
 * @property {Point2D} baseCenter
 * @property {number} gap
 * @property {number} midX
 * @property {number} midY
 * @property {number} tx
 * @property {number} ty
 * @property {number} ox
 * @property {number} oy
 * @property {number} baseWidth
 * @property {number} height
 */

/**
 * @typedef {Object} NumberDiscLayout
 * @property {number} chitCenterX
 * @property {number} chitCenterY
 * @property {number} chitRadius
 * @property {number} fontSize
 * @property {number} numberY
 * @property {number} pipCount
 * @property {number} pipRadius
 * @property {number} pipY
 * @property {Point2D[]} pipPoints
 */

/**
 * @typedef {Object} PathEndpoints
 * @property {Intersection} start
 * @property {Intersection} end
 */

/**
 * @typedef {Object} ViewportSize
 * @property {number} width
 * @property {number} height
 */

/**
 * @typedef {Object} SeedParseResult
 * @property {boolean} valid
 * @property {string|null} seed
 * @property {string|null} error
 */

/**
 * @typedef {Object} BoardSnapshot
 * @property {string} scenario
 * @property {string} seed
 * @property {string[]} [boardGenerationRestrictions]
 * @property {Map<number, string>} terrains
 * @property {Map<number, number|null>} tokens
 * @property {Map<number, string>} harbors
 */

/**
 * @typedef {Object} BoardHarborOverride
 * @property {number} id
 * @property {string} type
 */

/**
 * @typedef {Object} BoardOverrides
 * @property {Map<number, string>} terrains
 * @property {Map<number, number|null>} tokens
 * @property {Map<number, BoardHarborOverride>} harbors
 */

/**
 * @typedef {Object} BoardDiffSummary
 * @property {boolean} isModified
 * @property {boolean} hasTerrainChanges
 * @property {boolean} hasTokenChanges
 * @property {boolean} hasHarborChanges
 */

/**
 * @typedef {Object} StatusRenderMeta
 * @property {number} width
 * @property {number} height
 * @property {BoardOrientation|string} orientation
 * @property {OrientationOption|string} selectedOrientation
 */

/**
 * @typedef {Object} ModifyBoardVisibility
 * @property {boolean} openBoard
 * @property {boolean} showTerrain
 * @property {boolean} showToken
 * @property {boolean} showHarbor
 * @property {string} harborTitle
 * @property {boolean} canRemoveHarbor
 * @property {string|null} hint
 */

/**
 * @typedef {Object} DomElements
 * @property {HTMLElement|null} menuToggle
 * @property {HTMLElement|null} sidebar
 * @property {HTMLElement|null} container
 * @property {HTMLCanvasElement|null} canvas
 * @property {CanvasRenderingContext2D|null|undefined} ctx
 * @property {HTMLSelectElement|null} orientationSelect
 * @property {HTMLSelectElement|null} scenarioSelect
 * @property {HTMLInputElement|null} seedInput
 * @property {HTMLButtonElement|null} seedClearBtn
 * @property {HTMLElement|null} seedError
 * @property {HTMLDetailsElement|null} restrictionsSection
 * @property {NodeListOf<HTMLInputElement>} boardGenerationRestrictionCheckboxes
 * @property {HTMLElement|null} activeSeedValue
 * @property {HTMLButtonElement|null} copySeedBtn
 * @property {HTMLButtonElement|null} shuffleBtn
 * @property {HTMLElement|null} selectedHexTileInfo
 * @property {HTMLElement|null} statusText
 * @property {HTMLDetailsElement|null} modifyBoardSection
 * @property {HTMLElement|null} modifiedBadge
 * @property {HTMLElement|null} modifyActions
 * @property {HTMLButtonElement|null} resetBoardBtn
 * @property {HTMLButtonElement|null} restoreTerrainBtn
 * @property {HTMLButtonElement|null} restoreTokensBtn
 * @property {HTMLButtonElement|null} restoreHarborsBtn
 * @property {HTMLElement|null} poolStatus
 * @property {HTMLElement|null} poolStatusLabel
 * @property {HTMLElement|null} poolMismatchCount
 * @property {HTMLElement|null} poolMismatchList
 * @property {HTMLElement|null} modifyBoardHint
 * @property {HTMLDetailsElement|null} modifyTerrainSection
 * @property {HTMLDetailsElement|null} modifyTokenSection
 * @property {HTMLDetailsElement|null} modifyHarborSection
 * @property {HTMLElement|null} modifyHarborSummary
 * @property {HTMLButtonElement|null} removeHarborBtn
 * @property {NodeListOf<HTMLButtonElement>} terrainButtons
 * @property {NodeListOf<HTMLButtonElement>} tokenButtons
 * @property {NodeListOf<HTMLButtonElement>} harborButtons
 */

/**
 * @typedef {Object} BoardState
 * @property {BoardData|null} boardData
 * @property {Map<number, HexTile>} hexTileMap
 * @property {Map<number, Intersection>} intersectionMap
 * @property {Map<number, Path>} pathMap
 * @property {Map<number, Harbor>} harborMap
 * @property {string|null} activeScenario
 * @property {string[]} activeBoardGenerationRestrictions
 * @property {string|null} seed
 * @property {BoardSnapshot|null} baselineSnapshot
 * @property {boolean} isModified
 * @property {StatusRenderMeta|null} statusMeta
 * @property {ViewportSize} cssSize
 * @property {number|null} selectedHexTileId
 * @property {number|null} selectedIntersectionId
 * @property {number|null} selectedPathId
 * @property {number|null} selectedHarborId
 * @property {TerrainType|string|null} brushTerrain
 * @property {string|null} brushToken
 * @property {HarborBrushValue|string|null} brushHarbor
 */
