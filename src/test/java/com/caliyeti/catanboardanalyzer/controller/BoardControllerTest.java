package com.caliyeti.catanboardanalyzer.controller;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.caliyeti.catanboardanalyzer.config.WebSeoConfig;

import com.caliyeti.catanboardanalyzer.model.Board;
import com.caliyeti.catanboardanalyzer.model.Harbor;
import com.caliyeti.catanboardanalyzer.model.Scenario;
import com.caliyeti.catanboardanalyzer.model.SeedResolver;
import com.caliyeti.catanboardanalyzer.service.ScenarioRegistry;
import jakarta.servlet.ServletException;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
class BoardControllerTest {

  @Autowired private WebApplicationContext webApplicationContext;
  @Autowired private ScenarioRegistry scenarioRegistry;
  @Autowired private ObjectMapper objectMapper;

  private MockMvc mockMvc;

  @BeforeEach
  void setUp() {
    this.mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
  }

  @Test
  void getBoardUsesDefaultsAndReturnsValidCatan34Board() throws Exception {
    mockMvc
        .perform(get("/api/board"))
        .andExpect(status().isOk())
        .andExpect(header().string(WebSeoConfig.ROBOTS_TAG_HEADER, WebSeoConfig.NOINDEX_DIRECTIVE))
        .andExpect(jsonPath("$.orientation").value("pointy"))
        .andExpect(jsonPath("$.scenario").value("catan-3-4"))
        .andExpect(jsonPath("$.hexRadius").value(38.0))
        .andExpect(jsonPath("$.canvasWidth").value(600.0))
        .andExpect(jsonPath("$.canvasHeight").value(600.0))
        .andExpect(jsonPath("$.hexTiles", hasSize(19)))
        .andExpect(jsonPath("$.intersections", hasSize(54)))
        .andExpect(jsonPath("$.paths", hasSize(72)))
        .andExpect(jsonPath("$.harbors", hasSize(9)))
        .andExpect(jsonPath("$.expectedPools.terrains.FOREST").value(4))
        .andExpect(jsonPath("$.expectedPools.terrains.DESERT").value(1))
        .andExpect(jsonPath("$.expectedPools.numberTokens.6").value(2))
        .andExpect(jsonPath("$.expectedPools.numberTokens.12").value(1))
        .andExpect(jsonPath("$.expectedPools.harbors.GENERIC").value(4))
        .andExpect(jsonPath("$.expectedPools.harbors.WOOD").value(1));
  }

  @Test
  void getBoardSupportsFlatCatan56AndDeterministicSeed() throws Exception {
    String firstResponse =
        mockMvc
            .perform(
                get("/api/board")
                    .param("orientation", "flat")
                    .param("scenario", "catan-5-6")
                    .param("seed", "777"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.orientation").value("flat"))
            .andExpect(jsonPath("$.scenario").value("catan-5-6"))
            .andExpect(jsonPath("$.seed").value("777"))
            .andExpect(jsonPath("$.hexTiles", hasSize(30)))
            .andExpect(jsonPath("$.intersections", hasSize(80)))
            .andExpect(jsonPath("$.paths", hasSize(109)))
            .andExpect(jsonPath("$.harbors", hasSize(11)))
            .andExpect(jsonPath("$.expectedPools.terrains.FOREST").value(6))
            .andExpect(jsonPath("$.expectedPools.terrains.DESERT").value(2))
            .andExpect(jsonPath("$.expectedPools.numberTokens.6").value(3))
            .andExpect(jsonPath("$.expectedPools.numberTokens.12").value(2))
            .andExpect(jsonPath("$.expectedPools.harbors.GENERIC").value(5))
            .andExpect(jsonPath("$.expectedPools.harbors.SHEEP").value(2))
            .andReturn()
            .getResponse()
            .getContentAsString();

    String secondResponse =
        mockMvc
            .perform(
                get("/api/board")
                    .param("orientation", "flat")
                    .param("scenario", "catan-5-6")
                    .param("seed", "777"))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();

    assertEquals(firstResponse, secondResponse);
  }

  @Test
  void getBoardClampsRadiusAndCanvasDimensions() throws Exception {
    mockMvc
        .perform(
            get("/api/board")
                .param("hexRadius", "2.5")
                .param("canvasWidth", "50.0")
                .param("canvasHeight", "25.0")
                .param("seed", "1"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.hexRadius").value(10.0))
        .andExpect(jsonPath("$.canvasWidth").value(200.0))
        .andExpect(jsonPath("$.canvasHeight").value(200.0));

    mockMvc
        .perform(get("/api/board").param("hexRadius", "500.0").param("seed", "1"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.hexRadius").value(120.0));
  }

  @Test
  void getBoardRejectsUnsupportedScenario() {
    ServletException thrown =
        assertThrows(
            ServletException.class,
            () -> mockMvc.perform(get("/api/board").param("scenario", "invalid-scenario")));
    assertInstanceOf(IllegalArgumentException.class, thrown.getCause());
  }

  @Test
  void getBoardSupportsNumericBoundaryAndNamedStringSeedsAndRejectsOverlongSeed() throws Exception {
    mockMvc
        .perform(get("/api/board").param("seed", "-42"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.seed").value("-42"));

    mockMvc
        .perform(get("/api/board").param("seed", String.valueOf(Long.MAX_VALUE)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.seed").value(String.valueOf(Long.MAX_VALUE)));

    mockMvc
        .perform(get("/api/board").param("seed", String.valueOf(Long.MIN_VALUE)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.seed").value(String.valueOf(Long.MIN_VALUE)));

    String firstNamed =
        mockMvc
            .perform(get("/api/board").param("seed", "Catan Night #1!"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.seed").value("Catan Night #1!"))
            .andReturn()
            .getResponse()
            .getContentAsString();

    String secondNamed =
        mockMvc
            .perform(get("/api/board").param("seed", "  Catan Night #1!  "))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.seed").value("Catan Night #1!"))
            .andReturn()
            .getResponse()
            .getContentAsString();

    assertEquals(firstNamed, secondNamed);

    String overlongSeed = "x".repeat(SeedResolver.MAX_SEED_LENGTH + 1);
    mockMvc
        .perform(get("/api/board").param("seed", overlongSeed))
        .andExpect(status().isBadRequest())
        .andExpect(header().string(WebSeoConfig.ROBOTS_TAG_HEADER, WebSeoConfig.NOINDEX_DIRECTIVE));
  }

  @Test
  void getBoardSupportsBoardGenerationRestrictionsParamEmptyDefaultAndRejectsUnknown()
      throws Exception {
    for (Scenario scenario : Scenario.values()) {
      String recommendedJson =
          mockMvc
              .perform(
                  get("/api/board")
                      .param("scenario", scenario.key())
                      .param("seed", "42")
                      .param("boardGenerationRestrictions", "RECOMMENDED_HARBOR_PLACEMENT"))
              .andExpect(status().isOk())
              .andReturn()
              .getResponse()
              .getContentAsString();

      String repeatRecommendedJson =
          mockMvc
              .perform(
                  get("/api/board")
                      .param("scenario", scenario.key())
                      .param("seed", "42")
                      .param("boardGenerationRestrictions", "RECOMMENDED_HARBOR_PLACEMENT"))
              .andExpect(status().isOk())
              .andReturn()
              .getResponse()
              .getContentAsString();
      assertEquals(recommendedJson, repeatRecommendedJson);

      Board recommendedBoard = objectMapper.readValue(recommendedJson, Board.class);
      Set<Integer> expectedSlots =
          Set.copyOf(scenarioRegistry.getRecommendedHarborSlotPathIds(scenario));
      Set<Integer> actualSlots =
          recommendedBoard.harbors().stream().map(Harbor::edgeId).collect(Collectors.toSet());
      assertEquals(expectedSlots, actualSlots);

      Set<Integer> endpoints = new HashSet<>();
      for (Harbor harbor : recommendedBoard.harbors()) {
        for (int intersectionId : harbor.intersectionIds()) {
          assertTrue(
              endpoints.add(intersectionId),
              "Recommended harbors must not share intersection " + intersectionId);
        }
      }
    }

    String defaultJson =
        mockMvc
            .perform(get("/api/board").param("scenario", "catan-3-4").param("seed", "42"))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();

    String emptyRestrictionsJson =
        mockMvc
            .perform(
                get("/api/board")
                    .param("scenario", "catan-3-4")
                    .param("seed", "42")
                    .param("boardGenerationRestrictions", ""))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();

    assertEquals(defaultJson, emptyRestrictionsJson);

    mockMvc
        .perform(
            get("/api/board")
                .param("scenario", "catan-3-4")
                .param("seed", "42")
                .param("boardGenerationRestrictions", "UNKNOWN_RESTRICTION"))
        .andExpect(status().isBadRequest());
  }
}
