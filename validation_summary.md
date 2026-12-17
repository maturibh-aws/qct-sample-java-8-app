# Validation Summary

**Status: passing build**

`./mvnw -B clean verify` on JDK 17 (Corretto 17): BUILD SUCCESS, 12 tests run, 0 failures, 0 errors, 0 skipped.

## Java versions

| | Version | Corretto support ends | Oracle Premier / Extended |
|---|---|---|---|
| Source | Java 8 | 2030-12 | 2022-03 / 2030-12 |
| Target | Java 17 (customer requested) | 2029-10 | 2026-09 / 2029-09 |

This isn't an AWS Lambda project, so no runtime identifiers changed.

## Baseline vs. result

The baseline was taken on JDK 8 with Maven 3.9.8, Spring Boot 1.2.3 and Spock 1.0. It ran 12 tests in `DownloadControllerSpec`; 2 failed:

- `should not return file if wasn't modified recently`: expected 304, got 200. `If-Modified-Since` has second precision, but the file's mtime has milliseconds.
- `should return content type in response`: Content-Type was null because JDK 8 `Files.probeContentType` returns null without `/etc/mime.types`.

After the upgrade, all 12 tests run and pass, including both baseline failures. Spring 6 checks `If-Modified-Since` on `ResponseEntity` at second precision, and JDK 17 has a built-in MIME type table.

Test identities are in the same report file, `TEST-com.nurkiewicz.download.DownloadControllerSpec.xml`, with identical test names. One thing changed in the reports: Spock 2 on the JUnit Platform puts `classname="DownloadControllerSpec"` where Spock 1 put `classname="com.nurkiewicz.download.DownloadControllerSpec"`. Each of the 12 tests maps one-to-one to its baseline entry by name.

## Changes

- Maven wrapper distribution: 3.9.8 → 3.9.16. maven-compiler-plugin: 3.0 → 3.16.0. Source/target: 1.8 → 17.
- Spring Boot parent: 1.2.3.RELEASE → 3.5.16. Spring Framework: 4.1.6 → 6.2.19, now Boot-managed, so the explicit versions were removed.
- `org.codehaus.groovy:groovy-all` 2.4.3 → `org.apache.groovy:groovy` 4.0.32 (Boot-managed). Spock (`spock-core`, `spock-spring`): 1.0-groovy-2.4 → 2.4-groovy-4.0. gmavenplus-plugin: 1.5 → 4.3.1, whose goal is now called `compileTests` instead of `testCompile`.
- commons-io: 2.4 → 2.22.0. commons-codec: 1.10 → 1.23.0. guava: 18.0 → 33.8.0-jre.
- Overrides for published CVEs in Boot-managed versions: `tomcat.version` 10.1.59 and `jackson-bom.version` 2.21.10.
- `logback.xml`: Logback 1.5 rejects an unnamed appender nested in `<root>`. The appender is now a top-level `CONSOLE` appender with an `appender-ref`; the output pattern is unchanged.
- `MainApplication`: `new Integer(String)` (deprecated for removal) → `Integer.valueOf`.
- Test `Sha512ShallowEtagHeaderFilter`: Spring 5+ removed `generateETagHeaderValue(byte[])`, so the override now uses `generateETagHeaderValue(InputStream, boolean)`.
- Test `DownloadControllerSpec`: Groovy 4 constant-folded `private static final String TEXT_FILE`, which embedded a UUID from compile time. Calling `.toString()` in the initializer forces evaluation at runtime. The test still checks the same thing.

## Breaking changes

- `Sha512ShallowEtagHeaderFilter.generateETagHeaderValue` (a test class) changed signature because Spring Framework removed the parent method. It now also adds a `W/` prefix for weak ETags, which matches Spring 6 behaviour.
- Otherwise none: no public API, REST response shape or URL changed.

## Skipped updates

- Jakarta source migration was a no-op: the project has no `javax.*` imports, configuration or service files. The Jakarta scan of `src/` and `pom.xml` found nothing. The existing exclusion of `org.codehaus.groovy:groovy-all` from `spock-spring` (not a javax artifact) was kept; it no longer has any effect.
- No database/ORM, Spring Security, Swagger, Ehcache or Spring Cloud is present, so Groups 3 and 5 sub-steps beyond the Boot upgrade don't apply. There is no `application.properties`/`yml`, so `spring-boot-properties-migrator` wasn't needed.
- `cglib:cglib-nodep` 3.1 was kept. Nothing in the code uses it; Spock 2 uses Byte Buddy. It works on Java 17, and no CVE was reported for it.
- Spring Framework stays at 6.2.19, the latest 6.2.x on Maven Central (Boot 3.5.16 manages it). The CVE scan reports CVE-2026-47890 (CRITICAL, SSE stream corruption when rendering fragments) and CVE-2026-47884 (CRITICAL, XsltView path limitation), with no 6.2.x fix published. The fix is Spring 7.0.9+, i.e. Boot 4. The application uses neither SSE fragment rendering nor XsltView.
- Two pre-existing build issues were left unchanged: the duplicate `spring-test` dependency declaration (Maven warning) and the `http://repo.spring.io/milestone/` repository entry.

## Resolved Jackson version

- `download-server`: `com.fasterxml.jackson.core:jackson-databind` 2.21.10, from the Boot 3.5.16 BOM with `jackson-bom.version` overridden from 2.21.4 for CVE fixes.

## Spring Boot 4 follow-up

Spring Boot 3.5 is the last 3.x line (OSS support ended 2026-06-30). Moving to Spring Boot 4.x (Spring Framework 7, Jakarta EE 11, Jackson 3) is a separate migration that this run did not perform. It is also the path to fixing the Spring Framework CVEs listed above.

## Environment prerequisites

- JDK 17 (Corretto 17 at `/opt/jdk/17`) to build and run. JDK 8 was used only for the baseline.
- Maven 3.9.16, which the Maven wrapper (`./mvnw`) downloads automatically.
