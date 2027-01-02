package com.caliyeti.catanboardanalyzer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.caliyeti.catanboardanalyzer.config.WebSeoConfig;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
class StaticBrandingAssetsTest {

  @Autowired private WebApplicationContext webApplicationContext;

  private MockMvc mockMvc;

  @BeforeEach
  void setUp() {
    this.mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext).build();
  }

  @Test
  void faviconIcoReturnsValidIcoPayload() throws Exception {
    MvcResult result =
        mockMvc.perform(get("/favicon.ico")).andExpect(status().isOk()).andReturn();
    byte[] body = result.getResponse().getContentAsByteArray();

    assertTrue(body.length > 22, "favicon.ico should contain ICO header and image data");
    assertEquals(0, body[0], "ICO reserved byte 0");
    assertEquals(0, body[1], "ICO reserved byte 1");
    assertEquals(1, body[2], "ICO type byte (1 = icon)");
    assertEquals(0, body[3], "ICO type high byte");
    assertTrue((body[4] & 0xFF) >= 2, "favicon.ico should bundle multiple icon resolutions");
  }

  @Test
  void faviconSvgReturnsValidSvgMarkup() throws Exception {
    MvcResult result =
        mockMvc.perform(get("/images/favicon.svg")).andExpect(status().isOk()).andReturn();

    String contentType = result.getResponse().getContentType();
    assertTrue(
        contentType != null && contentType.contains("image/svg+xml"),
        "Expected image/svg+xml content type, got: " + contentType);

    String svg = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
    assertTrue(svg.contains("<svg"), "favicon.svg should contain an <svg> root element");
    assertTrue(svg.contains("viewBox=\"0 0 512 512\""), "favicon.svg should declare 512x512 viewBox");
    assertTrue(
        svg.contains("aria-label=\"YetiHex icon\""),
        "favicon.svg should expose YetiHex accessible label");
  }

  @Test
  void rasterPngIconsAndOgPreviewReturnExpectedDimensions() throws Exception {
    assertPngIcon("/images/apple-touch-icon.png", 180, 180);
    assertPngIcon("/images/icon-192.png", 192, 192);
    assertPngIcon("/images/icon-512.png", 512, 512);
    assertPngIcon("/images/og-preview.png", 1200, 630);
  }

  @Test
  void siteWebmanifestReturnsExpectedMetadataAndIcons() throws Exception {
    mockMvc
        .perform(get("/site.webmanifest"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.name").value("YetiHex"))
        .andExpect(jsonPath("$.short_name").value("YetiHex"))
        .andExpect(
            jsonPath("$.description")
                .value("YetiHex is a free, unofficial fan-made board generator for CATAN."))
        .andExpect(jsonPath("$.start_url").value("/"))
        .andExpect(jsonPath("$.display").value("standalone"))
        .andExpect(jsonPath("$.background_color").value("#1e293b"))
        .andExpect(jsonPath("$.theme_color").value("#0f172a"))
        .andExpect(jsonPath("$.icons[0].src").value("images/icon-192.png"))
        .andExpect(jsonPath("$.icons[0].sizes").value("192x192"))
        .andExpect(jsonPath("$.icons[1].src").value("images/icon-512.png"))
        .andExpect(jsonPath("$.icons[1].sizes").value("512x512"));
  }

  @Test
  void robotsTxtAndSitemapXmlExposeExpectedCrawlDirectives() throws Exception {
    String robots =
        mockMvc
            .perform(get("/robots.txt"))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString(StandardCharsets.UTF_8);
    assertTrue(robots.contains("User-agent: *"));
    assertTrue(robots.contains("Disallow: /actuator/"));
    assertTrue(robots.contains("Sitemap: https://hex.caliyeti.com/sitemap.xml"));
    assertFalse(
        robots.contains("Disallow: /api/"),
        "robots.txt must leave /api/board fetchable for search-engine page rendering");

    String sitemap =
        mockMvc
            .perform(get("/sitemap.xml"))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString(StandardCharsets.UTF_8);
    assertTrue(sitemap.contains("<urlset"));
    assertTrue(sitemap.contains("<loc>https://hex.caliyeti.com/</loc>"));
  }

  @Test
  void indexHtmlContainsYetiHexBrandingSeoMetadataAndNonAffiliationFooter() throws Exception {
    MvcResult result =
        mockMvc
            .perform(get("/index.html"))
            .andExpect(status().isOk())
            .andExpect(header().doesNotExist(WebSeoConfig.ROBOTS_TAG_HEADER))
            .andReturn();
    String html = result.getResponse().getContentAsString(StandardCharsets.UTF_8);

    assertTrue(
        html.contains("<title>YetiHex — Fair boards, smarter starts | Hex Board Generator</title>"));
    assertTrue(html.contains("<link rel=\"canonical\" href=\"https://hex.caliyeti.com/\">"));
    assertTrue(
        html.contains(
            "<meta name=\"description\" content=\"YetiHex is a free, unofficial fan-made board generator for CATAN.\">"));
    assertTrue(html.contains("property=\"og:site_name\" content=\"YetiHex\""));
    assertTrue(html.contains("property=\"og:url\" content=\"https://hex.caliyeti.com/\""));
    assertTrue(
        html.contains("property=\"og:image\" content=\"https://hex.caliyeti.com/images/og-preview.png\""));
    assertTrue(html.contains("name=\"twitter:card\" content=\"summary_large_image\""));
    assertTrue(html.contains("application/ld+json"));
    assertTrue(html.contains("\"@type\": \"WebApplication\""));
    assertTrue(
        html.contains(
            "Unofficial fan tool by CaliYeti. Not affiliated with or endorsed by CATAN GmbH. CATAN is a trademark of its owner."));
  }

  @Test
  void apiEndpointsReturnNoindexRobotsHeader() throws Exception {
    mockMvc
        .perform(get("/api/board").param("seed", "42"))
        .andExpect(status().isOk())
        .andExpect(header().string(WebSeoConfig.ROBOTS_TAG_HEADER, WebSeoConfig.NOINDEX_DIRECTIVE));
  }

  private void assertPngIcon(String path, int expectedWidth, int expectedHeight) throws Exception {
    MvcResult result = mockMvc.perform(get(path)).andExpect(status().isOk()).andReturn();
    String contentType = result.getResponse().getContentType();
    assertTrue(
        contentType != null && contentType.contains("image/png"),
        "Expected image/png for " + path + ", got: " + contentType);

    byte[] bytes = result.getResponse().getContentAsByteArray();
    BufferedImage img = ImageIO.read(new ByteArrayInputStream(bytes));
    assertEquals(expectedWidth, img.getWidth(), "Unexpected width for " + path);
    assertEquals(expectedHeight, img.getHeight(), "Unexpected height for " + path);
  }
}
