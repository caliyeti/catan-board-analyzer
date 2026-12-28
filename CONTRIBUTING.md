# Contributing & Git Workflow Guidelines

This repository enforces consistent branch naming, commit message prefixes, Pull Request titles, and cryptographic commit signing across all Pull Requests targeting `main`.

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

## 5. Pre-PR Verification & Automated Checks

* **Run Tests, JAR Build & Reports Locally:** Before opening a Pull Request, run the consolidated Gradle tasks *(use `.\gradlew.bat` on Windows)*:
  ```bash
  ./gradlew bootJar allReports
  ```
  This builds the runnable `build/libs/app.jar`, executes the JUnit 5 test suite, and updates the unified offline dashboard at `build/reports/index.html` (Test, OpenAPI, JSDoc, and TODO reports).
* **Frontend JS Syntax Check *(optional, if Node.js is installed)*:** When editing `app.js`, you can verify syntax without executing browser code:
  ```bash
  node --check src/main/resources/static/js/app.js
  ```
* **Automated GitHub CI/CD & Security Checks:**
  * **Build, Publish Artifacts & Deploy (`.github/workflows/deploy.yml`):** Runs `./gradlew bootJar allReports`, verifies the `Dockerfile` image builds cleanly, and uploads the JAR, reports dashboard, and OpenAPI spec as workflow artifacts on every Pull Request; publishes the Docker image to Google Artifact Registry and deploys to Google Cloud Run on merge to `main`.
  * **CodeQL (`.github/workflows/codeql.yml`):** Automatically scans Java (`java-kotlin`) and JavaScript (`javascript-typescript`) on Pull Requests and pushes to `main`.
  * **Dependabot (`.github/dependabot.yml`):** Opens weekly dependency update Pull Requests using the repository's `chore:` (Gradle & Docker) and `ci:` (GitHub Actions) prefixes.
