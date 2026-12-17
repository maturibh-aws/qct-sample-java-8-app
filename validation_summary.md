# Validation Summary

**Status: passing build** (`./mvnw -B clean verify` on JDK 17: BUILD SUCCESS, 12 tests run, 0 failures, 0 errors, 0 skipped)

## Java versions
- Source: Java 8 (Corretto 8 support ends 2030-12)
- Target: Java 17 (Corretto 17 support ends 2029-10; Oracle Premier 2026-09, Extended 2029-09)
- Not deployed to AWS Lambda (no Lambda runtime identifiers in the project).

## Baseline vs. result (DownloadControllerSpec, target/surefire-reports)
| | Baseline (JDK 8, Boot 1.2.3) | Result (JDK 17, Boot 3.5.16) |
|---|---|---|
| Executed | 12 | 12 |
| Failed | 2 | 0 |

Baseline failures (both now pass):
- `should not return file if wasn't modified recently`: 200 instead of 304. Cause: file mtime has sub-second precision while the HTTP date has whole seconds, so `FileSystemPointer.modifiedAfter` returned false. Spring 6 now does the `If-Modified-Since` check itself, comparing whole seconds, so it returns 304.
- `should return content type in response`: Content-Type was null. Cause: on JDK 8, `Files.probeContentType` returns null when the host has no `/etc/mime.types`. JDK 17 falls back to its built-in table and returns `text/plain`.

Test identity mapping: Spock 2 on the JUnit Platform writes the `classname` as the spec's display name `DownloadControllerSpec`. JUnit 4 used the fully qualified name `com.nurkiewicz.download.DownloadControllerSpec`. There is one spec class in the report directory, and all 12 test names are identical, so each test maps one-to-one.

Runtime smoke test (JDK 17): the app started. `GET /download/{uuid}/logback.xml` returned 200 with an ETag and a Content-Type. `GET /download/{uuid}` returned 301 to `/download/{uuid}/logback.xml`. `GET /actuator/health` returned 200.

## Changes
- `pom.xml`:
  - `spring-boot-starter-parent` 1.2.3.RELEASE → 3.5.16, which brings Spring Framework 6.2.19.
  - The explicit Spring 4.1.6 and Boot 1.2.3 dependency versions are removed. The Boot BOM now manages them.
  - `java.version` set to 17.
  - `maven-compiler-plugin` 3.0 → 3.14.0 with `<release>17</release>`.
  - `gmavenplus-plugin` 1.5 → 4.3.1. Its `testCompile` goal was renamed to `compileTests`.
  - Spock 1.0-groovy-2.4 → 2.4-groovy-4.0.
  - `org.codehaus.groovy:groovy-all` 2.4.3 → `org.apache.groovy:groovy` (Boot-managed 4.0.x).
  - commons-io 2.4 → 2.22.0, commons-codec 1.10 → 1.23.0, guava 18.0 → 33.8.0-jre, cglib-nodep 3.1 → 3.3.0.
- `FileSystemPointer`: `Files.hash(File, HashFunction)` was removed from Guava. It is replaced by `Files.asByteSource(target).hash(...)`, which produces the same SHA-512 value.
- `logback.xml`: Logback 1.5 rejects an unnamed appender nested inside `<root>`. The same console appender is now declared with a name and referenced through `appender-ref`. Pattern and levels are unchanged.
- Test `Sha512ShallowEtagHeaderFilter`: Spring 6 replaced `generateETagHeaderValue(byte[])` with `generateETagHeaderValue(InputStream, boolean)`. The override now uses the new signature and computes the same SHA-512 ETag.
- Test `DownloadControllerSpec`: `TEXT_FILE` is now `static` instead of `static final`. Groovy 4 folds `static final String` initializers at compile time, so a random UUID generated during compilation was baked into the class file.

## Breaking changes
- Actuator endpoints moved under `/actuator/*`. Only `health` is exposed over HTTP by default (Boot 1.x exposed `/health`, `/env`, `/beans` and others at the root). The old broad exposure was not restored because it would weaken security.
- The protected method `Sha512ShallowEtagHeaderFilter.generateETagHeaderValue` (test sources) changed signature, because Spring 6 removed the overridden method.
- `If-Modified-Since` handling is now done by Spring at whole-second precision (see the baseline failure above).

## Skipped updates
- None. Groups 2 to 4 have nothing to migrate:
  - No `javax.*` APIs, servlet, JPA or validation usage. The Jakarta scan of `src/` and `pom.xml` found no `javax.` references and no `META-INF/services` files.
  - No database, ORM or Spring Security.
  - No Lombok, Kotlin or Gradle.
  - No JUnit 4 tests, so `junit-vintage-engine` is not needed. Spock 2 runs on the JUnit Platform.
- Retained as is:
  - The duplicate `spring-test` declaration (this warning already appeared at baseline).
  - The `http://repo.spring.io/milestone/` repository entry, which is not used for resolution.
  - The obsolete `org.codehaus.groovy:groovy-all` exclusion on `spock-spring`, which is harmless.
  - `new Integer("1234")` in `MainApplication`, which is deprecated but still compiles on 17.

## Jackson
- Single module `download-server`: jackson-databind 2.21.4 and jackson-core 2.21.4, managed by the Spring Boot 3.5.16 BOM.

## Security
- guava 18.0 had CVE-2026-102554 (HIGH), CVE-2023-2976, CVE-2018-10237 and CVE-2020-8908. Version 33.8.0-jre has no known CVEs.

## Spring Boot 4 follow-up
Spring Boot 3.5 is the last 3.x line (OSS support ended 2026-06-30). Moving to Spring Boot 4.x (Spring Framework 7, Jakarta EE 11, Jackson 3) is a separate migration and was not done here.

## Environment prerequisites
- JDK 17 (`/opt/jdk/17`) for build and runtime. JDK 8 was used only for the baseline.
- Maven 3.9.16 through the Maven wrapper (`./mvnw`). No other host-level installs are needed.
