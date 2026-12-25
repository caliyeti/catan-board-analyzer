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
* **Pull Requests Only:** Direct pushes to `main` are blocked. Open a Pull Request from your `<label>/<issue>` branch and ensure the `validate-labels` status check passes before merging.

---

## 5. Local Setup (One-Time)

Enable the repository's local Git hook so invalid branch names or commit messages are caught immediately before pushing:

```powershell
git config core.hooksPath .githooks
```
