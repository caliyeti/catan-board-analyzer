package com.caliyeti.catanboardanalyzer.controller;

import com.caliyeti.catanboardanalyzer.model.Board;
import com.caliyeti.catanboardanalyzer.model.BoardGenerationRestriction;
import com.caliyeti.catanboardanalyzer.model.BoardGenerationRestrictions;
import com.caliyeti.catanboardanalyzer.model.SeedResolver;
import com.caliyeti.catanboardanalyzer.service.BoardService;
import java.util.Set;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller that serves generated Catan board layouts under {@code /api}.
 */
@RestController
@RequestMapping("/api")
public class BoardController {

    private static final double MIN_RADIUS = 10.0;
    private static final double MAX_RADIUS = 120.0;
    private static final double MIN_CANVAS_SIZE = 200.0;

    private final BoardService boardService;

    /**
     * Creates a new {@code BoardController} backed by the given {@link BoardService}.
     *
     * @param boardService service responsible for assembling board layouts
     */
    public BoardController(BoardService boardService) {
        this.boardService = boardService;
    }

    /**
     * Generates a Catan board for the requested scenario, orientation, canvas geometry, and optional
     * deterministic seed.
     *
     * <p>Input dimensions are sanitized before generation: {@code hexRadius} is clamped to
     * {@code [10.0, 120.0]} pixels and {@code canvasWidth}/{@code canvasHeight} are floored at
     * {@code 200.0} pixels. Seeds may be numeric {@code Long} strings or arbitrary text up to
     * {@link SeedResolver#MAX_SEED_LENGTH} characters.
     *
     * @param orientation hex orientation ({@code "pointy"} or {@code "flat"})
     * @param scenario scenario identifier key (for example {@code "catan-3-4"} or
     *     {@code "catan-5-6"})
     * @param hexRadius desired hex radius in pixels (clamped to {@code 10.0}–{@code 120.0})
     * @param canvasWidth target canvas width in pixels (minimum {@code 200.0})
     * @param canvasHeight target canvas height in pixels (minimum {@code 200.0})
     * @param seed optional seed string (numeric {@code Long} or arbitrary text up to 128
     *     characters); a random seed is generated when {@code null} or blank
     * @param boardGenerationRestrictions optional set of {@link BoardGenerationRestriction}
     *     constraints (comma-separated or repeated query parameters, for example
     *     {@code boardGenerationRestrictions=RECOMMENDED_HARBOR_PLACEMENT}); omitting or passing an
     *     empty value disables all board generation restrictions
     * @return HTTP {@code 200 OK} response containing the assembled {@link Board}, or HTTP
     *     {@code 400 Bad Request} when {@code seed} exceeds {@link SeedResolver#MAX_SEED_LENGTH}
     */
    @GetMapping("/board")
    public ResponseEntity<Board> getBoard(
            @RequestParam(name = "orientation", defaultValue = "pointy") String orientation,
            @RequestParam(name = "scenario", defaultValue = "catan-3-4") String scenario,
            @RequestParam(name = "hexRadius", defaultValue = "38.0") double hexRadius,
            @RequestParam(name = "canvasWidth", defaultValue = "600.0") double canvasWidth,
            @RequestParam(name = "canvasHeight", defaultValue = "600.0") double canvasHeight,
            @RequestParam(name = "seed", required = false) String seed,
            @RequestParam(name = "boardGenerationRestrictions", required = false)
                    Set<BoardGenerationRestriction> boardGenerationRestrictions) {
        if (seed != null && seed.trim().length() > SeedResolver.MAX_SEED_LENGTH) {
            return ResponseEntity.badRequest().build();
        }
        double clampedRadius = Math.max(MIN_RADIUS, Math.min(MAX_RADIUS, hexRadius));
        double safeWidth = Math.max(MIN_CANVAS_SIZE, canvasWidth);
        double safeHeight = Math.max(MIN_CANVAS_SIZE, canvasHeight);

        Board response = boardService.generateBoard(
                orientation,
                scenario,
                clampedRadius,
                safeWidth,
                safeHeight,
                seed,
                BoardGenerationRestrictions.of(boardGenerationRestrictions)
        );
        return ResponseEntity.ok(response);
    }
}
