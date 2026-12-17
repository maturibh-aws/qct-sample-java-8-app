# Validation Summary

**Status: passing build** (`mvnw clean verify` on JDK 17: BUILD SUCCESS, 12 tests run, 0 failures, 0 errors, 0 skipped)

## Java versions
- Source: Java 8. Corretto 8 support ends 2030-12.
- Target: Java 17, as the customer requested. Corretto 17 support ends 2029-10. Oracle Premier support ends 2026-09 and Extended support ends 2029-09.
- The project has no AWS Lambda deployment, so no runtime ids changed.

## Baseline comparison
- Baseline (JDK 8): 12 tests executed in `surefire-reports` (`com.nurkiewicz.download.DownloadControllerSpec`). 2 of them failed before any change:
  - `should not return file if wasn't modified recently`: AssertionError, expected 304 but got 200. The If-Modified-Since header has second precision and the file mtime has millisecond precision.
  - `should return content type in response`: Content-Type was null because `Files.probeContentType` returned null. JDK 8 relies on `/etc/mime.types`, which this host does not have.
- After the upgrade (JDK 17): all 12 tests run and pass, including the 2 that failed at baseline. Spring 6 now does the If-Modified-Since check itself at second precision. JDK 17's built-in content-type map returns `text/plain`.
- Name mapping: the test names are identical one-to-one in the same report file (`TEST-com.nurkiewicz.download.DownloadControllerSpec.xml`). The only difference is the XML `classname` attribute. Surefire 2.17 with Spock 1 wrote `com.nurkiewicz.download.DownloadControllerSpec`; Surefire 3.5.6 with the JUnit Platform and Spock 2 writes the Spock display name `DownloadControllerSpec`.
- Context load and startup: the spec loads the full `MainApplication` context. `MainApplication` was also started on JDK 17 and `GET /download/{uuid}/logback.xml` returned 200.

## Changes
- Maven wrapper went from 3.9.8 to 3.9.16. The wrapper is the `only-script` type and had no `distributionSha256Sum` set.
- maven-compiler-plugin went from 3.0 to 3.15.0 and now uses `<release>17</release>`; `java.version` is set to 17.
- gmavenplus-plugin went from 1.5 to 4.3.1. Its `testCompile` goal is now called `compileTests`.
- Spring Boot went from 1.2.3.RELEASE to 3.5.16, which brings Spring Framework 6.2.19 and Tomcat 10 (jakarta). The hard-coded Spring 4.1.6 and Boot 1.2.3 versions were removed so the Boot BOM manages them.
- Groovy went from `org.codehaus.groovy:groovy-all:2.4.3` to `org.apache.groovy:groovy-all:4.0.32` (pom).
- Spock went from 1.0-groovy-2.4 to 2.4-groovy-4.0 and now runs on the JUnit Platform.
- Other library updates:
  - commons-io 2.4 → 2.22.0
  - commons-codec 1.10 → 1.23.0
  - guava 18.0 → 33.8.0-jre (fixes the baseline CVEs)
  - cglib-nodep 3.1 → 3.3.0
- CVE overrides of Boot-managed versions:
  - `tomcat.version` 10.1.59 (managed 10.1.55 had CRITICAL and HIGH CVEs)
  - `jackson-bom.version` 2.21.10 (managed 2.21.4 had HIGH CVEs)
  - `logback.version` 1.5.38 (managed 1.5.32 had LOW CVEs)
- Code and resource changes:
  - `logback.xml`: logback 1.5 rejects an appender without a name, so the console appender is now named and referenced from root. Pattern and levels are unchanged.
  - `Sha512ShallowEtagHeaderFilter` (test): added an override of Spring 6's `generateETagHeaderValue(InputStream, boolean)`. It delegates to the existing `generateETagHeaderValue(byte[])`, which is kept.
  - `DownloadControllerTest.groovy`: Groovy 4 was evaluating the `static final TEXT_FILE` string at compile time, which froze a random UUID into it. Calling `.toString()` makes it initialise at runtime.
  - `MainApplication`: `new Integer(String)` (deprecated for removal) was replaced with `Integer.valueOf(String)`.
- Jakarta check: no `javax.*` references remain in `src/`, `pom.xml` or service-loader files, and no javax exclusions were kept.

## Breaking changes
- Runtime platform: the app now needs Java 17+, Spring Boot 3 / Spring 6 and the jakarta servlet API (Tomcat 10.1).
- Logging: the console appender in `logback.xml` is now named `CONSOLE`. Output format is unchanged.
- Spring Framework 6.2.19 has open CVEs (CVE-2026-47890 and CVE-2026-47884, CRITICAL, in spring-webmvc; CVE-2026-59281, MEDIUM, in spring-web) with no fix in the 6.2.x line. The fix is in Spring 7.0.x (Boot 4), which is the follow-up below. This app does not use SSE fragment rendering, XsltView or EscapedErrors.

## Skipped updates
- The Groovy 4 `groovy-all` pom pulls in `groovy-servlet` 4.0.x, which is still javax-based. A jakarta `groovy-servlet` needs Groovy 5. The application does not use it, so Groovy stays on 4.0.x as Boot 3.5 manages it.
- There is no `application.properties`/`yml`, so `spring-boot-properties-migrator` had nothing to check.
- Not present in the project: Lombok, Kotlin, JPA/Hibernate, DB drivers, Spring Security, Swagger, Ehcache.

## Resolved Jackson version
- download-server: `com.fasterxml.jackson.core:jackson-databind:2.21.10`, through the `jackson-bom.version` override (CVE fix over the Boot-managed 2.21.4).

## Spring Boot 4 follow-up
Spring Boot 4.x (Spring Framework 7, Jakarta EE 11, Jackson 3) is a separate migration and was not done here. It is needed to pick up the Spring Framework fixes listed above. Spring Boot 3.5 OSS support ended 2026-06-30; commercial support runs to 2032-06-30.

## Environment prerequisites
- JDK 8 (`/opt/jdk/8`) for the baseline and JDK 17 (`/opt/jdk/17`) for the build.
- The Maven wrapper downloads Maven 3.9.16; access to Maven Central goes through the configured proxy (`/opt/maven/conf/settings.xml`).
- Nothing else was installed on the host.
