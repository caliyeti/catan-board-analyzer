package com.caliyeti.catanboardanalyzer.ui;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

/**
 * Shared base class for Playwright for Java (JUnit 5) frontend tests.
 *
 * <p>Launches a single headless Chromium instance per test class while isolating each test method
 * in its own {@link BrowserContext} and {@link Page}.
 */
@Tag("ui")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
abstract class AbstractPlaywrightUiTest {

  protected static final int DESKTOP_WIDTH = 1280;
  protected static final int DESKTOP_HEIGHT = 800;

  private static Playwright playwright;
  private static Browser browser;

  @LocalServerPort protected int port;

  protected BrowserContext context;
  protected Page page;
  protected List<String> pageErrors;

  @BeforeAll
  static void launchBrowser() {
    playwright = Playwright.create();
    browser = playwright.chromium().launch(new BrowserType.LaunchOptions().setHeadless(true));
  }

  @AfterAll
  static void closeBrowser() {
    if (browser != null) {
      browser.close();
      browser = null;
    }
    if (playwright != null) {
      playwright.close();
      playwright = null;
    }
  }

  @BeforeEach
  void createPage() {
    pageErrors = new ArrayList<>();
    context =
        browser.newContext(
            new Browser.NewContextOptions().setViewportSize(DESKTOP_WIDTH, DESKTOP_HEIGHT));
    page = context.newPage();
    page.onPageError(pageErrors::add);
  }

  @AfterEach
  void closePage() {
    try {
      assertTrue(
          pageErrors.isEmpty(),
          () -> "Unexpected uncaught browser page errors: " + String.join("; ", pageErrors));
    } finally {
      if (context != null) {
        context.close();
        context = null;
      }
      page = null;
    }
  }

  protected String baseUrl() {
    return "http://localhost:" + port;
  }

  protected void openApp() {
    page.navigate(baseUrl());
    waitForBoardReady();
  }

  protected void openAppWithViewport(int width, int height) {
    page.setViewportSize(width, height);
    page.navigate(baseUrl());
    waitForBoardReady();
  }

  protected void waitForBoardReady() {
    page.waitForFunction(
        "() => {"
            + " const status = document.getElementById('status-text')?.textContent || '';"
            + " return status.includes('Seed:') && status.includes('HexTiles');"
            + "}");
  }
}
