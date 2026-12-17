# Validation Summary

**Status: passing build**

Build command (JDK 17): `./mvnw -B -gs /opt/maven/conf/settings.xml clean verify` -> BUILD SUCCESS, 12 tests run, 0 failures, 0 errors, 0 skipped.

## Java versions

| | Version | Corretto support ends | Oracle Premier / Extended |
|---|---|---|---|
| Source | Java 8 | 2030-12 | 2022-03 / 2030-12 |
| Target | Java 17 (requested by customer) | 2029-10 | 2026-09 / 2029-09 |

No AWS Lambda deployment descriptors (SAM, CDK, CloudFormation, Terraform, serverless.yml) are present, so no runtime ids were changed.

## Changes

| Item | Before | After |
|---|---|---|
| Maven wrapper distribution | 3.9.8 | 3.9.16 |
| maven-compiler-plugin | 3.0 (source/target 1.8) | 3.16.0 (`release` 17, `java.version` 17) |
| gmavenplus-plugin | 1.5 (`testCompile`) | 4.3.1 (`compileTests`, the renamed goal) |
| Spring Boot parent and starters | 1.2.3.RELEASE | 3.5.16 |
| Spring Framework modules | 4.1.6.RELEASE (explicit) | 6.2.19 (managed by the Boot BOM) |
| Groovy | org.codehaus.groovy:groovy-all 2.4.3 | org.apache.groovy:groovy-all 4.0.32 (pom) |
| Spock (core, spring) | 1.0-groovy-2.4 | 2.4-groovy-4.0 |
| commons-io | 2.4 | 2.22.0 |
| commons-codec | 1.10 | Boot-managed (1.18.x) |
| guava | 18.0 | 33.8.0-jre |
| cglib-nodep | 3.1 | 3.3.0 |
| Surefire | 2.17 (implicit) | 3.5.6 (from the Boot parent; JUnit Platform) |

I also changed these files:
- `src/main/resources/logback.xml`: Logback 1.5 rejects an unnamed appender nested inside `<root>`, so the app would have had no console output. The appender is now declared as `CONSOLE` and referenced with `<appender-ref>`. The pattern and the logger levels are the same as before.
- `src/test/java/org/springframework/web/filter/Sha512ShallowEtagHeaderFilter.java`: Spring 5 and later replaced `generateETagHeaderValue(byte[])` with `generateETagHeaderValue(InputStream, boolean)`. The override now uses the new signature and still uses a SHA-512 hash, adding the `W/` prefix when the ETag is weak.
- `src/test/groovy/.../DownloadControllerTest.groovy`: Groovy 4 folded `private static final String TEXT_FILE` into a constant at compile time. That froze the random UUID from `FileExamples.TXT_FILE_UUID` into the class file (confirmed with `javap`), so the test requested a UUID that did not exist at runtime and got 404. I removed `final` so the value is computed at runtime. All test methods and assertions are unchanged.

## Test comparison with baseline

The baseline was run on JDK 8 before any edit, with reports kept outside the repository. 12 tests ran and 2 failed:
- `should not return file if wasn't modified recently`: expected 304, got 200, because the file modification time has millisecond precision and the HTTP date has second precision.
- `should return content type in response`: `Content-Type` was null because on JDK 8 `Files.probeContentType` returns null when the host has no `/etc/mime.types`.

On JDK 17 the same 12 tests ran and all passed, including both baseline failures. No test disappeared or was skipped.

Mapping between the reports: both runs wrote the same report file, `TEST-com.nurkiewicz.download.DownloadControllerSpec.xml`, with the same 12 test names. Only the `classname` attribute differs: `com.nurkiewicz.download.DownloadControllerSpec` before, `DownloadControllerSpec` after, because Spock 2 on the JUnit Platform reports the short class name. Each test maps one to one, and I checked the mapping against the spec source.

App startup check: `spring-boot:run` on JDK 17 started `MainApplication`. `GET /download/{uuid}/logback.xml` returned 200 with an ETag and Content-Type, and `GET /actuator/health` returned 200.

## Jakarta check

`grep -rn "javax\." src` finds nothing. The sources never used javax EE APIs and there are no `META-INF/services/javax.*` files. No javax exclusions remain in the build.

## Breaking changes

- Spring Boot 1.2 to 3.5 changes actuator endpoints: they are now under `/actuator`, and only `health` is exposed over HTTP by default.
- Logback configuration was restructured as described above. The logging output is unchanged.

## Skipped updates

- The `io.spring.repo.maven.milestone` repository (`http://repo.spring.io/milestone/`) is left unchanged. It is not needed, because all artifacts resolve from Maven Central. I suggest removing it or switching it to HTTPS.
- `MainApplication` still has `new Integer("1234")`. On Java 17 it only causes a "deprecated for removal" compiler warning, and I left the application code alone because the change is not required.
- The duplicate `spring-test` dependency declaration was already in the original pom. It is unchanged and only produces a Maven warning.

## Resolved Jackson version

- `download-server` (only module): `com.fasterxml.jackson.core:jackson-databind` 2.21.4, managed by Spring Boot 3.5.16 (stays on 2.x and is at least 2.18).

## Spring Boot 4 follow-up

Spring Boot 3.5 is the last 3.x line. Open-source support ended 2026-06-30 and commercial support runs to 2032-06-30. Moving to Spring Boot 4.x (Spring Framework 7, Jakarta EE 11, Jackson 3) is a separate migration and was not done here.

## Environment prerequisites

- JDK 17 at `/opt/jdk/17` for the build; JDK 8 at `/opt/jdk/8` was used only for the baseline. Both were already installed.
- The build tool is the Maven 3.9.16 wrapper, downloaded automatically by `mvnw`.
- No database, container or other host tool is needed.
