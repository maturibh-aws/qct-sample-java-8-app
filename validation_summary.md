# Validation Summary

**Status: passing build**

Build: `./mvnw -B -gs /opt/maven/conf/settings.xml clean verify` on JDK 17. Result: BUILD SUCCESS. 12 tests ran, 0 failed, 0 skipped.

## Java versions
- Source: Java 8 (`source/target 1.8`). Corretto 8 support ends 2030-12.
- Target: Java 17 (`release 17`, `java.version=17`). Corretto 17 support ends 2029-10. Oracle Premier support ends 2026-09, Extended support ends 2029-09.
- This is not an AWS Lambda project, so there are no Lambda runtimes to change.

## Test comparison with the baseline
- Baseline run (JDK 8): 12 tests ran in `TEST-com.nurkiewicz.download.DownloadControllerSpec.xml` and 2 failed:
  - `should not return file if wasn't modified recently`: the If-Modified-Since header has whole-second precision, but the file's modified time has millisecond precision.
  - `should return content type in response`: `Files.probeContentType` returns null on JDK 8 because the host has no `/etc/mime.types`.
- After the upgrade (JDK 17): the same 12 tests ran and all passed, so there are no regressions. Both baseline failures now pass:
  - Spring 6 runs its own `checkNotModified` check, which compares at second precision.
  - JDK 9+ `probeContentType` falls back to its built-in MIME table.
- Test name mapping: the report file and the testsuite name `com.nurkiewicz.download.DownloadControllerSpec` are unchanged, and so are all 12 test names. Spock 2 on the JUnit Platform now reports the `classname` attribute as the simple name `DownloadControllerSpec` instead of `com.nurkiewicz.download.DownloadControllerSpec`. Each test maps to exactly one test in the same report file.
- Startup check: the app was started with `java -cp target/classes:<runtime cp> com.nurkiewicz.download.MainApplication --server.port=18089`. It logged `Started MainApplication`, and `GET /download/<uuid>/logback.xml` returned 200 with ETag, Last-Modified and Content-Type headers.

## Changes made
- Maven wrapper: 3.9.8 to 3.9.16.
- maven-compiler-plugin: 3.0 to 3.15.0, using `<release>17</release>`.
- gmavenplus-plugin: 1.5 to 4.3.1. The goal `testCompile` was renamed to `compileTests`.
- Spring Boot parent: 1.2.3.RELEASE to 3.5.16 (Spring Framework 6.2.19).
  - The pinned Spring 4.1.6 and Boot 1.2.3 versions were removed so the Boot BOM manages them.
  - The unused `spring.version` property was removed.
- Groovy: `org.codehaus.groovy:groovy-all:2.4.3` replaced by `org.apache.groovy:groovy` 4.0.32, managed by Boot.
- Spock: `spock-core` and `spock-spring` 1.0-groovy-2.4 to 2.4-groovy-4.0.
  - The old `org.codehaus.groovy:groovy-all` exclusion was removed because the artifact is no longer pulled in.
- commons-io: 2.4 to 2.22.0.
- commons-codec: 1.10 to 1.18.0, managed by Boot.
- `logback.xml`: logback 1.5 rejects an appender with no name nested inside `<root>`. The appender is now a top-level `CONSOLE` appender, referenced with `<appender-ref>`. The pattern and logger levels are unchanged.
- Test `Sha512ShallowEtagHeaderFilter`: Spring 5+ replaced `generateETagHeaderValue(byte[])` with `generateETagHeaderValue(InputStream, boolean)`. The override was changed to the new signature and still produces a quoted SHA-512 ETag (with `W/` when weak).
- Test `DownloadControllerSpec`: the private field `TEXT_FILE` is no longer `final`.
  - The Groovy 4 compiler inlined the `static final` String and initialised `FileExamples` inside the compiler JVM.
  - That baked a different random UUID into the class, so requests returned 404.

## Breaking changes
none. No public API, REST response shape or URL was changed.

## Jakarta check
- No `javax.*` imports or settings are left in `src/` or `pom.xml`.
- There are no javax exclusions to keep.

## Skipped updates (with reasons)
- **`com.google.guava:guava` 18.0, kept.** It works on Java 17, but it has known vulnerabilities:
  - CVE-2026-102554 (HIGH)
  - CVE-2023-2976 (MEDIUM)
  - CVE-2018-10237 (MEDIUM)
  - CVE-2020-8908 (LOW)

  Newer Guava removes `Files.hash(File, HashFunction)`, which `FileSystemPointer` uses, so upgrading is an API change beyond Java-17 compatibility. Recommended follow-up: upgrade to 33.x and replace the call with `Files.asByteSource(target).hash(Hashing.sha512())`.
- **`cglib:cglib-nodep` 3.1, kept.** Nothing in the code calls it, and it is not needed by Spock 2 (which uses Byte Buddy).
- **Group 3 (database/ORM), Spring Security, Swagger, Ehcache, Spring Cloud:** none of these are in the project, so they were not applicable.
- **Spring Framework 6.2.19** has CVE-2026-47890 (CRITICAL), CVE-2026-47884 (CRITICAL) and CVE-2026-59281 (MEDIUM). Per the CVE database, no fix exists on the 6.2 line; the fix is in Spring Framework 7.0.9, which needs Spring Boot 4. Impact for this app: none of its code uses SSE fragment rendering, XsltView or EscapedErrors.

## Resolved Jackson version
- download-server: `jackson-databind` / `jackson-core` 2.21.10 and `jackson-annotations` 2.21.
- This comes from a `jackson-bom.version` override. The Boot-managed 2.21.4 has published CVEs; 2.21.10 has none known.

## Spring Boot 4 follow-up
Spring Boot 4.x (Spring Framework 7, Jakarta EE 11, Jackson 3) is a separate migration and was not done here. It is the route to the Spring Framework 7.0.9 CVE fixes listed above. Spring Boot 3.5 open-source support ended 2026-06-30; commercial support runs to 2032-06-30.

## Environment prerequisites
- JDK 17 at `/opt/jdk/17`, used for the build. JDK 8 at `/opt/jdk/8` was used only for the baseline.
- Maven 3.9.16, downloaded by the Maven wrapper (`mvnw`).
- No databases, CLIs or other host installs are required.
