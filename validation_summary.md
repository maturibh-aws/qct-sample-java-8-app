# Validation Summary

**Status: passing build**

Build command (JDK 17): `sh ./mvnw -B -gs /opt/maven/conf/settings.xml clean verify` -> BUILD SUCCESS, 12 tests run, 0 failures, 0 errors, 0 skipped.

## Java versions

| | Version | Corretto support ends | Oracle Premier / Extended support ends |
|---|---|---|---|
| Source | Java 8 (`source/target 1.8`) | 2030-12 | 2022-03 / 2030-12 |
| Target | Java 17 (`<release>17</release>`) | 2029-10 | 2026-09 / 2029-09 |

Java 17 was the target the customer asked for. The project does not deploy to AWS Lambda, so no runtime identifiers changed.

## Test comparison with the baseline

- Baseline (JDK 8, Boot 1.2.3, Surefire 2.17): 12 executed tests in `com.nurkiewicz.download.DownloadControllerSpec`, 2 failing:
  - `should not return file if wasn't modified recently`: 304 expected, got 200. The file mtime has sub-second precision but the If-Modified-Since header only has second precision.
  - `should return content type in response`: Content-Type was null. `Files.probeContentType` returned null because the host has no `/etc/mime.types`.
- After the upgrade (JDK 17): the same 12 tests ran and all 12 pass. Neither former failure was fixed by a test change:
  - Spring 6 checks conditional requests (`checkNotModified`) at second precision.
  - JDK 9+ `Files.probeContentType` falls back to the JDK's built-in MIME map.
- Name mapping: the report file is still `TEST-com.nurkiewicz.download.DownloadControllerSpec.xml` in `target/surefire-reports`, and all 12 test names are identical. Surefire 3 on the JUnit Platform writes the `classname` attribute as Spock's display name `DownloadControllerSpec` instead of `com.nurkiewicz.download.DownloadControllerSpec`. Each test maps one-to-one onto the same method.
- Application startup: `MainApplication` starts on JDK 17. `GET /download/{uuid}/logback.xml` returns 200, `GET /download/{uuid}` returns 301, and `/actuator/health` returns 200.

## Changes

- `.mvn/wrapper/maven-wrapper.properties`: Maven 3.9.8 -> 3.9.16. The file has no `distributionSha256Sum`.
- `pom.xml`:
  - Spring Boot parent 1.2.3.RELEASE -> 3.5.16 (Spring Framework 6.2.19). The explicit Spring 4.1.6 / Boot 1.2.3 versions were removed so the Boot BOM manages them, and the unused `spring.version` property was dropped.
  - maven-compiler-plugin 3.0 -> 3.14.1 with `<release>17</release>`.
  - gmavenplus-plugin 1.5 -> 4.3.1. The goal `testCompile` is renamed `compileTests`.
  - `org.codehaus.groovy:groovy-all:2.4.3` -> `org.apache.groovy:groovy` 4.0.32 (Boot-managed).
  - spock-core / spock-spring 1.0-groovy-2.4 -> 2.4-groovy-4.0.
  - commons-io 2.4 -> 2.22.0; commons-codec 1.10 -> 1.18.0 (managed); guava 18.0 -> 33.8.0-jre; cglib-nodep 3.1 -> 3.3.0.
  - `tomcat.version` 10.1.59 and `jackson-bom.version` 2.21.10 overrides, to fix published CVEs in the versions Boot 3.5.16 manages.
- `src/main/resources/logback.xml`: Logback 1.5 rejects an unnamed appender nested in `<root>`. The appender is now named `CONSOLE` and referenced with `appender-ref`. Pattern and levels are unchanged.
- `src/test/java/org/springframework/web/filter/Sha512ShallowEtagHeaderFilter.java`: Spring 5+ removed `generateETagHeaderValue(byte[])` from `ShallowEtagHeaderFilter`. The class now overrides `generateETagHeaderValue(InputStream, boolean)`, which delegates to the kept `generateETagHeaderValue(byte[])` method.
- `src/test/groovy/.../DownloadControllerTest.groovy`: `TEXT_FILE` is no longer `final`. Groovy 4 constant-folds a `static final String` initializer at compile time, which froze a random UUID from compile time and made 11 tests return 404.

## Breaking changes

- Actuator: Boot 1.2 exposed `/health`, `/env`, `/beans` and the other endpoints at the root path. Boot 3 serves them under `/actuator` and exposes only `health` over HTTP by default. This is the secure default, so the old exposure was not restored.
- `MainApplication` still uses `new Integer("1234")`. This is deprecated for removal (compile warning only) and is unchanged.

## Skipped updates

- Spring Framework 6.2.19 has CVE-2026-47890 and CVE-2026-47884 (both CRITICAL, spring-webmvc) and CVE-2026-59281 (MEDIUM, spring-web). The scanner lists no 6.2.x fix; the fixes are only in Spring Framework 7.x (Spring Boot 4), which is outside this transformation. See the Spring Boot 4 follow-up below.
- The pre-existing duplicate `spring-test` dependency declaration (Maven model warning) was left as is.
- The `http://repo.spring.io/milestone/` repository entry was left unchanged. Maven 3.9 blocks HTTP repositories and the project does not need it.
- Jakarta: the sources have no `javax.*` imports and no exclusions, so nothing needed migrating.
- Not present in the project, so not applicable: database/ORM (Group 3), Spring Security, Swagger, Ehcache, Spring Cloud Netflix, Lombok, Mockito, Kotlin.

## Resolved Jackson version

- `download-server`: jackson-databind / jackson-core 2.21.10 (`jackson-bom.version` override; Boot 3.5.16 manages 2.21.4, which has HIGH CVEs fixed in 2.21.7). Confirmed with `mvn dependency:tree`.

## Spring Boot 4 follow-up

Spring Boot 3.5 is the last 3.x line (OSS support ended 2026-06-30; commercial support runs to 2032-06-30). Moving to Spring Boot 4.x (Spring Framework 7, Jakarta EE 11, Jackson 3) is a separate migration, and it is also needed to pick up the Spring Framework 7.x CVE fixes listed above.

## Environment prerequisites

- JDK 8 (`/opt/jdk/8`) for the baseline and JDK 17 (`/opt/jdk/17`) for the target build. Both were already installed on the host.
- Maven 3.9.16, downloaded by the Maven wrapper (`mvnw`).
- No database, external service or other host tool is needed.
