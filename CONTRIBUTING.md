# Contributing & Developer Guide

This repository enforces consistent branch naming, commit message prefixes, Pull Request titles, and cryptographic commit signing across all Pull Requests targeting `main`. It also documents local development profiles, debugging workflows, offline reports, and CI/CD checks.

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

## 5. Local Development & Spring Profiles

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

## 6. Reports & API Documentation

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
| **Project TODO / FIXME Report (HTML & MD)** | `./gradlew todoReport` | `build/reports/todo/index.html` & `todo-report.md` |
| **JSDoc API Report (HTML)** | `./gradlew jsdocReport` | `build/reports/jsdoc/index.html` |
| **OpenAPI Report (Offline HTML)** | `./gradlew openApiReport` | `build/reports/openapi/index.html` |
| **Static OpenAPI / Swagger JSON** | `./gradlew generateOpenApiDocs` | `build/docs/openapi.json` |
| **JS Syntax Check *(optional, requires Node.js)*** | `node --check src/main/resources/static/js/app.js` | Exit code `0` (printed to terminal on error) |
| **Live Swagger UI** | `./gradlew bootRun --args='--spring.profiles.active=dev'` | `http://localhost:8080/swagger-ui/index.html` |
| **Live OpenAPI JSON / YAML** | `./gradlew bootRun --args='--spring.profiles.active=dev'` | `http://localhost:8080/v3/api-docs` / `.yaml` |
| **Gradle Build Profile (HTML)** | `./gradlew allReports --profile` | `build/reports/profile/profile-*.html` |
| **Dependency Tree (Console)** | `./gradlew dependencies` | Printed to terminal |

### Test Results

Run the JUnit 5 test suite and generate HTML + XML reports:

```bash
./gradlew test
```

* **HTML Summary:** `build/reports/tests/test/index.html` *(open in any browser)*
* **JUnit XML Results:** `build/test-results/test/TEST-*.xml`
* Use `./gradlew test --rerun-tasks` to force a fresh run even when Gradle marks `:test` as `UP-TO-DATE`.

### Project TODO Report

Scan all `.java`, `.html`, `.css`, and `.js` files under `src/` for `TODO` and `FIXME` comments:

```bash
./gradlew todoReport
```

* **HTML Report:** `build/reports/todo/index.html` *(open in any browser)*
* **Markdown Report:** `build/reports/todo/todo-report.md`

### JSDoc Report (HTML)

Generate a standalone HTML report from the JSDoc `@typedef`, `@callback`, `@type`, `@param`, and `@returns` annotations in `src/main/resources/static/js/` *(pure Gradle task—no Node.js required)*:

```bash
./gradlew jsdocReport
```

* **HTML Report:** `build/reports/jsdoc/index.html` *(open in any browser)*

### JavaScript Syntax Check (Optional)

If you have **Node.js** installed locally, you can check `app.js` for syntax errors without executing browser code:

```bash
node --check src/main/resources/static/js/app.js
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

## 7. Pre-PR Verification, CI/CD & Security

### Local Pre-PR Checks

* **Run Tests, JAR Build & Reports Locally:** Before opening a Pull Request, run the consolidated Gradle tasks *(use `.\gradlew.bat` on Windows)*:
  ```bash
  ./gradlew bootJar allReports
  ```
  This builds the runnable `build/libs/app.jar`, executes the JUnit 5 test suite, and updates the unified offline dashboard at `build/reports/index.html` (Test, OpenAPI, JSDoc, and TODO reports).
* **Frontend JS Syntax Check *(optional, if Node.js is installed)*:** When editing `app.js`, run:
  ```bash
  node --check src/main/resources/static/js/app.js
  ```

### GitHub Actions CI/CD (`.github/workflows/deploy.yml`)

* **Artifact Publishing & PR Verification (on every PR & push to `main`):**
  * Runs `./gradlew bootJar allReports --no-daemon` on JDK 25.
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

## 8. Reference Documentation

* [Official Gradle Documentation](https://docs.gradle.org)
* [Spring Boot Gradle Plugin Reference Guide](https://docs.spring.io/spring-boot/4.2.1/gradle-plugin)
* [Spring Boot DevTools](https://docs.spring.io/spring-boot/4.2.1/reference/using/devtools.html)
* [Spring Web MVC](https://docs.spring.io/spring-boot/4.2.1/reference/web/servlet.html)
* [Thymeleaf](https://docs.spring.io/spring-boot/4.2.1/reference/web/servlet.html#web.servlet.spring-mvc.template-engines)
* [SpringDoc OpenAPI](https://springdoc.org/)
