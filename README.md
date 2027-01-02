# YetiHex

**Fair boards, smarter starts** — **YetiHex** is a free, unofficial fan-made interactive board generator and analyzer for **CATAN**, built with **Java 25**, **Spring Boot**, and a **Vanilla JS / HTML5 `<canvas>`** frontend. Generate randomized boards, customize terrain hexes, number tokens, and harbors, and inspect tiles, paths, intersections, probability pips, and harbors across Base Game scenarios (with expansion support planned).

**Live App:** [hex.caliyeti.com](https://hex.caliyeti.com)

## Features

- **Interactive Hex Board Editor:** Click to select, inspect, and edit individual hex tiles (`FOREST`, `PASTURE`, `FIELDS`, `HILLS`, `MOUNTAINS`, `DESERT`, `SEA`), number tokens (`2`–`12` or remove), intersections, paths (`INLAND`, `COASTAL`, `SEA`, `RIVER`), and pentagon harbors (`3:1` generic and `2:1` resource harbors on coastal paths).
- **Board Generation & Seeds:** Generate randomized layouts with deterministic seeds via `/api/board`, supporting both pointy-top and flat-top hex orientations and responsive HiDPI `<canvas>` sizing.
- **Centralized Color Theme:** Single source of truth for all UI, palette swatch, and canvas colors in `src/main/resources/static/css/colors.css`, shared dynamically between CSS (`style.css`) and JavaScript (`theme.js`).
- **Scenario Support:** Includes Base Game layouts for 3–4 players (`catan-3-4`) and 5–6 players (`catan-5-6`), with extensible terrain and topology models designed for expansions (*Seafarers*, *Traders & Barbarians*, *Cities & Knights*, *Explorers & Pirates*, etc.).
- **Board & Intersection Inspection:** Displays linked hex tiles, axial coordinates, adjacent paths, intersections, and connected harbors in the editor panel, laying the groundwork for pip probability and settlement evaluation.

## Quick Start

### Prerequisites

* **JDK 25** installed (or let Gradle's Java toolchain provision it automatically)
* **Gradle:** No global installation required—use the included Gradle wrapper (`./gradlew` on macOS/Linux or `.\gradlew.bat` on Windows)
* **Docker *(optional)*:** Needed only to build and run the container image locally
* **Node.js / npm *(optional)*:** Needed only for optional local JavaScript syntax checks (`node --check` across `src/main/resources/static/js/*.js`) or external JSDoc tooling (`./gradlew jsdocReport` runs in pure Gradle without Node.js)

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

Architecture, API reference, developer setup, debugging, reporting, CI/CD, and contribution rules live in **[CONTRIBUTING.md](CONTRIBUTING.md)**:

* [Branch Naming, Commit & PR Rules](CONTRIBUTING.md#1-branch-naming-convention)
* [Tech Stack, Project Structure & API Overview](CONTRIBUTING.md#5-architecture-project-structure--api-overview)
* [Spring Profiles, Debug Mode, Packaged JAR & Docker Dev](CONTRIBUTING.md#6-local-development--spring-profiles)
* [Code Formatting (`google-java-format`) & IntelliJ IDEA Setup](CONTRIBUTING.md#code-formatting-google-java-format-in-intellij-idea)
* [IntelliJ IDEA Run Configurations](CONTRIBUTING.md#intellij-idea-run-configurations)
* [Reports, OpenAPI / Swagger UI & Diagnostics](CONTRIBUTING.md#7-reports--api-documentation)
* [Pre-PR Checks, CI/CD & Security](CONTRIBUTING.md#8-pre-pr-verification-cicd--security)
* [Reference Documentation](CONTRIBUTING.md#9-reference-documentation)

## License

This project is licensed under the **MIT License** — see the [LICENSE](LICENSE) file for details.

## Disclaimer

*CATAN®* and its expansion titles are registered trademarks of Catan GmbH. This project is an unofficial fan tool created for educational and personal use and is not affiliated with, endorsed, or sponsored by Catan GmbH or Catan Studio.
