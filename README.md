# Blood Pressure Calculator

Spring Boot 3, Java 21, Maven, and server-rendered Thymeleaf pages.

## Project layout

```text
.github/workflows/build-deploy.yml  Java tests, SonarQube analysis, and Azure deployment
.vscode/                            Java/Maven tasks and Azure App Service settings
perf/staging.js                     Low-load k6 checks for the staging slot
src/main/java/                      Spring Boot application and business logic
src/main/resources/                 Thymeleaf templates and static assets
src/test/java/                      Unit, controller, integration, and acceptance tests
src/test/resources/features/        Cucumber feature files
pom.xml                             Maven build and test configuration
```

The test suites stay inside Maven's standard source tree rather than in separate legacy .NET project folders.

## Blood pressure classification

Systolic and diastolic values are validated independently against their supported ranges (70–190 and 40–100 mmHg). The calculator does not reject a reading when systolic is equal to or lower than diastolic; it assigns a category based on the more severe applicable threshold:

1. **High:** systolic is at least 140, or diastolic is at least 90.
2. **Low:** systolic is below 90 and diastolic is below 60.
3. **Pre-High:** systolic is at least 120, or diastolic is at least 80.
4. **Ideal:** none of the above.

The higher category takes priority when the values fall into different regions. For example, `75/95` is High because diastolic is at least 90, and `80/80` is Pre-High because diastolic is at least 80.

## Run

```sh
export JAVA_HOME=/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home
export PATH="$JAVA_HOME/bin:$PATH"
mvn spring-boot:run
```

Open http://localhost:8080.

## Tests and coverage

```sh
mvn clean verify
```

The Maven verification runs:

- JUnit 5 unit tests for category rules and null handling.
- Spring Boot integration tests against a randomly assigned HTTP port.
- Cucumber/Gherkin browser acceptance tests with Selenium and headless Chrome.
- JaCoCo HTML/XML coverage reporting and the existing 85% instruction and branch coverage gates.

The JaCoCo HTML report is generated at `target/site/jacoco/index.html`. Browser acceptance tests require Chrome or Chromium and Selenium Manager downloads a matching driver when needed.

## CI/CD and release strategy

The GitHub Actions workflow follows the assessment stages in order:

1. **CI - tests:** run business logic, controller, and HTTP integration tests, followed by Cucumber/Selenium BDD acceptance tests. JaCoCo collects the coverage report.
2. **CI - coverage and package:** enforce at least 85% instruction and branch coverage, then package the executable Spring Boot JAR.
3. **CI - code analysis:** submit the coverage report to SonarQube Cloud and wait for its quality gate.
4. **CI - dependency security:** OWASP Dependency-Check scans Maven dependencies against known CVEs and fails the build for findings with CVSS 7 or higher. GitHub's Dependency Review action also blocks newly introduced dependencies with high or critical known vulnerabilities on pull requests. The OWASP scan uses the `NVD_API_KEY` GitHub repository secret; it is skipped on forked pull requests where repository secrets are unavailable. The HTML and JSON reports are uploaded as workflow artifacts.
5. **Pass artifact to CD:** upload the verified JAR only after analysis and dependency review pass; deployment downloads that same JAR.
6. **CD - staging release:** on a successful push to `master`, deploy that same JAR to the Azure `staging` slot using the pinned Azure Web Apps Deploy v3 action and the repository secret `AZURE_WEBAPP_PUBLISH_PROFILE_STAGING`. The secret must contain the publish profile downloaded from the staging slot.
7. **CD - staging validation:** run REST Assured smoke checks against the deployed URL, then Selenium/Cucumber browser end-to-end tests, a low-load k6 performance check, and an OWASP ZAP passive baseline scan. Any failing check blocks this validation job.
8. **Production promotion:** after reviewing the staging checks, manually swap the staging and production slots in Azure. This is a blue-green release: production continues serving its current version until the swap, and a reverse swap can roll back the application version. The workflow does not automatically swap production.

The staging App Service must use the **Java 21** stack with **Java SE** (the Spring Boot JAR includes embedded Tomcat). Configure a required reviewer on the GitHub `Staging` environment if staging deployments need approval. The production slot swap is a separate manual authorization gate in Azure.

REST Assured is used only for post-deployment checks, so those checks do not contribute to the application JaCoCo coverage gate. The k6 test in `perf/staging.js` uses three virtual users for 30 seconds, checks the home page and a valid calculation, and enforces under 1% failed requests and a 95th-percentile response time below 1.5 seconds. This is a small staging baseline, not a stress test.

The workflow does not configure continuous telemetry. For an operational release, connect the App Service to Azure Application Insights and review availability, errors, and response times after the production swap.

No active penetration test is run: the ZAP baseline is a passive, unauthenticated DAST scan, not a substitute for a full penetration test.

### Configure the OWASP Dependency-Check API key

Request a free NVD API key at [NVD API Key Request](https://nvd.nist.gov/developers/request-an-api-key). After receiving it, add it in GitHub under **Settings → Secrets and variables → Actions → New repository secret** with the name `NVD_API_KEY`. Keep the key in GitHub Secrets; do not commit it to the repository. The CI scan intentionally fails on pushes and same-repository pull requests if this secret is missing, so configure it before relying on the dependency scan.

The Dependency-Check Maven plugin is declared in `pom.xml` so the existing Maven dependency cache includes the scanner. The workflow uses Maven's `-U` option to retry resolution after cached failed downloads; if Maven Central is temporarily rate-limiting requests (HTTP 429), rerun the workflow after a short wait.

### SonarQube Cloud findings

SonarQube identified these issues and the project now addresses them:

- GitHub Actions dependencies `browser-actions/setup-chrome` and `azure/webapps-deploy` used movable version tags. All workflow actions are now pinned to full commit SHAs.
- SonarQube flagged the workflow-level `pull-requests: read` permission as too broad in scope. Read permissions are now set on the `verify` job, which needs them for checkout and Dependency Review; other jobs have only their required permissions.
- The Bootstrap 4.6.2 stylesheet loaded from jsDelivr lacked Subresource Integrity (SRI). The shared layout now includes its SHA-384 integrity hash and `crossorigin="anonymous"`.
- The `index`, `error`, and `privacy` templates lacked explicit `<title>` tags, and the systolic and diastolic fields lacked explicit label associations. The templates now define page titles and matching label `for`/input `id` attributes.

The CI Selenium setup also installs the ChromeDriver matching the Chrome version and explicitly points Selenium to it, avoiding failures caused by an older preinstalled driver on the runner. Controller tests verify the rendered page titles, Bootstrap SRI attributes, and input-label associations. The earlier dashboard showed a Security rating of C with two open issues, Reliability A, Maintainability A, 96.7% coverage, and 0% duplication. Rerun the GitHub Actions workflow and review the SonarQube Cloud Quality Gate for current results.

## Package

```sh
mvn clean package
java -jar target/bpcalculator-1.0.0.jar
```
