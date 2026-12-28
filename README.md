# Catan Board Analyzer

An interactive **CATAN** board generator and analyzer built with **Java 25**, **Spring Boot**, and a **Vanilla JS / HTML5 `<canvas>`** frontend. Generate randomized boards, customize terrain hexes, number tokens, and harbors, and inspect tiles, paths, intersections, and harbors across Base Game scenarios (with expansion support planned).

**Live App:** [catanboardanalyzer.caliyeti.com](https://catanboardanalyzer.caliyeti.com)

## Features

- **Interactive Hex Board Editor:** Click to select, inspect, and edit individual hex tiles (`FOREST`, `PASTURE`, `FIELDS`, `HILLS`, `MOUNTAINS`, `DESERT`, `SEA`), number tokens (`2`–`12` or remove), intersections, paths (`INLAND`, `COASTAL`, `SEA`, `RIVER`), and pentagon harbors (`3:1` generic and `2:1` resource harbors on coastal paths).
- **Board Generation & Seeds:** Generate randomized layouts with deterministic seeds via `/api/board`, supporting both pointy-top and flat-top hex orientations and responsive HiDPI `<canvas>` sizing.
- **Centralized Color Theme:** Single source of truth for all UI, palette swatch, and canvas colors in `src/main/resources/static/css/colors.css`, shared dynamically between CSS (`style.css`) and JavaScript (`app.js`).
- **Scenario Support:** Includes Base Game layouts for 3–4 players (`catan-3-4`) and 5–6 players (`catan-5-6`), with extensible terrain and topology models designed for expansions (*Seafarers*, *Traders & Barbarians*, *Cities & Knights*, *Explorers & Pirates*, etc.).
- **Board & Intersection Inspection:** Displays linked hex tiles, axial coordinates, adjacent paths, intersections, and connected harbors in the editor panel, laying the groundwork for pip probability and settlement evaluation.

## Tech Stack

- **Backend:** Java 25, Spring Boot 4.2.1 (Spring Web MVC, Thymeleaf, Actuator, DevTools)
- **Build Tool:** Gradle (via included Gradle Wrapper)
- **Frontend:** Vanilla JavaScript (annotated with JSDoc `@typedef` definitions), HTML5 `<canvas>`, CSS Custom Properties (`colors.css`)
- **API Documentation:** Springdoc OpenAPI & Swagger UI (enabled in `dev` profile)
- **Packaging & Hosting:** Docker (multi-stage Eclipse Temurin 25 Alpine), Google Artifact Registry, Google Cloud Run, GitHub Actions CI/CD

## Project Structure

```text
catan-board-analyzer/
├── .github/                  # GitHub Actions workflows (deploy.yml, codeql.yml) & Dependabot
├── gradle/                   # Gradle wrapper & offline report tasks (reports.gradle)
├── src/
│   ├── main/
│   │   ├── java/com/caliyeti/catanboardanalyzer/
│   │   │   ├── controller/   # REST endpoints (BoardController: GET /api/board)
│   │   │   ├── model/        # Board, HexTile, Intersection, Path, Harbor, Terrain, Scenario
│   │   │   └── service/      # ScenarioRegistry & BoardService (topology, layout, seeding)
│   │   └── resources/
│   │       ├── application*.yaml
│   │       └── static/       # index.html, css/colors.css, css/style.css, js/app.js
│   └── test/                 # JUnit 5 / Spring Boot tests
├── Dockerfile                # Multi-stage JDK 25 -> Alpine JRE 25 container image
├── build.gradle              # Gradle build, Spring Boot & OpenAPI plugin config
└── CONTRIBUTING.md           # Git workflow, dev/debug setup, reports, and CI/CD guide
```

## API Overview

### `GET /api/board`

Generates a board layout with deduplicated hex tiles, intersections, paths, and harbors.

| Query Parameter | Default | Description |
| :--- | :--- | :--- |
| `orientation` | `pointy` | Hex orientation (`pointy` or `flat`) |
| `scenario` | `catan-3-4` | Scenario key (`catan-3-4` or `catan-5-6`) |
| `hexRadius` | `38.0` | Hex radius in pixels (clamped to `10.0`–`120.0`) |
| `canvasWidth` | `600.0` | Target canvas width in pixels (minimum `200.0`) |
| `canvasHeight` | `600.0` | Target canvas height in pixels (minimum `200.0`) |
| `seed` | *(random)* | Optional numeric seed for deterministic board generation |

### `GET /actuator/health`

Returns application health status (`{"status":"UP"}`) for container and Cloud Run liveness/readiness probes. All other Spring Boot Actuator endpoints remain disabled.

## Quick Start

### Prerequisites

* **JDK 25** installed (or let Gradle's Java toolchain provision it automatically)
* **Gradle:** No global installation required—use the included Gradle wrapper (`./gradlew` on macOS/Linux or `.\gradlew.bat` on Windows)
* **Docker *(optional)*:** Needed only to build and run the container image locally

### Run Locally with Gradle

1. Clone the repository:
   ```bash
   git clone https://github.com/caliyeti/catan-board-analyzer.git
   cd catan-board-analyzer
   ```

2. Start the application:
   ```bash
   ./gradlew bootRun
   ```
   *(On Windows PowerShell / CMD, run `.\gradlew.bat bootRun`.)*

3. Open `http://localhost:8080` in your browser (health check: `http://localhost:8080/actuator/health`).

### Run Locally with Docker

```bash
docker build -t catan-board-analyzer:local .
docker run --rm -p 8080:8080 catan-board-analyzer:local
```

The container defaults to `SPRING_PROFILES_ACTIVE=prod` on port `8080`. Open `http://localhost:8080` once running.

## Development & Contributing

Developer setup, debugging, reporting, CI/CD, and contribution rules live in **[CONTRIBUTING.md](CONTRIBUTING.md)**:

* [Branch Naming, Commit & PR Rules](CONTRIBUTING.md#1-branch-naming-convention)
* [Spring Profiles, Debug Mode, Packaged JAR & Docker Dev](CONTRIBUTING.md#5-local-development--spring-profiles)
* [IntelliJ IDEA Run Configurations](CONTRIBUTING.md#intellij-idea-run-configurations)
* [Reports, OpenAPI / Swagger UI & Diagnostics](CONTRIBUTING.md#6-reports--api-documentation)
* [Pre-PR Checks, CI/CD & Security](CONTRIBUTING.md#7-pre-pr-verification-cicd--security)
* [Reference Documentation](CONTRIBUTING.md#8-reference-documentation)

## License

This project is licensed under the **MIT License** — see the [LICENSE](LICENSE) file for details.

## Disclaimer

*CATAN®* and its expansion titles are registered trademarks of Catan GmbH. This project is an unofficial fan tool created for educational and personal use and is not affiliated with, endorsed, or sponsored by Catan GmbH or Catan Studio.
