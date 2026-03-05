# JUDO CLI API - Project Documentation

## Project Overview

**Repository:** BlackBeltTechnology/judo-cli-api
**License:** Eclipse Public License 2.0 (EPL-2.0)
**Java Version:** 21
**Build System:** Maven with Maven Wrapper (`mvnw`), OSGi bundle packaging

1. Defines interface contracts (`FqnResolver`, `ModelValidator`) that connect `judo-model-cli` to JUDO metamodel implementations (ESM, PSM, ASM, RDBMS, UI)
2. Breaks circular dependencies: `judo-model-cli` depends only on this API; metamodels implement it without depending on CLI
3. Provides a high-performance bidirectional FQN caching layer (`FqnCache`) built on Guava `LoadingCache`
4. Defines structured validation error reporting via `CliValidationException`

## Directory Structure

```
judo-cli-api/
├── .github/
│   ├── workflows/              # 10 GitHub Actions workflows (build, release, etc.)
│   └── ISSUE_TEMPLATE/         # Bug, feature, documentation templates
├── .mvn/
│   ├── extensions.xml          # Maven wagon extensions
│   └── jvm.config              # JVM flags: -Xms1024m -Xmx2048m, Java module opens
├── openspec/                   # OpenSpec spec-driven development config
├── src/main/java/hu/blackbelt/judo/cli/api/
│   ├── CliValidationException.java   # Validation error container
│   ├── FqnCache.java                # Bidirectional FQN caching
│   ├── FqnResolver.java             # FQN resolution interface
│   ├── ModelValidator.java           # Validation interface
│   └── ValidationType.java          # Validation engine enum
├── mvnw / mvnw.cmd            # Maven wrapper
├── pom.xml                    # Project configuration
└── README.md                  # Comprehensive project documentation
```

## Core Modules

This is a single-module project. All source code lives in one package:

| Component | Type | Purpose |
|-----------|------|---------|
| `FqnResolver` | Interface | Bidirectional FQN↔EObject resolution, pattern matching, XMI ID support. Must be bound to an EMF `ResourceSet` before use. |
| `FqnCache` | Class | Guava-based dual-level cache (forward: FQN→EObject, reverse: EObject→FQN). Thread-safe via `ConcurrentHashMap` and `LoadingCache`. Configurable TTL via `FqnCacheExpiration` system property (default 300s). |
| `ModelValidator` | Interface | Invokes Epsilon (EVL) validation on models. Throws `CliValidationException` on failure. |
| `ValidationType` | Enum | Currently only `EPSILON`. Zeta validation was removed in JNG-6354. |
| `CliValidationException` | Exception | Carries model type, validation type, and a list of error messages. Pre-formats output for CLI display. |

## Technology Stack

### Core Technologies
- **Java 21** — source and target
- **Eclipse EMF** — EObject, EClass, ResourceSet (Ecore 2.23.0, Common 2.21.0)
- **Google Guava 33.5.0-jre** — LoadingCache with weak keys, ConcurrentHashMap
- **SLF4J 2.0.16** — Logging facade
- **OSGi** — Bundle packaging via `maven-bundle-plugin` 5.1.8

### Build & Quality
- **Maven** with Maven Wrapper (`./mvnw`)
- **flatten-maven-plugin 1.3.0** — CI-friendly `${revision}` versioning
- **Sonar** — Code quality metrics (sonar.judo.technology)
- No tests in this module — integration-tested via metamodel implementations

## Build Commands

```bash
# Standard build
./mvnw clean install

# Deploy to Judo Nexus
./mvnw -Psign-artifacts -Prelease-judong deploy

# Get current project version
./mvnw help:evaluate -Dexpression=project.version -q -DforceStdout

# Sonar analysis
./mvnw sonar:sonar -Dsonar.projectKey=judo-cli-api -Dsonar.host.url=https://sonar.judo.technology
```

### Maven Profiles

| Profile | Purpose |
|---------|---------|
| `release-judong` | Deploys to Judo Nexus snapshot/release repository |
| `sign-artifacts` | GPG signing for release artifacts |

## Key Configuration Files

| File | Purpose |
|------|---------|
| `pom.xml` | Single-module Maven config with OSGi bundle packaging |
| `.mvn/jvm.config` | JVM flags: 2GB heap, UTF-8, Java module opens for reflection |
| `.mvn/extensions.xml` | Maven wagon extensions for Nexus deployment |
| `.github/workflows/build.yml` | Primary CI: build, test, deploy, Sonar, Discord notifications |
| `.github/workflows/release.yml` | Release orchestration: develop→master promotion, version bumps |

## Development Environment

**Required:**
- Java 21 JDK
- Maven 3.x+ (or use included `./mvnw` wrapper)

**JVM configuration** (auto-applied via `.mvn/jvm.config`):
- `-Xms1024m -Xmx2048m`
- `--add-opens java.base/java.lang=ALL-UNNAMED`
- `--add-opens java.base/java.util=ALL-UNNAMED`
- `--add-opens java.base/java.time=ALL-UNNAMED`

## Git Workflow

- **Main Branch:** `develop`
- **Versioning:** `${revision}` property, currently `1.0.0-SNAPSHOT`
- **Feature branches:** `feature/JNG-{number}_Description`
- **Release branches:** `release/X.Y.Z` from `develop`
- **Commits** should reference JIRA ticket numbers (JNG-xxx)
- **CI triggers:** Push to `develop`, PRs to `develop`/`master`/`release`/`increment`

## Important Notes

1. This module exists solely to break circular dependencies between `judo-model-cli` and `judo-meta-*` modules — keep it minimal and interface-focused
2. `FqnCache` uses identity-based `CacheKey` (ResourceSet + fqnComputer) — each ResourceSet gets its own cache instance
3. Cache misses trigger an O(n) scan through the entire ResourceSet; subsequent lookups are O(1)
4. `FqnCache.reverseCache` uses weak keys so EObjects can be garbage-collected when no longer referenced
5. The `ValidationType.ZETA` and `ValidationType.BOTH` enum values were removed in JNG-6354 — only `EPSILON` remains
6. `CliValidationException` error lists are immutable (`List.copyOf()`)
7. No test sources exist in this module — all testing happens in downstream metamodel implementations

## Related Documentation

- [README.md](README.md) — Full project documentation with architecture diagrams and usage examples
