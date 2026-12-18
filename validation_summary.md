# Validation Summary

**Status:** passing build

`./mvnw -B clean verify` on JDK 17: BUILD SUCCESS. 12 tests in DownloadControllerSpec ran: 0 failures, 0 errors, 0 skipped. On the JDK 8 baseline, the same 12 tests ran with 2 failures. Both of those tests pass now.

## Java versions
- Source: Java 8 (1.8). Corretto support ends 2030-12. Oracle Extended support ends 2030-12.
- Target: Java 17. Corretto support ends 2029-10. Oracle Premier support ends 2026-09 and Extended support ends 2029-09.
- No AWS Lambda runtime in the project.

## Breaking changes
- Spring Boot 1.2.3 to 3.5.16: actuator endpoints moved from the root path (for example `/health`) to `/actuator/*`. Only `/actuator/health` is exposed over HTTP by default.
- Servlet API moved from `javax.servlet` to `jakarta.servlet` (embedded Tomcat 10.1). No application source used `javax.*`.
- Test helper `Sha512ShallowEtagHeaderFilter` (test sources) now overrides `generateETagHeaderValue(InputStream, boolean)`. Spring 6 removed the `byte[]` variant. The ETag value is unchanged: a quoted SHA-512 hex string, with a `W/` prefix only when a weak ETag is requested.
- `logback.xml`: the console appender is now named and referenced through `appender-ref`, because Logback 1.5 rejects unnamed nested appenders. The output pattern is unchanged.
- Test `DownloadControllerSpec`: the `TEXT_FILE` field is no longer `final`. Groovy 4 constant-folds `static final` String fields at compile time, which froze a random UUID into the test. Test behaviour is unchanged.

## Skipped updates
- Spring Boot 4.x / Spring Framework 7 / Jakarta EE 11 / Jackson 3: not performed. The transformation targets the last 3.x line (3.5.16). See the follow-up below.
- `cglib:cglib-nodep` 3.1 kept. It is the latest release, works on Java 17 with this build, and the cglib project is no longer maintained.
- Repository `io.spring.repo.maven.milestone` (`http://repo.spring.io/milestone/`) kept as in the baseline. No resolved artifact depends on it.
- Jakarta exclusions: none. No javax artifact exclusions are present.

## Resolved Jackson version
- download-server (single module): `com.fasterxml.jackson.core:jackson-databind` 2.21.10, set through the `jackson-bom.version` override for a published CVE fix. `tomcat.version` is also overridden to 10.1.63 for a published CVE fix.

## Spring Boot 4 follow-up
Spring Boot 3.5 is the last 3.x line. OSS support ended 2026-06-30 and commercial support runs to 2032-06-30. Moving to Spring Boot 4.x (Spring Framework 7, Jakarta EE 11, Jackson 3) is a separate migration and should be planned.

## Environment prerequisites
- JDK 8 (Amazon Corretto 1.8.0_514), used for the baseline only.
- JDK 17 (`/opt/jdk/17`), used to build and run.
- Maven 3.9.16, provided through the Maven wrapper (`./mvnw`). No separate install is needed.
