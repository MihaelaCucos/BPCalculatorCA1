# Blood Pressure Calculator

Spring Boot 3, Java 21, Maven, and server-rendered Thymeleaf pages.

## Project layout

```text
.github/workflows/build-deploy.yml  Java tests, SonarQube analysis, and Azure deployment
.vscode/                            Java/Maven tasks and Azure App Service settings
src/main/java/                      Spring Boot application and business logic
src/main/resources/                 Thymeleaf templates and static assets
src/test/java/                      Unit, controller, integration, and acceptance tests
src/test/resources/features/        Cucumber feature files
pom.xml                             Maven build and test configuration
```

The test suites stay inside Maven's standard source tree rather than in separate legacy .NET project folders. k6 files and workflows are intentionally not included.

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

## GitHub Actions and Azure deployment

The workflow runs the business-logic unit tests, controller tests, HTTP integration tests, and browser acceptance tests in sequence for pushes to `master` and pull requests targeting `master`. It then packages the application and checks JaCoCo coverage. A successful push to `master` deploys the JAR to the Azure `staging` slot; pull requests run verification only. The deploy step uses the pinned Azure Web Apps Deploy v3 action, `slot-name: staging`, and the repository secret `AZURE_WEBAPP_PUBLISH_PROFILE_STAGING`, which must contain the publish profile downloaded for that slot. The existing GitHub environment name `Development` does not select the Azure slot, and its separately scoped `AZURE_WEBAPP_PUBLISH_PROFILE` secret is not used by this deploy step.

Configure the staging slot's App Service **Stack** as **Java**, select **Java 21** and the latest available Java 21 minor version, and choose **Java SE** as the web server. The Spring Boot artifact is an executable JAR with embedded Tomcat, so it should run on Java SE rather than an externally managed Tomcat server. Test the deployed staging URL directly after the workflow completes. The workflow does not automatically swap staging into production; use the Azure slot **Swap** action only after staging checks pass. No performance/load-test job is configured.

### SonarQube Cloud findings

SonarQube identified these issues and the project now addresses them:

- GitHub Actions dependencies `browser-actions/setup-chrome` and `azure/webapps-deploy` used movable version tags. All workflow actions are now pinned to full commit SHAs.
- The Bootstrap 4.6.2 stylesheet loaded from jsDelivr lacked Subresource Integrity (SRI). The shared layout now includes its SHA-384 integrity hash and `crossorigin="anonymous"`.
- The `index`, `error`, and `privacy` templates lacked explicit `<title>` tags, and the systolic and diastolic fields lacked explicit label associations. The templates now define page titles and matching label `for`/input `id` attributes.

Controller tests verify the rendered page titles, Bootstrap SRI attributes, and input-label associations. The earlier dashboard showed a Security rating of C with two open issues, Reliability A, Maintainability A, 96.7% coverage, and 0% duplication. Rerun the GitHub Actions workflow and review the SonarQube Cloud Quality Gate for current results.

## Package

```sh
mvn clean package
java -jar target/bpcalculator-1.0.0.jar
```
