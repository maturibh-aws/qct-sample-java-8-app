# Validation Summary

**Status: passing build**

Build command (JDK 17): `./mvnw -B -gs /opt/maven/conf/settings.xml clean verify` -> BUILD SUCCESS, 12 tests run, 0 failures, 0 errors, 0 skipped.

## Java versions
- Source: Java 8 (Corretto 8 support ends 2030-12; Oracle Extended support ends 2030-12)
- Target: Java 17 (Corretto 17 support ends 2029-10; Oracle Premier ends 2026-09, Extended 2029-09). The customer asked for this target.
- Not deployed to AWS Lambda (there are no Lambda runtime definitions to update).

## Test comparison against baseline (JDK 8, before the upgrade)
- Baseline: 12 tests ran in `target/surefire-reports` / `DownloadControllerSpec`. 2 failed:
  - `should not return file if wasn't modified recently` (expected 304, got 200)
  - `should return content type in response` (`Files.probeContentType` returned null on the host)
- After the upgrade: the same 12 tests ran and all 12 passed, including the 2 that failed at baseline. No test went missing or was skipped.
- Name mapping: Spock 2 on the JUnit Platform reports the testcase `classname` as `DownloadControllerSpec` instead of `com.nurkiewicz.download.DownloadControllerSpec`. The report file (`TEST-com.nurkiewicz.download.DownloadControllerSpec.xml`) and all 12 test names are unchanged, so each test maps one-to-one.
- Application start: on JDK 17, `MainApplication` started embedded Tomcat, and `GET /download/{uuid}/logback.xml` returned 200 with an ETag.

## Version changes
| Item | Before | After |
|---|---|---|
| Maven wrapper distribution | 3.9.8 | 3.9.16 |
| maven-compiler-plugin | 3.0 (source/target 1.8) | 3.14.1 (`release` 17, `java.version` 17) |
| spring-boot-starter-parent / starters | 1.2.3.RELEASE | 3.5.16 |
| Spring Framework (explicit spring-* deps) | 4.1.6.RELEASE | 6.2.19 (managed by Boot) |
| Groovy | org.codehaus.groovy:groovy-all 2.4.3 | org.apache.groovy:groovy 4.0.32 (managed by Boot) |
| Spock (core, spring) | 1.0-groovy-2.4 | 2.4-groovy-4.0 |
| gmavenplus-plugin | 1.5 (`testCompile`) | 4.3.1 (`compileTests`) |
| Guava | 18.0 | 33.8.0-jre |
| commons-io | 2.4 | 2.22.0 |
| commons-codec | 1.10 | 1.23.0 |
| cglib-nodep | 3.1 | 3.3.0 |
| Jackson (`jackson-bom.version` override) | Boot-managed 2.21.4 | 2.21.10 (fixes CVEs in 2.21.4) |
| Tomcat (`tomcat.version` override) | Boot-managed 10.1.55 | 10.1.63 (fixes CVEs in 10.1.55) |
| Spring milestone repository URL | http:// | https:// (same repository) |

## Code and configuration changes
- `MainApplication.java`: `new Integer("1234")` (deprecated for removal) became `Integer.valueOf("1234")`.
- `logback.xml`: the appender is now named and referenced through `appender-ref`, because Logback 1.5 rejects an unnamed appender nested inside `<root>`. The log pattern and levels are unchanged.
- `Sha512ShallowEtagHeaderFilter.java` (test): now overrides the Spring 5+ hook `generateETagHeaderValue(InputStream, boolean)`. The old `generateETagHeaderValue(byte[])` method is kept and called from the new one.
- `DownloadControllerTest.groovy` (test): `TEXT_FILE` now uses `FileExamples.TXT_FILE_UUID.toString()`. Groovy 4 folded the old `static final String` concatenation into a constant at compile time. That froze a random UUID created in the compiler's JVM, so the spec requested a different UUID than the stub expected. The test logic is unchanged.

## Breaking changes
- None to the public API, REST paths or response shapes.
- `HttpMethod` is a class rather than an enum in Spring 6. The `==` comparison in `ExistingFile` still works because Spring resolves the standard methods to their singleton constants.

## Jakarta check
- No `javax.*` imports, configuration or service-loader files are in `src`. Nothing needed migrating, and there are no retained javax exclusions.

## Skipped updates / remaining issues
- **Known CVEs with no 6.2.x fix:** `spring-webmvc` 6.2.19 has CVE-2026-47890 (CRITICAL, SSE stream corruption when rendering fragments) and CVE-2026-47884 (CRITICAL, path limitation in XsltView). `spring-web` 6.2.19 has CVE-2026-59281 (MEDIUM, XSS via EscapedErrors). 6.2.19 is the newest 6.2.x release. The suggested fixed version is 7.0.9, which needs Spring Boot 4 (see follow-up). The application does not use SSE fragment rendering, XsltView or EscapedErrors.
- The duplicate `spring-test` dependency declaration from the original pom is left as it was. It only produces a Maven warning.

## Resolved Jackson version
- download-server (single module): jackson-databind 2.21.10, jackson-core 2.21.10, jackson-annotations 2.21 (Jackson 2.x).

## Spring Boot 4 follow-up
- Spring Boot 3.5.x is the last 3.x line (OSS support ended 2026-06-30). Moving to Spring Boot 4.x (Spring Framework 7, Jakarta EE 11, Jackson 3) is a separate migration and was not done here. It is also needed to clear the Spring Framework CVEs listed above.

## Environment prerequisites
- JDK 17 (`/opt/jdk/17`) for building and testing; JDK 8 (`/opt/jdk/8`) was used only for the baseline.
- Maven 3.9.16, provided by the Maven wrapper.
- Network access to Maven Central through the configured proxy (`/opt/maven/conf/settings.xml`).
- No databases or other host tools are needed.
