# Catan Board Analyzer

An interactive **CATAN** board generator and analyzer built with **Java 21**, **Spring Boot**, and a **Vanilla JS / HTML5 Canvas & SVG** frontend. Generate randomized boards, customize terrain hexes, number tokens, and harbors, and evaluate intersection pip probabilities across the Base Game, expansions and extension scenarios.

## Features

- **Interactive Hex Board Editor:** Click to select and edit individual hex tiles (`FOREST`, `PASTURE`, `FIELDS`, `HILLS`, `MOUNTAINS`, `DESERT`), number tokens (`2`–`12`), intersections, coastal paths, and harbors (`3:1` generic and `2:1` resource harbors).
- **Board Generation & Seeds:** Generate randomized layouts with deterministic seeds, supporting both pointy-top and flat-top hex orientations and responsive canvas zooming.
- **Scenario Support:** Includes layouts and visual themes for Base Game (3–4 and 5–6 players) as well as *Seafarers*, *Treasures, Dragons & Adventurers*, *Sea Robbers*, *Legend of the Conquerors*, *Explorers & Pirates*, and *The Lost Maps*.
- **Board & Intersection Analysis:** Calculates pip counts, resource distribution, and intersection values to evaluate settlement spots.

## Tech Stack

- **Backend:** Java 21
- **Build Tool:** Gradle
- **Framework:** Spring Boot 4.2.1
- **Frontend:** Vanilla JavaScript, HTML5 `<canvas>`, SVG, CSS Custom Properties
- **API Docs (Dev Profile):** Swagger UI
- **API Documentation:** Springdoc OpenAPI 

### Reference Documentation
For further reference, please consider the following sections:

* [Official Gradle documentation](https://docs.gradle.org)
* [Spring Boot Gradle Plugin Reference Guide](https://docs.spring.io/spring-boot/4.2.1/gradle-plugin)
* [Create an OCI image](https://docs.spring.io/spring-boot/4.2.1/gradle-plugin/packaging-oci-image.html)
* [Spring Boot DevTools](https://docs.spring.io/spring-boot/4.2.1/reference/using/devtools.html)
* [Spring Web](https://docs.spring.io/spring-boot/4.2.1/reference/web/servlet.html)
* [SpringDoc OpenAPI](https://springdoc.org/)
* [Thymeleaf](https://docs.spring.io/spring-boot/4.2.1/reference/web/servlet.html#web.servlet.spring-mvc.template-engines)

### Guides
The following guides illustrate how to use some features concretely:

* [Building a RESTful Web Service](https://spring.io/guides/gs/rest-service/)
* [Serving Web Content with Spring MVC](https://spring.io/guides/gs/serving-web-content/)
* [Building REST services with Spring](https://spring.io/guides/tutorials/rest/)
* [SpringDoc OpenAPI](https://github.com/springdoc/springdoc-openapi-demos/)

### Additional Links
These additional references should also help you:

* [Gradle Build Scans – insights for your project's build](https://scans.gradle.com#gradle)

### Access your Docs
Once you restart your application, your endpoints are automatically available at:
* [Interactive Swagger UI](http://localhost:8080/swagger-ui.html)
* [OpenAPI JSON Spec](http://localhost:8080/v3/api-docs)
* [OpenAPI YAML Spec](http://localhost:8080/v3/api-docs.yaml)

## Getting Started

### Prerequisites

* **JDK 21** installed (or let Gradle's Java toolchain provision it automatically)
* **Gradle** No global Gradle installation required—use the included Gradle wrapper (`./gradlew` or `gradlew.bat`)

### Configuration & Spring Profiles

This project uses environment-specific YAML configuration files under `src/main/resources/`:
* **`application.yaml`:** Shared base configuration: For security, Swagger UI  and OpenAPI endpoints are **disabled by default**.
* **`application-dev.yaml`:** Local development overrides:
  * Enables **Swagger UI** and **OpenAPI docs** .
  * Disables **Thymeleaf template caching** on static web resources so HTML, CSS, and JS edits appear immediately on browser refresh.
  * Disables automatic **DevTools full context restarts** in favor of fast IDE JVM Hot Code Replace (HCR) for Java changes.
* **`application-prod.yaml`:** Production environment settings:
  * Explicitly locks down API documentation ensuring documentation endpoints stay disabled even if base defaults change.
  * Retains standard Thymeleaf and static asset caching from Spring Boot defaults for optimal runtime performance.

### Run Locally 

1. Clone the repository: 
   ```bash
   git clone https://github.com/caliyeti/catan-board-analyzer.git
   cd catan-board-analyzer
   ```

2. Run ***Catan Board Analyzer*** Application 

  * **Windows (PowerShell / CMD):**
    ```powershell
    .\gradlew.bat bootRun
    ```
  * **macOS / Linux:**
    ```bash
    ./gradlew bootRun
    ```

  * **Debug:**

    When running in IntelliJ IDEA or VS Code, set the active profile to `dev` and run in Debug mode to use JVM Hot Code Replace without full context restarts

    * To run in debug mode
 
      * Option A: Via Gradle Terminal (--debug-jvm)
      ```bash
      ./gradlew bootRun --debug-jvm
      ```

      * Option B: Via Spring Boot Dashboard (vmArgs)
    
    * To activate `dev` profile

      ```bash
      ./gradlew bootRun --args='--spring.profiles.active=dev'
      ```
    
  * **Prod:**

    Use prod profile to run `--args='--spring.profiles.active=prod'` 


3. Open in your browser:

    Once started, open the application at `http://localhost:8080` to use the interactive board.

### Live API Documentation (Swagger UI)

When running with `dev` profile, interactive API documentation and the raw OpenAPI specification are available at:

  * **Swagger UI:** `http://localhost:8080/swagger-ui/index.html`
  * **OpenAPI JSON:** `http://localhost:8080/v3/api-docs`

### Static OpenAPI Export

To export the OpenAPI specification to `build/docs/openapi.json` without keeping the server running:
  ```bash
  ./gradlew generateOpenApiDocs
  ```
### Project TODO Report

  Scan all `.java`, `.html`, `.css`, and `.js` files under `src/` for `TODO` and `FIXME` comments and output a Markdown summary to `build/reports/todo-report.md`:
  
  ```bash
  ./gradlew todoReport
  ```

## Contributing

Before opening a branch or pull request, please review the [Contributing Guide](CONTRIBUTING.md) for branch naming, commit message formats, and PR title rules.


---

## License

This project is licensed under the **MIT License** — see the [LICENSE](LICENSE) file for details.

---

## Disclaimer

*CATAN®* and its expansion titles are registered trademarks of Catan GmbH. This project is an unofficial fan tool created for educational and personal use and is not affiliated with, endorsed, or sponsored by Catan GmbH or Catan Studio.
