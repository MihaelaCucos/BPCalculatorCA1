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
5. **Pass artifact to CD:** after analysis and dependency review pass, download and SHA-256 verify the pinned Grafana OpenTelemetry Java agent, then upload it with the verified JAR. Deployment downloads this same package.
6. **CD - staging release:** on a successful push to `master`, deploy the application package to the Azure `staging` slot using the pinned Azure Web Apps Deploy v3 action and the repository secret `AZURE_WEBAPP_PUBLISH_PROFILE_STAGING`. The secret must contain the publish profile downloaded from the staging slot.
7. **CD - staging validation:** after deployment, run REST Assured smoke checks against the deployed URL, then Selenium/Cucumber browser end-to-end tests and an OWASP ZAP passive baseline scan. Failing smoke or E2E tests block this validation job; ZAP alerts are reported but do not fail it. The separate `smoke_tests` job starts after staging validation finishes (even if validation fails) and uploads its summary as a workflow artifact.
8. **Production promotion:** after both staging validation and k6 succeed, the `authorize-production` job pauses for approval in the GitHub `Production` environment. The reviewer checks the Actions run; after approval, an authorized release approver manually swaps the staging and production slots in Azure. This is a blue-green release: production continues serving its current version until the swap, and a reverse swap can roll back the application version. The workflow does not automatically swap production.

The staging App Service must use the **Java 21** stack with **Java SE** (the Spring Boot JAR includes embedded Tomcat). Configure a required reviewer on the GitHub `Staging` environment if staging deployments need approval. Create a GitHub `Production` environment and configure its required reviewers under **Settings → Environments**; without that protection rule, the approval job proceeds without waiting. Add a trusted collaborator as reviewer if the workflow initiator may need independent approval, and enable **Prevent self-review** if available. For the actual Azure swap, grant only the designated release-approver group an app-scoped role that includes the required slot-swap permission. Avoid subscription-wide Owner or Contributor access solely for this operation, and verify the assigned role allows the intended swap. Configure and review this Azure RBAC assignment in the Azure portal; it is not controlled by this repository.

### CODEOWNERS and pull-request review

The [CODEOWNERS file](.github/CODEOWNERS) requests review from `@MihaelaCucos` for application code, dependencies, security suppressions, and workflow changes. To enforce these reviews, configure a `master` branch protection rule or ruleset in GitHub to require pull requests, require review from Code Owners, and require the `CI - verify, analyze, and scan` status check. Also restrict direct pushes to `master`. These settings are repository-level controls; adding CODEOWNERS alone does not enforce them.

Because the repository owner is the only listed code owner, they cannot approve their own pull request. Add another trusted collaborator as a code owner/reviewer before requiring approval on pull requests authored by `@MihaelaCucos`.

REST Assured is used only for post-deployment checks, so those checks do not contribute to the application JaCoCo coverage gate. The Grafana Cloud k6 test in `perf/staging.js` ramps to 20 virtual users over one minute, holds that load for one minute, then ramps down over one minute from the Stockholm load zone, geographically closer to the Azure Denmark East staging app than Dublin. Each k6 iteration checks the home page once and pauses for three seconds, keeping the request volume below 1,000 for this profile; REST Assured separately checks the calculator POST. The k6 test requires under 1% failed requests and a 95th-percentile response time below 300 ms, with a 10-second timeout per request. Configure a Grafana Cloud k6 token as the GitHub Actions secret `GRAFANA_K6_CLOUD_TOKEN`; the workflow passes it to the k6 container under the required `K6_CLOUD_TOKEN` name. This is separate from the OTLP authorization settings used by the Java agent. Revoke any token pasted into chat and use a replacement.

Recorded staging k6 result on 2026-12-12: 807 requests, 0 HTTP failures, 6.67 peak requests/second, and 90 ms P95 response time from Stockholm. This run met the configured failure-rate and latency thresholds; results can vary between runs.

The workflow does not create Grafana dashboards or alert rules. Configure suitable dashboards and alerts in Grafana Cloud, then review availability, errors, and response times after production promotion.

### Grafana Cloud application telemetry

The CI workflow downloads Grafana's OpenTelemetry Java agent v2.34.0.2, verifies its published SHA-256 checksum, and deploys it beside the Spring Boot JAR in the staging slot. To enable instrumentation, configure these App Settings on the Azure `staging` slot:

- `JAVA_TOOL_OPTIONS=-javaagent:/home/site/wwwroot/otel/grafana-opentelemetry-java.jar`
- `OTEL_SERVICE_NAME=bpcalculator`
- `OTEL_RESOURCE_ATTRIBUTES=deployment.environment=staging`
- `OTEL_EXPORTER_OTLP_ENDPOINT` and `OTEL_EXPORTER_OTLP_PROTOCOL=http/protobuf` from the Grafana Cloud OpenTelemetry setup
- `OTEL_EXPORTER_OTLP_HEADERS` from the newly generated Grafana token

Mark these environment-specific App Settings as deployment-slot settings so they remain with staging during a slot swap. Store the generated authorization header only in Azure App Settings or Key Vault, never in the repository. Create separate production values after staging is verified. The token previously pasted into chat must be revoked and replaced before use.

No active penetration test is run: the ZAP baseline is a passive, unauthenticated DAST scan, not a substitute for a full penetration test.

### OWASP Dependency-Check setup and remediation

The CI workflow runs OWASP Dependency-Check Maven plugin 13.0.0 against Maven dependencies and fails when it finds a vulnerability with CVSS 7 or higher. The HTML and JSON reports are uploaded as the `dependency-check-report` workflow artifact, including when the scan fails. On pull requests from forks, this scan is skipped because repository secrets are unavailable; GitHub Dependency Review still checks proposed dependency changes for high or critical vulnerabilities.

The NVD API key is required to fetch vulnerability data. Request a free key at [NVD API Key Request](https://nvd.nist.gov/developers/request-an-api-key), then add it in GitHub under **Settings → Secrets and variables → Actions → New repository secret** with the name `NVD_API_KEY`. The workflow checks that the secret is configured before scanning pushes and same-repository pull requests. Keep the key in GitHub Secrets; never commit it to the repository.

Fixes made after the scanner findings and initial CI failures:

- The Dependency-Check Maven plugin is declared in `pom.xml`, making it part of the Maven dependency cache key used by `setup-java`.
- The scanner's CVSS threshold, report formats, and scope settings are configured in `pom.xml`; its CVE suppressions are maintained in [`owasp-skip-checks.xml`](./owasp-skip-checks.xml). The CPE analyzer remains enabled; disabling it globally would hide unrelated CPE-based findings.
- The scan command uses Maven's `-U` option so Maven rechecks dependencies after failed or stale resolution. An earlier run was blocked by a transient Maven Central HTTP 429 response; if rate limiting happens again, rerun the workflow after a short wait.
- The latest scan reported CVE-2022-31691 against Spring Boot DevTools. This CVE affects Spring Tools IDE and VS Code YAML-editing extensions, not the runtime DevTools artifact, so a time-limited suppression is scoped to that artifact and CVE only.
- The latest failing scan associated Spring Framework 6.2.19 with CVE-2026-47883, CVE-2026-47884, CVE-2026-47885, CVE-2026-47886, CVE-2026-47887, CVE-2026-47888, CVE-2026-47889, CVE-2026-47890, CVE-2026-47891, CVE-2026-47892, CVE-2026-47893, CVE-2026-59280, CVE-2026-59281, CVE-2026-59282, CVE-2026-59283, CVE-2026-59313, and CVE-2026-59314. Spring's open-source fix for the critical Spring Framework findings is in 7.0.9; the 6.2.20 fix is enterprise-only. The parent was upgraded to Spring Boot 4.2.0, which manages Spring Framework 7.1.0. This major-version upgrade also moves other managed dependencies:

  | Component | Latest failing scan | Current dependency tree |
  | --- | --- | --- |
  | Spring Boot parent | 3.5.16 | 4.2.0 |
  | Spring Framework | 6.2.19 | 7.1.0 |
  | Tomcat Embedded Core | 10.1.55 | 11.0.27 |
  | Jackson Databind | 2.21.4 | 3.1.8 |
  | Thymeleaf | 3.1.5 | 3.1.7.RELEASE |
  | Log4j API | 2.24.3 | 2.26.1 |

The Boot 4 migration also uses its focused MVC and REST-client test modules and updated test package names. Local `mvn clean verify` passes (40 tests; two staging smoke tests are skipped without a staging URL). This confirms the build and tests, not the vulnerability status: rerun CI and inspect the Dependency-Check report artifact.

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
