# Validation Summary

**Status: passing build**

Build command (JDK 17): `./mvnw -B -gs /opt/maven/conf/settings.xml clean verify` -> BUILD SUCCESS, 12 tests run, 0 failures, 0 errors, 0 skipped.

## Java versions

| | Version | Corretto support ends | Oracle Premier support ends |
|---|---|---|---|
| Source | Java 8 | 2030-12 | 2022-03 (Extended 2030-12) |
| Target | Java 17 (customer-requested) | 2029-10 | 2026-09 (Extended 2029-09) |

This is not an AWS Lambda project, so no runtime identifiers changed.

## Upgraded components

| Component | Before | After |
|---|---|---|
| Maven wrapper distribution | 3.9.8 | 3.9.16 |
| maven-compiler-plugin | 3.0 (source/target 1.8) | 3.14.1 (`release` 17) |
| gmavenplus-plugin | 1.5 (`testCompile`) | 4.3.1 (`addTestSources`, `compileTests`) |
| Spring Boot (parent + starters) | 1.2.3.RELEASE | 3.5.16 |
| Spring Framework | 4.1.6.RELEASE | 6.2.19 (managed by Boot) |
| Groovy | org.codehaus.groovy:groovy-all 2.4.3 | org.apache.groovy:groovy 4.0.32 (managed by Boot) |
| Spock (core, spring) | 1.0-groovy-2.4 | 2.4-groovy-4.0 |
| Guava | 18.0 | 33.8.0-jre |
| commons-io | 2.4 | 2.22.0 |
| commons-codec | 1.10 | 1.23.0 |
| cglib-nodep | 3.1 | 3.3.0 |
| Jackson | (via Boot 1.2.3) | 2.21.10 (`jackson-bom.version` override to fix published CVEs in Boot-managed 2.21.4) |
| Tomcat embed | (via Boot 1.2.3) | 10.1.59 (`tomcat.version` override to fix published CVEs in Boot-managed 10.1.55) |

Removed: the `http://repo.spring.io/milestone/` repository. It used insecure HTTP, which Maven 3.8+ blocks. Every artifact now resolves from Maven Central. Also removed the duplicate `spring-test` declaration and the explicit Spring/Boot versions, which the Boot BOM now manages.

## Source changes

- `src/main/resources/logback.xml`: Logback 1.5 rejects an unnamed `<appender>` nested in `<root>`. It is now declared as the named `CONSOLE` appender and referenced with `<appender-ref>`. The pattern, loggers and levels are unchanged.
- `src/test/java/org/springframework/web/filter/Sha512ShallowEtagHeaderFilter.java`: Spring 5+ removed `generateETagHeaderValue(byte[])`. The class now overrides `generateETagHeaderValue(InputStream, boolean)` and computes the same SHA-512 ETag, adding the `W/` prefix for weak ETags.
- `src/test/groovy/.../DownloadControllerTest.groovy`: Groovy 4 constant-folded `private static final String TEXT_FILE` at compile time. It used the random UUID from compile-time class initialisation (confirmed with `javap`), so every request hit a non-existent file. The field is now `private static` (no longer `final`), so it is evaluated at runtime. Every test method and assertion is unchanged.

## Test comparison against the baseline (JDK 8)

- Baseline: 12 tests executed, 2 failed.
  - `should not return file if wasn't modified recently` failed with AssertionError 304 vs 200.
  - `should return content type in response` failed because Content-Type was null. On JDK 8, `Files.probeContentType` returns null when the host has no `/etc/mime.types`.
- Now: 12 tests executed, all pass, none skipped.
  - JDK 17's built-in content-type detector fixes the second baseline failure.
  - Spring 6's not-modified handling for `ResponseEntity` compares at second precision, which fixes the first.
- Identity mapping: the report directory and file are the same (`target/surefire-reports/TEST-com.nurkiewicz.download.DownloadControllerSpec.xml`). The 12 test names are identical. Only the `classname` attribute changed, from `com.nurkiewicz.download.DownloadControllerSpec` to `DownloadControllerSpec`, because Spock 2 now reports through the JUnit Platform. The class is the same, so the mapping is one-to-one.
- Context loading: `DownloadControllerSpec` loads the full `MainApplication` context and passes.
- Application start: the application started on JDK 17. `GET /download/<uuid>/logback.xml` returned 200 with an ETag and `/actuator/health` returned `UP`.

## Jakarta check

No `javax.*` imports, configuration or `META-INF/services` entries exist in the sources. There are no javax exclusions to retain.

## Breaking changes

- Actuator endpoints moved under `/actuator` (for example, `/health` is now `/actuator/health`), and only `health` is exposed over HTTP by default (Spring Boot 2+ behaviour).
- The `X-Application-Context` header and other Boot 1.x defaults are no longer emitted.

## Skipped updates

- `spring-boot-properties-migrator` was not used because the project has no `application.properties` or `application.yml`.
- `MainApplication` still calls `new Integer("1234")`. This is deprecated for removal but still compiles and runs on 17, so it was left unchanged.

## Known vulnerabilities remaining

Spring Framework 6.2.19 is the version Spring Boot 3.5.16 (the latest 3.5.x) manages. The vulnerability database reports these issues with no 6.2.x fix; the fix is in 7.0.x:

- CVE-2026-47890 (CRITICAL, spring-webmvc): SSE stream corruption while rendering fragments. The application does not use SSE fragments.
- CVE-2026-47884 (CRITICAL, spring-webmvc): improper path limitation in XsltView. The application does not use XsltView.
- CVE-2026-59281 (MEDIUM, spring-web): XSS via EscapedErrors.

Remediation requires Spring Boot 4.x / Spring Framework 7.0.9+ (see the follow-up below).

## Resolved Jackson version per module

- `download-server`: jackson-databind / jackson-core 2.21.10 (jackson-annotations 2.21)

## Spring Boot 4 follow-up

Spring Boot 3.5 is the last 3.x line. OSS support ended on 2026-06-30, and commercial support runs to 2032-06-30. A follow-up migration to Spring Boot 4.x (Spring Framework 7, Jakarta EE 11, Jackson 3) is recommended. It is also needed to remediate the Spring Framework 6.2.x CVEs listed above.

## Environment prerequisites

- JDK 17 at `/opt/jdk/17` (and JDK 8 at `/opt/jdk/8` for the baseline only).
- The Maven wrapper downloads Maven 3.9.16 from Maven Central.
- No databases or other host tools are required.
