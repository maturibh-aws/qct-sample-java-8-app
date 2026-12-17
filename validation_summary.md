# Validation Summary

**Status: passing build**

`export JAVA_HOME=/opt/jdk/17 ...; sh ./mvnw -B -gs /opt/maven/conf/settings.xml clean verify` -> BUILD SUCCESS, 12 tests run, 0 failures, 0 errors, 0 skipped.

## Java versions

| | Version | Corretto support ends | Oracle Premier support ends |
|---|---|---|---|
| Source | Java 8 | 2030-12 | 2022-03 (Extended 2030-12) |
| Target | Java 17 (customer-specified) | 2029-10 | 2026-09 (Extended 2029-09) |

Not an AWS Lambda project (no Lambda runtime definitions found).

## Upgraded components

| Component | Before | After |
|---|---|---|
| Maven wrapper (distribution) | 3.9.8 | 3.9.16 |
| maven-compiler-plugin | 3.0 (source/target 1.8) | 3.14.1 (`release` 17) |
| gmavenplus-plugin | 1.5 (goal `testCompile`) | 4.3.1 (goal renamed `compileTests`) |
| Spring Boot (parent + starters) | 1.2.3.RELEASE | 3.5.16 |
| Spring Framework (explicit deps) | 4.1.6.RELEASE | 6.2.19 |
| Groovy | org.codehaus.groovy:groovy-all 2.4.3 | org.apache.groovy:groovy 4.0.32 (Boot managed) |
| Spock (core, spring) | 1.0-groovy-2.4 | 2.4-groovy-4.0 (JUnit Platform, Surefire 3.5.6) |
| Tomcat | Boot managed | 10.1.63 (override for CVE fixes) |
| Jackson | Boot managed | 2.21.10 (override for CVE fixes) |
| commons-io | 2.4 | 2.22.0 |
| commons-codec | 1.10 | 1.18.0 |
| Guava | 18.0 | 33.8.0-jre |
| cglib-nodep | 3.1 | 3.3.0 |

## Test comparison with baseline (JDK 8)

- Baseline: 12 executed, 2 failing:
  - `should not return file if wasn't modified recently` (expected 304, got 200: the If-Modified-Since header has second precision, the file mtime milliseconds)
  - `should return content type in response` (Content-Type null: `Files.probeContentType` returned null on JDK 8, because the host has no `/etc/mime.types`)
- After the upgrade (JDK 17): the same 12 tests ran and all passed. No tests disappeared or were skipped. On JDK 17, `probeContentType` falls back to the JDK's built-in MIME table.
- Identity mapping: on the JUnit Platform, Surefire 3 writes the Spock class to the XML `classname` attribute as `DownloadControllerSpec` (the simple name) instead of `com.nurkiewicz.download.DownloadControllerSpec`. The report file (`TEST-com.nurkiewicz.download.DownloadControllerSpec.xml`) and all 12 test names are unchanged, so the mapping is 1:1.
- Application startup was verified on JDK 17. `MainApplication` starts on embedded Tomcat. `GET /download/{uuid}/x` returns 200, `GET /download/{uuid}` returns 301 and `/actuator/health` returns 200.

## Breaking changes

- `Sha512ShallowEtagHeaderFilter` (test source): Spring 5+ removed `ShallowEtagHeaderFilter.generateETagHeaderValue(byte[])`. The class now overrides `generateETagHeaderValue(InputStream, boolean)`. That override delegates to the retained `generateETagHeaderValue(byte[])` and adds the `W/` prefix for weak ETags.
- `logback.xml`: Logback 1.5 rejects an unnamed `<appender>` nested inside `<root>`. The appender is now defined as `CONSOLE` (same class and pattern) and referenced from `<root>` with `<appender-ref>`.
- `DownloadControllerTest.groovy`: the Groovy 4 compiler constant-folded `private static final String TEXT_FILE = '/download/' + FileExamples.TXT_FILE_UUID + ...`. That inlined a random UUID generated at compile time. The field is now `private static String`, so it is evaluated at runtime. The tests' assertions are unchanged.
- Actuator endpoints are now under `/actuator/*` and only `health` is exposed by default. This is the Spring Boot 2+ default; the project has no actuator configuration.

## Skipped updates / known issues

- Spring Framework 6.2.19 is the newest published 6.2.x release, and it has known CVEs with no 6.x fix in the CVE database:
  - CVE-2026-47890 (CRITICAL, spring-webmvc: SSE fragment rendering)
  - CVE-2026-47884 (CRITICAL, spring-webmvc: XsltView path limitation)
  - CVE-2026-59281 (MEDIUM, spring-web: EscapedErrors XSS)

  The fixes are in Spring Framework 7.0.9+ (Spring Boot 4), which is out of scope. This application does not use SSE fragment rendering, XsltView or EscapedErrors.
- The `http://repo.spring.io/milestone/` repository declaration is unchanged. Maven 3.8+ blocks it as an HTTP repository, and all artifacts resolve from Maven Central.
- The `spock-spring` exclusion of `org.codehaus.groovy:groovy-all` and the `spring-boot-starter-test` exclusion of `spring-test` are kept as they were.
- Jakarta check: no `javax.*` usage in the sources or configuration. There are no javax exclusion entries.
- Groups 3 (database/ORM) and Spring Security migration: not applicable (not present).

## Resolved Jackson version

- download-server (single module): jackson-databind/core 2.21.10 (jackson-annotations 2.21), set by the `jackson-bom.version` override.

## Spring Boot 4 follow-up

Spring Boot 3.5.x is the last 3.x line (OSS support ended 2026-06-30). A separate migration to Spring Boot 4.x (Spring Framework 7, Jakarta EE 11, Jackson 3) is recommended. It would also resolve the Spring Framework CVEs listed above.

## Environment prerequisites

- JDK 17 (`/opt/jdk/17`) for build and runtime. JDK 8 (`/opt/jdk/8`) was used only for the baseline.
- Maven 3.9.16 is downloaded automatically by `./mvnw`.
- Port 8080 was taken on the validation host, so the startup check ran with `--server.port=18089`.
