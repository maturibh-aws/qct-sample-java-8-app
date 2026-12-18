# Validation Summary

**Status: passing build**

Build command (JDK 17): `sh ./mvnw -B -gs /opt/maven/conf/settings.xml clean verify` -> BUILD SUCCESS, 12 tests run, 0 failures, 0 errors, 0 skipped.

## Java versions
- Source: Java 8 (Amazon Corretto 8 support ends 2030-12; Oracle Extended support ends 2030-12)
- Target: Java 17 (Amazon Corretto 17 support ends 2029-10; Oracle Premier support ends 2026-09, Extended 2029-09)
- Not an AWS Lambda project (no Lambda runtime identifiers to change).

## Test comparison with baseline (JDK 8)
- Baseline: 12 executed tests in `DownloadControllerSpec`, 2 failing:
  - `should not return file if wasn't modified recently` (AssertionError: 304 expected, 200 returned)
  - `should return content type in response` (Content-Type null: `Files.probeContentType` returns null on JDK 8 without `/etc/mime.types`)
- After upgrade: the same 12 tests run and all pass. Both baseline failures now pass.
- Identity mapping: Surefire 3.x on the JUnit Platform reports the Spock spec class name as `DownloadControllerSpec` instead of the Surefire 2.17 value `com.nurkiewicz.download.DownloadControllerSpec`. Both reports come from the same report file (`TEST-com.nurkiewicz.download.DownloadControllerSpec.xml`). All 12 test names are the same, so each test maps to exactly one test on the other side.
- Application startup: `MainApplication` starts on Spring Boot 3.5.16. `GET /download/{uuid}/logback.xml` returns 200 and `/actuator/health` returns `UP`.

## Changes
- Maven wrapper 3.9.8 -> 3.9.16; maven-compiler-plugin 3.0 -> 3.16.0 with `<release>17</release>`
- Spring Boot 1.2.3.RELEASE -> 3.5.16 (Spring Framework 4.1.6 -> 6.2.19 via the BOM; the explicit Spring versions were removed)
- Groovy `org.codehaus.groovy:groovy-all:2.4.3` -> `org.apache.groovy:groovy:4.0.32` (version managed by Boot); Spock 1.0-groovy-2.4 -> 2.4-groovy-4.0; gmavenplus-plugin 1.5 -> 4.3.1
- Guava 18.0 -> 33.8.0-jre. 18.0 had CVE-2026-102554 (HIGH), CVE-2023-2976, CVE-2018-10237 and CVE-2020-8908.
- commons-io 2.4 -> 2.22.0; commons-codec 1.10 -> 1.23.0; cglib-nodep 3.1 -> 3.3.0
- Spring milestone repository URL changed from http to https (same repository)
- `Sha512ShallowEtagHeaderFilter` (test): now overrides the Spring 5+ method `generateETagHeaderValue(InputStream, boolean)`
- `ExistingFile`: `HttpMethod` is a class in Spring 6, not an enum, so the code now uses `equals` instead of `==`
- `logback.xml`: logback 1.5 rejects an appender without a name nested inside `<root>`. The appender is now a named `CONSOLE` appender with an `appender-ref`. The pattern and levels are unchanged.
- `DownloadControllerTest.groovy`: the Groovy 4 compiler inlined `static final TEXT_FILE` by loading `FileExamples` at compile time, which froze a random UUID into the class. Calling `.toString()` on the UUID in the initializer stops the inlining. The test logic is unchanged.

## Jakarta check
- No `javax.*` imports, configuration or service-loader files are left in `src/`. No javax exclusions were kept.

## Breaking changes
- none. The public types and the REST endpoints (`/download/{uuid}`, `/download/{uuid}/{filename}`) and their response shapes are unchanged. The actuator endpoints now follow Spring Boot 3 conventions under `/actuator/*`.

## Skipped updates
- none. `spring-boot-properties-migrator` was not needed because the project has no `application.properties` or `application.yml`.
- The deprecated `new Integer("1234")` in `MainApplication` is kept. It still compiles on Java 17 (with a warning only), so it is not required for this upgrade.

## Resolved Jackson version
- download-server (single module): `com.fasterxml.jackson.core:jackson-databind:2.21.10` (override via `<jackson-bom.version>2.21.10</jackson-bom.version>`; the Boot 3.5.16 managed 2.21.4 has published CVEs CVE-2026-91777, CVE-2026-68497, CVE-2026-91776 (HIGH) and others, fixed in 2.21.7+)

## Spring Boot 4 follow-up
- Spring Boot 3.5.x is the last 3.x line (OSS support ended 2026-06-30). Moving to Spring Boot 4.x (Spring Framework 7, Jakarta EE 11, Jackson 3) is a separate migration and was not done here.
- Known CVEs: `spring-webmvc` 6.2.19 (the newest 6.2.x, managed by Boot 3.5.16) has CVE-2026-47890 and CVE-2026-47884 (CRITICAL). No 6.2.x release fixes them; they are only fixed by moving to Spring Framework 7 / Spring Boot 4.

## Environment prerequisites
- JDK 17 (`/opt/jdk/17`) to build and run; JDK 8 (`/opt/jdk/8`) was used only for the baseline
- Maven 3.9.16, downloaded automatically by the Maven wrapper
- No databases or external services needed
