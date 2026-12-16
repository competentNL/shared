# CompetentNL Shared Library

Shared Spring Boot auto-configuration, observability, logging, startup diagnostics, and JPA utilities for CompetentNL (`nl.uwv.cnl.*`) applications.

## Requirements

- **Java:** 25
- **Spring Boot:** 4.2.x

## Installation

Artifacts are published to GitHub Packages under `competentNL/shared`.

### 1. Configure GitHub Packages authentication

Add your GitHub credentials (a Personal Access Token with `read:packages`) to `~/.m2/settings.xml`:

```xml
<settings>
    <servers>
        <server>
            <id>github</id>
            <username>YOUR_GITHUB_USERNAME</username>
            <password>YOUR_GITHUB_TOKEN</password>
        </server>
    </servers>
</settings>
```

### 2. Add the repository and dependency in `pom.xml`

```xml
<repositories>
    <repository>
        <id>github</id>
        <url>https://maven.pkg.github.com/competentNL/shared</url>
    </repository>
</repositories>

<dependencies>
    <dependency>
        <groupId>nl.uwv.cnl</groupId>
        <artifactId>shared</artifactId>
        <version>0.0.1-SNAPSHOT</version>
    </dependency>
</dependencies>
```

### Release

To publish a new release to GitHub Packages, tag the code with a `v`-prefixed version that matches the version in `pom.xml` (without the `-SNAPSHOT` suffix) and push the tag. For example, if `pom.xml` specifies `<version>1.0.3-SNAPSHOT</version>`, create and push tag `v1.0.3`:

```bash
git tag v1.0.3
git push origin v1.0.3
```

Pushing a `v*.*.*` tag triggers [`.github/workflows/publish.yml`](.github/workflows/publish.yml), which builds and publishes the release artifact to GitHub Packages and bumps `pom.xml` on `main` to the next `-SNAPSHOT` version.

## Optional Dependencies & Auto-Configuration

All feature-specific dependencies (`web`, `data-jpa`, `aspectjweaver`, `opentelemetry`) are declared `<optional>true</optional>`. Features automatically activate via Spring Boot auto-configuration only when the corresponding dependencies (and required profiles/properties) are present in the consuming application:

| Feature | Required consumer dependencies | Active by default? |
|---|---|---|
| Startup `GitInfoLogger` & `PropertyLogger` | Core Spring Boot | Yes (via `META-INF/spring.factories`) |
| Hibernate entity-change transaction logging | `spring-boot-starter-data-jpa` | Yes |
| AOP method call logging (`@LogMethodCall` / all public methods) | `org.aspectj:aspectjweaver` (or `spring-boot-starter-aspectj` / `data-jpa`) | No (`cnl.aop.logging.enabled=true`) |
| HTTP request header size logging filter | `spring-boot-starter-web` (Servlet) | No (`cnl.log.request.enabled=true`) |
| OpenTelemetry JDBC `DataSource` wrapping | `spring-boot-starter-opentelemetry` + `opentelemetry-jdbc` | When profile `observability` is active |
| OpenTelemetry Logback appender installer | `spring-boot-starter-opentelemetry` + `opentelemetry-logback-appender-1.0` | When profile `observability` is active |
| OpenTelemetry method tracing aspect | `spring-boot-starter-opentelemetry` + `aspectjweaver` | When profiles `observability` **and** `performance` are active |

## Spring Profiles

Defined in `nl.uwv.cnl.shared.util.Profiles`:

- `observability` — Enables OpenTelemetry JDBC `DataSource` wrapping and installs the Spring-managed `OpenTelemetry` instance into Logback appenders.
- `performance` — Combined with `observability`, enables `OpenTelemetryTracingAspect` to create spans for public methods on Spring stereotype beans under `nl.uwv.cnl..*` (excluding `nl.uwv.cnl.shared..*` and `..observability..*`).

## Configuration Properties

All properties ship with Spring Boot configuration metadata (`META-INF/spring-configuration-metadata.json`) for IDE autocomplete:

| Property | Default | Description |
|---|---|---|
| `cnl.aop.logging.enabled` | `false` | Enable AOP method call logging. |
| `cnl.aop.logging.all` | `false` | Log all public methods in `nl.uwv.cnl..*` (excluding `nl.uwv.cnl.shared..*`) at `DEBUG` instead of only `@LogMethodCall` methods at `INFO`. |
| `cnl.aop.logging.size` | `0` | Max length of logged return values (`0` omits results, `< 0` disables truncation). |
| `cnl.aop.logging.classes` | `[]` | Optional list of simple names, FQNs, or `*` wildcards restricting `@LogMethodCall` logging. |
| `cnl.log.request.enabled` | `false` | Log approximate total HTTP request header size for incoming servlet requests. |
| `cnl.jpa.entity-change-logging.enabled` | `true` | Log per-transaction Hibernate insert/update/delete counts on commit/rollback. |
| `cnl.observability.datasource-wrapping-enabled` | `true` | Wrap `DataSource` beans with OpenTelemetry JDBC telemetry under profile `observability`. |
| `cnl.observability.logback-appender-install-enabled` | `true` | Install `OpenTelemetry` into Logback appenders under profile `observability`. |
| `cnl.observability.tracing-aspect-enabled` | `true` | Enable `OpenTelemetryTracingAspect` under profiles `observability` & `performance`. |
| `cnl.startup.git-info.enabled` | `true` | Log build metadata from `git.properties` on startup (skipped cleanly if absent). |
| `cnl.startup.property-logger.enabled` | `true` | Log active profiles, property sources, and masked environment properties on startup. |

## Logback Configuration (`TruncatingOpenTelemetryAppender`)

To truncate oversized log messages before exporting to OpenTelemetry, configure `TruncatingOpenTelemetryAppender` in your application's `logback-spring.xml`:

```xml
<configuration>
    <springProfile name="observability">
        <appender name="OTEL" class="nl.uwv.cnl.shared.util.observability.TruncatingOpenTelemetryAppender">
            <maxMessageLength>4096</maxMessageLength>
        </appender>

        <root level="INFO">
            <appender-ref ref="OTEL" />
        </root>
    </springProfile>
</configuration>
```

## Building & Releasing

```bash
./mvnw verify
```

- **Pull requests** automatically run `mvn verify` via [`.github/workflows/ci.yml`](.github/workflows/ci.yml).
- **Pushes to `main`** publish a `-SNAPSHOT` build to GitHub Packages via [`.github/workflows/publish.yml`](.github/workflows/publish.yml).
- **Release tags** matching `v*.*.*` (e.g. `git tag v1.0.2 && git push origin v1.0.2`) automatically set the Maven version to `1.0.2`, deploy the release artifact (with `-sources` and `-javadoc` JARs) to GitHub Packages, and bump `pom.xml` on `main` to the next `-SNAPSHOT` version (e.g. `1.0.3-SNAPSHOT`).
