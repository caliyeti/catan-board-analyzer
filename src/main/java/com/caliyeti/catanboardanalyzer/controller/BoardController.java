package com.caliyeti.catanboardanalyzer.controller;

import com.caliyeti.catanboardanalyzer.model.Board;
import com.caliyeti.catanboardanalyzer.service.BoardService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Random;

@RestController
@RequestMapping("/api")
public class BoardController {

    private static final double MIN_RADIUS = 10.0;
    private static final double MAX_RADIUS = 120.0;
    private static final double MIN_CANVAS_SIZE = 200.0;

    private final BoardService boardService;

    public BoardController(BoardService boardService) {
        this.boardService = boardService;
    }

@GetMapping("/board")
public ResponseEntity<Board> getBoard(
        @RequestParam(name = "orientation", defaultValue = "pointy") String orientation,
        @RequestParam(name = "scenario", defaultValue = "catan-3-4") String scenario,
        @RequestParam(name = "hexRadius", defaultValue = "38.0") double hexRadius,
        @RequestParam(name = "canvasWidth", defaultValue = "600.0") double canvasWidth,
        @RequestParam(name = "canvasHeight", defaultValue = "600.0") double canvasHeight,
        @RequestParam(name = "seed", required = false) Long seed)
    {
        long effectiveSeed = (seed != null) ? seed : new Random().nextLong();
        double clampedRadius = Math.max(MIN_RADIUS, Math.min(MAX_RADIUS, hexRadius));
        double safeWidth = Math.max(MIN_CANVAS_SIZE, canvasWidth);
        double safeHeight = Math.max(MIN_CANVAS_SIZE, canvasHeight);

        Board response = boardService.generateBoard(
                orientation,
                scenario,
                clampedRadius,
                safeWidth,
                safeHeight,
                effectiveSeed
        );
        return ResponseEntity.ok(response);
    }
}
