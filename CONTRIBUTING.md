# Contributing & Developer Guide

This repository enforces consistent branch naming, commit message prefixes, Pull Request titles, and cryptographic commit signing across all Pull Requests targeting `main`. It also documents the tech stack, project structure, API overview, local development profiles, debugging workflows, offline reports, and CI/CD checks.

## 1. Branch Naming Convention

All feature and fix branches must follow the `<label>/<issue>` or `<label>/<issue>-<slug>` format:

```text
<label>/<issue>[-<short-description>]
```

* **`<label>`**: Must be one of the allowed prefixes listed below.
* **`<issue>`**: Numeric GitHub issue ID (e.g., `12`).
* **`<slug>`** *(optional)*: Lowercase, hyphen-separated summary (e.g., `harbor-ui`).

### Allowed Labels

| Label | Purpose | Branch Example |
| :--- | :--- | :--- |
| **`feat`** | New feature or enhancement | `feat/12` or `feat/12-harbor-ui` |
| **`fix`** | Bug fix | `fix/8-hex-radius-clamp` |
| **`docs`** | Documentation updates (`README.md`, comments) | `docs/3-api-endpoints` |
| **`style`** | Formatting, CSS, or whitespace changes (no logic change) | `style/15-sidebar-layout` |
| **`refactor`** | Code restructuring without behavior changes | `refactor/6-scenario-model` |
| **`test`** | Adding or updating unit/integration tests | `test/9-board-service` |
| **`chore`** | Maintenance, dependencies, or tooling | `chore/1-setup-git-hooks` |
| **`ci`** | GitHub Actions workflows or build scripts | `ci/4-gradle-build` |

---

## 2. Commit Message Format

Every commit message must start with the **exact same label** as the active branch, followed by an optional `(scope)` and a colon:

```text
<label>: <description>
<label>(<scope>): <description>
```

### Examples

* **Branch:** `feat/12-harbor-ui`
  * ✅ `feat: add coastal harbor placement`
  * ✅ `feat(canvas): highlight selected intersection`
  * ❌ `fix: adjust harbor spacing` *(rejected: commit label `fix` does not match branch label `feat`)*
  * ❌ `add harbor placement` *(rejected: missing label prefix)*

---

## 3. Pull Request Title Format

Pull Request titles must also start with the **exact same label** as the source branch (and optionally include an issue reference or scope). This keeps `main` history clean, especially when using **Squash and merge** (which uses the PR title as the resulting commit message on `main`):

```text
<label>: <description>
<label>(<scope>): <description> (#<issue>)
```

### Examples

* **Branch:** `feat/12-harbor-ui`
  * ✅ `feat: add coastal harbor placement`
  * ✅ `feat(canvas): add coastal harbor placement (#12)`
  * ❌ `Update harbor UI` *(rejected: missing `<label>: ` prefix)*
  * ❌ `fix: add coastal harbor placement` *(rejected: PR label `fix` does not match branch label `feat`)*

---

## 4. Signed Commits & Branch Protection

* **Signed Commits Required:** All commits merged into `main` must carry a valid **Verified** SSH or GPG signature (`git config --global commit.gpgsign true`).
* **Pull Requests Only:** Direct pushes to `main` are blocked. Open a Pull Request from your `<label>/<issue>` branch and ensure all required status checks pass before merging.

---

## 5. Architecture, Project Structure & API Overview

### Tech Stack

* **Backend:** Java 25, Spring Boot 4.2.1 (Spring Web MVC, Thymeleaf, Actuator, DevTools)
* **Build Tool:** Gradle (via included Gradle Wrapper)
* **Frontend:** Vanilla JavaScript (annotated with JSDoc `@typedef` definitions), HTML5 `<canvas>`, CSS Custom Properties (`colors.css`)
* **API Documentation:** Springdoc OpenAPI & Swagger UI (enabled in `dev` profile)
* **Packaging & Hosting:** Docker (multi-stage Eclipse Temurin 25 Alpine), Google Artifact Registry, Google Cloud Run, GitHub Actions CI/CD

### Project Structure

```text
catan-board-analyzer/
├── .github/
│   ├── dependabot.yml            # Weekly Gradle, Docker & GitHub Actions dependency updates
│   └── workflows/
│       ├── codeql.yml            # CodeQL security scanning (Java & JavaScript)
│       └── deploy.yml            # CI artifact publishing & Google Cloud Run deployment
├── gradle/
│   └── reports.gradle            # Pure-Gradle offline reports (allReports, javadoc, openApiReport, jsdocReport, todoReport)
├── src/
│   ├── main/
│   │   ├── java/com/caliyeti/catanboardanalyzer/
│   │   │   ├── controller/       # REST endpoints (BoardController: GET /api/board)
│   │   │   ├── model/            # Board, HexTile, Intersection, Path, Harbor, Terrain, Scenario records/enums
│   │   │   └── service/          # ScenarioRegistry & BoardService (topology, layout, seeded shuffling)
│   │   └── resources/
│   │       ├── application.yaml
│   │       ├── application-dev.yaml
│   │       ├── application-prod.yaml
│   │       └── static/
│   │           ├── index.html
│   │           ├── css/
│   │           │   ├── colors.css  # Single source of truth for UI & canvas colors
│   │           │   └── style.css   # Layout & component styles consuming colors.css tokens
│   │           └── js/
│   │               ├── types.js          # Shared JSDoc @typedef & @callback definitions mirroring backend DTOs
│   │               ├── theme.js          # colors.css custom-property reader & theme token builders
│   │               ├── board-state.js    # Board state, ID lookup maps & selection getters/mutators
│   │               ├── geometry.js       # Pure math & foreground-first hit-testing helpers
│   │               ├── board-renderer.js # HTML5 <canvas> renderer (hexes, paths, intersections, harbors)
│   │               ├── ui.js             # DOM bindings, sidebar drawer, palette controls & inspector text
│   │               ├── api.js            # GET /api/board fetching & debounced request lifecycle
│   │               └── app.js            # Native ES module entry point wiring listeners & ResizeObserver
│   └── test/
│       └── java/com/caliyeti/catanboardanalyzer/
│           ├── controller/       # MockMvc tests for BoardController
│           ├── model/            # Unit tests for records, layouts, pools, scenarios
│           ├── service/          # Unit tests for ScenarioRegistry & BoardService
│           ├── ui/               # Playwright for Java (JUnit 5, @Tag("ui")) JS helper & UI tests
│           └── CatanBoardAnalyzerApplicationTests.java  # Spring context & profile security tests
├── Dockerfile                    # Multi-stage JDK 25 -> Alpine JRE 25 production container
├── .dockerignore
├── build.gradle
└── build/                        # Generated by Gradle (gitignored)
    ├── docs/                     # Raw OpenAPI JSON spec (`./gradlew generateOpenApiDocs`)
    ├── libs/                     # Runnable Spring Boot fat JAR (`app.jar` via `./gradlew bootJar`)
    ├── reports/                  # Consolidated reports dashboard (`index.html`) + tests, javadoc, openapi, jsdoc, todo, profile
    └── test-results/             # JUnit XML test results (`./gradlew test`)
```

### API Overview

#### `GET /api/board`

Generates a board layout with deduplicated hex tiles, intersections, paths, and harbors.

| Query Parameter | Default | Description |
| :--- | :--- | :--- |
| `orientation` | `pointy` | Hex orientation (`pointy` or `flat`) |
| `scenario` | `catan-3-4` | Scenario key (`catan-3-4` or `catan-5-6`) |
| `hexRadius` | `38.0` | Hex radius in pixels (clamped to `10.0`–`120.0`) |
| `canvasWidth` | `600.0` | Target canvas width in pixels (minimum `200.0`) |
| `canvasHeight` | `600.0` | Target canvas height in pixels (minimum `200.0`) |
| `seed` | *(random)* | Optional numeric seed for deterministic board generation |

#### `GET /actuator/health`

Returns application health status (`{"status":"UP"}`) for container and Cloud Run liveness/readiness probes. All other Spring Boot Actuator endpoints remain disabled.

---

## 6. Local Development & Spring Profiles

> **Note:** On Windows (PowerShell / CMD), replace `./gradlew` with `.\gradlew.bat`.

### Spring Profiles

This project uses environment-specific YAML configuration files under `src/main/resources/`:

* **`application.yaml`:** Shared base configuration. Binds to `${PORT:8080}` with graceful shutdown, exposes only `/actuator/health` (with liveness/readiness probes), and keeps Swagger UI and OpenAPI endpoints **disabled by default**.
* **`application-dev.yaml`:** Local development overrides:
  * Enables **Swagger UI** and **OpenAPI docs**.
  * Serves static assets directly from `file:src/main/resources/static/` with `no-store` cache control and disables **Thymeleaf template caching** so HTML, CSS, and JS edits appear immediately on browser refresh.
  * Disables automatic **DevTools full context restarts** in favor of fast IDE JVM Hot Code Replace (HCR) for Java changes.
* **`application-prod.yaml`:** Production environment settings:
  * Sets `server.request.header.forwarded.strategy: framework` for reverse-proxy / custom domain HTTPS headers.
  * Explicitly locks down API documentation, ensuring documentation endpoints stay disabled even if base defaults change.
  * Enables Thymeleaf template caching and disables `no-store` static asset headers for optimal runtime performance.

### Running in Dev, Debug, Prod & Packaged JAR Modes

* **Dev Profile (Swagger UI + Instant Static Reload):**
  ```bash
  ./gradlew bootRun --args='--spring.profiles.active=dev'
  ```
  *(IntelliJ IDEA users can also launch the included `Dev-CatanBoardAnalyzerApplication` run configuration in Debug mode for JVM Hot Code Replace.)*

* **Debug Mode (`--debug-jvm`):**
  ```bash
  ./gradlew bootRun --debug-jvm
  ```

* **Prod Profile:**
  ```bash
  ./gradlew bootRun --args='--spring.profiles.active=prod'
  ```

* **Packaged JAR (`build/libs/app.jar`):**
  ```bash
  ./gradlew bootJar
  java -jar build/libs/app.jar --spring.profiles.active=prod
  ```

### Running Locally with Docker (Dev, Detached & Custom Ports)

Make sure **Docker Desktop** (Windows/macOS) or the **Docker Engine** (Linux) is running:

1. **Build the image:**
   ```bash
   docker build -t catan-board-analyzer:local .
   ```

2. **Run the container** *(defaults to `SPRING_PROFILES_ACTIVE=prod` on port `8080`)*:
   * **Foreground (`Ctrl+C` to stop):**
     ```bash
     docker run --rm --name catan-board-analyzer -p 8080:8080 catan-board-analyzer:local
     ```
   * **Detached (background):**
     ```bash
     docker run -d --rm --name catan-board-analyzer -p 8080:8080 catan-board-analyzer:local
     ```
   * **With `dev` profile *(enables Swagger UI)* or custom host port (e.g. `8081`):**
     ```bash
     docker run --rm --name catan-board-analyzer -p 8081:8080 -e SPRING_PROFILES_ACTIVE=dev catan-board-analyzer:local
     ```

3. **Verify & manage:**
   * **App UI:** `http://localhost:8080`
   * **Health check:** `http://localhost:8080/actuator/health` *(returns `{"status":"UP"}`)*
   * **View logs (detached mode):** `docker logs -f catan-board-analyzer`
   * **Stop container (detached mode):** `docker stop catan-board-analyzer`

### Code Formatting (`google-java-format` in IntelliJ IDEA)

Java source files follow the **Google Java Style** using **[google-java-format](https://github.com/google/google-java-format)**. Shared per-project IntelliJ code-style settings (2-space indentation, 4-space continuation indent, 100-character line limit) are already checked in under `.idea/codeStyles/`.

To apply exact `google-java-format` formatting in IntelliJ IDEA:

1. **Install the plugin:** Open **Settings / Preferences → Plugins → Marketplace**, install **`google-java-format`**, and restart IntelliJ IDEA.
2. **Enable for this project:** Go to **Settings / Preferences → google-java-format Settings**, check **Enable google-java-format**, and keep **Default Google Java style** selected.
3. **Configure IntelliJ VM options *(if prompted on JDK 16+ runtimes)*:** Open **Help → Edit Custom VM Options...**, add the `jdk.compiler` exports required by the [google-java-format IntelliJ setup](https://github.com/google/google-java-format#intellij-jre-config), and restart IntelliJ IDEA:
   ```text
   --add-exports=jdk.compiler/com.sun.tools.javac.api=ALL-UNNAMED
   --add-exports=jdk.compiler/com.sun.tools.javac.code=ALL-UNNAMED
   --add-exports=jdk.compiler/com.sun.tools.javac.file=ALL-UNNAMED
   --add-exports=jdk.compiler/com.sun.tools.javac.parser=ALL-UNNAMED
   --add-exports=jdk.compiler/com.sun.tools.javac.tree=ALL-UNNAMED
   --add-exports=jdk.compiler/com.sun.tools.javac.util=ALL-UNNAMED
   ```
4. **Apply formatting to the project:**
   * **Single file or selection:** Press `Ctrl+Alt+L` (Windows/Linux) or `Cmd+Option+L` (macOS), or use **Code → Reformat Code** *(the plugin automatically replaces IntelliJ's Java formatter and import optimizer)*.
   * **Entire Java source tree:** Right-click `src/` in the Project tool window → **Reformat Code** (`Ctrl+Alt+L` / `Cmd+Option+L`).
   * **Format automatically on save *(recommended)*:** Enable **Settings / Preferences → Tools → Actions on Save → Reformat code** and **Optimize imports**.

### IntelliJ IDEA Run Configurations

Shared run configurations are included under `.idea/runConfigurations/`:

| Configuration | Runner | Best Used For |
| :--- | :--- | :--- |
| **`Dev-CatanBoardAnalyzerApplication`** | Spring Boot *(IntelliJ Ultimate)* | Fastest day-to-day local dev with `dev` profile and automatic **JVM Hot Code Replace** on frame deactivation (`UpdateClassesAndResources`) |
| **`Gradle - Dev (Debug)`** | Gradle *(Community & Ultimate)* | Runs `./gradlew bootRun --args='--spring.profiles.active=dev'` with full Gradle task/classpath parity (click **Debug** to attach the JVM debugger) |
| **`Gradle - allReports`** | Gradle | Runs `./gradlew allReports` to execute tests and regenerate `build/reports/index.html` |
| **`Docker - Dev (Debug)`** | Docker (`Dockerfile`) | Builds and runs the container with `SPRING_PROFILES_ACTIVE=dev`, exposing port `8080` (app + Swagger UI) and port `5005` (JDWP remote debug) |
| **`Docker - Attach Debugger (5005)`** | Remote JVM Debug | Attaches IntelliJ's debugger to the running `Docker - Dev (Debug)` container on `localhost:5005` |

---

## 7. Reports & API Documentation

Run all tests and generate every offline HTML/Markdown report plus a unified dashboard in one command *(pure Gradle—no Node.js required)*:

```bash
./gradlew allReports
```

Open `build/reports/index.html` in any browser to access all generated reports from one dashboard. *(Add `--profile` to also include a Gradle build timing profile.)*

### Quick Reference

| Report | Command | Output Location / URL |
| :--- | :--- | :--- |
| **Unified Reports Dashboard (HTML)** | `./gradlew allReports` | `build/reports/index.html` |
| **Test Report (HTML)** | `./gradlew test` | `build/reports/tests/test/index.html` |
| **Test Results (JUnit XML)** | `./gradlew test` | `build/test-results/test/TEST-*.xml` |
| **Install Playwright Chromium** | `./gradlew installPlaywrightChromium` | Local Playwright browser cache (one-time per version) |
| **Frontend UI Test Report (HTML)** | `./gradlew uiTest` | `build/reports/tests/uiTest/index.html` |
| **Frontend UI Test Results (XML)** | `./gradlew uiTest` | `build/test-results/uiTest/TEST-*.xml` |
| **Project TODO / FIXME Report (HTML & MD)** | `./gradlew todoReport` | `build/reports/todo/index.html` & `todo-report.md` |
| **Javadoc API Report (HTML)** | `./gradlew javadoc` | `build/reports/javadoc/index.html` |
| **JSDoc API Report (HTML)** | `./gradlew jsdocReport` | `build/reports/jsdoc/index.html` |
| **OpenAPI Report (Offline HTML)** | `./gradlew openApiReport` | `build/reports/openapi/index.html` |
| **Static OpenAPI / Swagger JSON** | `./gradlew generateOpenApiDocs` | `build/docs/openapi.json` |
| **JS Syntax Check *(optional, requires Node.js)*** | `for f in src/main/resources/static/js/*.js; do node --check "$f"; done` | Exit code `0` (printed to terminal on error) |
| **Live Swagger UI** | `./gradlew bootRun --args='--spring.profiles.active=dev'` | `http://localhost:8080/swagger-ui/index.html` |
| **Live OpenAPI JSON / YAML** | `./gradlew bootRun --args='--spring.profiles.active=dev'` | `http://localhost:8080/v3/api-docs` / `.yaml` |
| **Gradle Build Profile (HTML)** | `./gradlew allReports --profile` | `build/reports/profile/profile-*.html` |
| **Dependency Tree (Console)** | `./gradlew dependencies` | Printed to terminal |

### Test Results

Run the fast backend JUnit 5 unit and integration test suite (`@Tag("ui")` tests are excluded to keep `./gradlew test` quick) and generate HTML + XML reports:

```bash
./gradlew test
```

* **HTML Summary:** `build/reports/tests/test/index.html` *(open in any browser)*
* **JUnit XML Results:** `build/test-results/test/TEST-*.xml`
* Use `./gradlew test --rerun-tasks` to force a fresh run even when Gradle marks `:test` as `UP-TO-DATE`.

### Frontend UI & JS Helper Tests (Playwright for Java)

Frontend ES module helper tests (`geometry.js`, `theme.js`, `ui.js`, `board-state.js`) and headless Chromium `<canvas>` / sidebar UI flow tests run in pure Java via **Playwright for Java + JUnit 5** (`@Tag("ui")`) against a live `@SpringBootTest(webEnvironment = RANDOM_PORT)` server—no Node.js required:

1. **Install Chromium once** *(on Linux CI, add `-PwithDeps` to also install OS shared libraries)*:
   ```bash
   ./gradlew installPlaywrightChromium
   ```
2. **Run the UI test suite:**
   ```bash
   ./gradlew uiTest
   ```

* **HTML Summary:** `build/reports/tests/uiTest/index.html` *(included automatically on the Reports Dashboard when running `./gradlew uiTest allReports`)*
* **JUnit XML Results:** `build/test-results/uiTest/TEST-*.xml`
* Use `./gradlew uiTest --rerun-tasks` to force a fresh browser run.

### Project TODO Report

Scan all `.java`, `.html`, `.css`, and `.js` files under `src/` for `TODO` and `FIXME` comments:

```bash
./gradlew todoReport
```

* **HTML Report:** `build/reports/todo/index.html` *(open in any browser)*
* **Markdown Report:** `build/reports/todo/todo-report.md`

### Javadoc API Report (HTML)

Generate Java 25 backend API documentation (UTF-8, JDK 25 API links, `-Xdoclint:all` validation) for all packages under `src/main/java/com/caliyeti/catanboardanalyzer/`:

```bash
./gradlew javadoc
```

* **HTML Report:** `build/reports/javadoc/index.html` *(open in any browser; also linked from `build/reports/index.html` via `./gradlew allReports`)*

### JSDoc Report (HTML)

Generate a standalone HTML report from the JSDoc `@typedef`, `@callback`, `@type`, `@param`, and `@returns` annotations in `src/main/resources/static/js/` *(pure Gradle task—no Node.js required)*:

```bash
./gradlew jsdocReport
```

* **HTML Report:** `build/reports/jsdoc/index.html` *(open in any browser)*

### JavaScript Syntax Check (Optional)

If you have **Node.js** installed locally, you can check all ES modules under `src/main/resources/static/js/` for syntax errors without executing browser code:

* **macOS / Linux (Bash/Zsh):**
  ```bash
  for f in src/main/resources/static/js/*.js; do node --check "$f" || exit 1; done
  ```
* **Windows (PowerShell):**
  ```powershell
  Get-ChildItem src/main/resources/static/js/*.js | ForEach-Object { node --check $_.FullName; if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE } }
  ```

* Parses the file only (does not require `window`, `document`, or `<canvas>`).
* Exits with status `0` and no output when valid, or prints the exact syntax error and line number if invalid.

### Swagger / OpenAPI Documentation

* **Offline OpenAPI HTML Report (Pure Gradle):**
  ```bash
  ./gradlew openApiReport
  ```
  Automatically runs `generateOpenApiDocs` (with the `dev` profile) and formats `build/docs/openapi.json` into a standalone offline HTML report at `build/reports/openapi/index.html`.

* **Raw OpenAPI JSON Only:**
  ```bash
  ./gradlew generateOpenApiDocs
  ```
  Exports the raw OpenAPI specification to `build/docs/openapi.json` without keeping the server running.

* **Live Swagger UI & OpenAPI Endpoints (`dev` profile):**
  Start the app with `--args='--spring.profiles.active=dev'` and visit:
  * **Swagger UI:** `http://localhost:8080/swagger-ui/index.html` (or `http://localhost:8080/swagger-ui.html`)
  * **OpenAPI JSON:** `http://localhost:8080/v3/api-docs`
  * **OpenAPI YAML:** `http://localhost:8080/v3/api-docs.yaml`

### Gradle Build & Dependency Diagnostics

* **Build Performance Profile (HTML):** Run any Gradle task with `--profile` (for example, `./gradlew build --profile`) to generate a timing report under `build/reports/profile/profile-*.html`.
* **Dependency Tree:** Run `./gradlew dependencies` to inspect resolved compile and runtime dependencies in the terminal.
* **Gradle Build Scan:** Run `./gradlew build --scan` to publish an interactive build scan to [scans.gradle.com](https://scans.gradle.com).

---

## 8. Pre-PR Verification, CI/CD & Security

### Local Pre-PR Checks

* **Run Tests, JAR Build & Reports Locally:** Before opening a Pull Request, run the consolidated Gradle tasks *(use `.\gradlew.bat` on Windows)*:
  ```bash
  ./gradlew bootJar uiTest allReports
  ```
  *(Run `./gradlew installPlaywrightChromium` once first if Chromium is not yet installed locally, or run `./gradlew bootJar allReports` when only verifying backend tests and reports.)*
  This builds the runnable `build/libs/app.jar`, executes both the backend (`test`) and Playwright (`uiTest`) JUnit 5 test suites, and updates the unified offline dashboard at `build/reports/index.html` (Backend Tests, Frontend UI Tests, Javadoc, OpenAPI, JSDoc, and TODO reports).
* **Frontend JS Syntax Check *(optional, if Node.js is installed)*:** When editing frontend ES modules under `src/main/resources/static/js/`, run:
  ```bash
  for f in src/main/resources/static/js/*.js; do node --check "$f" || exit 1; done
  ```
  *(On Windows PowerShell: `Get-ChildItem src/main/resources/static/js/*.js | ForEach-Object { node --check $_.FullName; if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE } }`)*
* **Full Clean Pre-PR One-Liner *(JS Syntax + Clean Build + All Tests + All Reports + Build Profile + Docker Build)*:** Stop any local server on port `8080` and ensure Docker Desktop / Docker Engine is running, then run a fresh end-to-end verification that populates every card on `build/reports/index.html` (Backend Tests, Frontend UI Tests, OpenAPI, Javadoc, JSDoc, TODO, and the latest Gradle Build Profile) and verifies the production Docker image build:
  * **macOS / Linux / Git Bash:**
    ```bash
    (for f in src/main/resources/static/js/*.js; do node --check "$f" || exit 1; done) && ./gradlew clean bootJar uiTest allReports --profile && ./gradlew allReports && docker build -t catan-board-analyzer:local .
    ```
  * **Windows (PowerShell):**
    ```powershell
    Get-ChildItem src/main/resources/static/js/*.js | ForEach-Object { node --check $_.FullName; if ($LASTEXITCODE -ne 0) { throw "JS syntax error in $($_.Name)" } }; .\gradlew.bat clean bootJar uiTest allReports --profile; if ($LASTEXITCODE -eq 0) { .\gradlew.bat allReports }; if ($LASTEXITCODE -eq 0) { docker build -t catan-board-analyzer:local . }
    ```

### GitHub Actions CI/CD (`.github/workflows/deploy.yml`)

* **Artifact Publishing & PR Verification (on every PR & push to `main`):**
  * Caches Playwright's Chromium binary (`~/.cache/ms-playwright`), installs Chromium and Linux OS dependencies via `./gradlew installPlaywrightChromium -PwithDeps --no-daemon`, and runs `./gradlew bootJar uiTest allReports --no-daemon` on JDK 25.
  * Verifies that the multi-stage `Dockerfile` image builds cleanly on Pull Requests.
  * Uploads `catan-board-analyzer-jar` (`build/libs/app.jar`), `reports-dashboard` (`build/reports/`), and `openapi-spec` (`build/docs/openapi.json`) as workflow artifacts (14-day retention).
* **Container Publishing & Cloud Run Deployment (on push to `main` or manual dispatch):**
  * Authenticates to Google Cloud via keyless **Workload Identity Federation**.
  * Builds and pushes the slim Alpine JRE 25 image to **Google Artifact Registry** (`us-central1`).
  * Deploys to **Google Cloud Run** (`SPRING_PROFILES_ACTIVE=prod`, `min-instances=0`, `max-instances=2`, `512Mi` RAM, `1` CPU) and verifies `/actuator/health`.
  * Requires configuring the repository's **Actions Secrets** (`GCP_PROJECT_ID`, `GCP_WIF_PROVIDER`, `GCP_SERVICE_ACCOUNT`) and **Actions Variable** (`ENABLE_CLOUD_RUN_DEPLOY=true`) under **Settings → Secrets and variables → Actions** *(never commit real GCP project identifiers or credentials)*.

### Security & Vulnerability Scanning (GitHub)

* **CodeQL (`.github/workflows/codeql.yml`):** Runs static security analysis on both Java (`java-kotlin`) and frontend JavaScript (`javascript-typescript`) on Pull Requests, pushes to `main`, and weekly on Mondays.
* **Dependabot (`.github/dependabot.yml`):** Checks Gradle, Docker, and GitHub Actions dependencies weekly and opens update PRs using the repository's `chore:` (Gradle & Docker) and `ci:` (GitHub Actions) prefixes.
* Ensure **Dependabot alerts** and **Dependabot security updates** are enabled in GitHub under **Settings → Code security**.

---

## 9. Reference Documentation

* [Official Gradle Documentation](https://docs.gradle.org)
* [Spring Boot Gradle Plugin Reference Guide](https://docs.spring.io/spring-boot/4.2.1/gradle-plugin)
* [Spring Boot DevTools](https://docs.spring.io/spring-boot/4.2.1/reference/using/devtools.html)
* [Spring Web MVC](https://docs.spring.io/spring-boot/4.2.1/reference/web/servlet.html)
* [Thymeleaf](https://docs.spring.io/spring-boot/4.2.1/reference/web/servlet.html#web.servlet.spring-mvc.template-engines)
* [SpringDoc OpenAPI](https://springdoc.org/)
* [google-java-format](https://github.com/google/google-java-format)
