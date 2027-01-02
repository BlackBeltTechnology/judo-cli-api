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

## Code Instructions

1. First think through the problem, read the codebase for relevant files.
2. Before you make any major changes, check in with me and I will verify the plan.
3. Please every step of the way just give me a high level explanation of what changes you made.
4. Make every task and code change you do as simple as possible. We want to avoid making any massive or complex changes. Every change should impact as little code as possible. Everything is about simplicity.
5. Maintain a documentation file that describes how the architecture of the app works inside and out.
6. Never speculate about code you have not opened. If the user references a specific file, you MUST read the file before answering. Make sure to investigate and read relevant files BEFORE answering questions about the codebase. Never make any claims about code before investigating unless you are certain of the correct answer - give grounded and hallucination-free answers.
7. For implementation use TDD (Test-Driven Development): write or update tests first to define the expected behaviour, verify they fail, then write the minimal implementation to make them pass.
8. Use DRY (Don't Repeat Yourself): extract reusable logic into separate classes, utilities, or components. If the same pattern appears in multiple places, refactor it into a shared helper.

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
- **Java 21** — API and bytecode level (`<release>21</release>`); CI builds on JDK 25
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
- JDK 21 or newer (CI uses JDK 25)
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

<!-- dox-doctrine -->
## Documentation Update Protocol (WRITE discipline)

Per-directory `AGENTS.md` files form a tree. Each directory `AGENTS.md` is the
per-file record for the files in that directory. This module-root `AGENTS.md`
holds doctrine + architecture pointers only — never a per-file index.

**Keep the root lean.** This file loads into every agent turn — every byte costs
tokens on every turn. A verbose root file buries the rules the model must follow
(signal dilution) and measurably degrades adherence; a lean file keeps doctrine
salient. Default assumption: your update does NOT belong in the root — route it
by the table below.

**Route every doc update by kind:**

| Kind of update | Goes in |
|---|---|
| New file in a directory, or its per-file detail / change history | Nearest directory `AGENTS.md`. Add a `` | `<basename>` | <purpose> | `` row, path-alphabetical. |
| Data flow, protocol, architecture rationale | `docs/architecture.md` or a `docs/<topic>.md` |
| End-user / developer setup | `README.md` |
| Cross-cutting rule every agent needs every turn (rare) | this module-root `AGENTS.md` |

**Read before editing (chain walk).** Before editing a file, read the nearest
`AGENTS.md` chain root→leaf so you know the file's recorded purpose, contracts,
and change history. Do not edit blind.

**Update after editing (closeout pass).** After changing a file, update its row
in the nearest directory `AGENTS.md`: find the file's row, update its purpose in
place; if absent, add it in path-alphabetical order. New directory → scaffold
its `AGENTS.md`. One row per file. The purpose carries a one-line summary, key
exported symbols, contracts/invariants, and `See change: <id>` history.

**Row style (caveman).** Short declarative fragments. Drop articles. Subject →
verb → object, present tense. One fact per row. Prefer concrete tokens (paths,
symbols, env vars) over prose. Keep identifiers verbatim.

**Size rule — split an over-large directory `AGENTS.md` file-based.** pi
auto-injects a directory `AGENTS.md` on every turn when cwd sits at/below it, so
an over-large directory `AGENTS.md` is not supported. Split it file-based: a row
exceeding the length threshold promotes to a per-file `<File>.AGENTS.md`
sidecar carrying that file's full detail (including every `See change:`). The
sidecar is pull-only — its name is not `AGENTS.md`, so pi never auto-injects it
— yet it stays search-indexed (`agents` doc_type). The directory `AGENTS.md`
keeps a one-line summary plus a `→ see `<File>.AGENTS.md`` pointer. Rows within
the threshold stay verbatim (lossless).

## Finding docs (READ discipline)

`kb_*` tools are faster and cheaper than raw search — they return a one-line
purpose + key exports per file, not raw bytes. **This fires on the ACTION, not
the intent** — before you `grep`/`rg` for a symbol, `cat`/read a file to learn
what it does, or chase an import, the kb call goes first. It fires **even
mid-task when you already know the file**; knowing the file does not exempt you.
When your reflex is the left column, run the right column instead:

| You're about to… | Do this FIRST instead |
|---|---|
| `grep -rn "SymbolName" src/` — find where a fn / type / const lives | `kb_search --doc-type agents "SymbolName"` — tree indexes key exports per file |
| `grep -rn "feature\|topic" src/` — how does X work / where's X handled | `kb_search "feature topic"` |
| `cat` / read a file just to learn its purpose before editing | `kb agents <path>` — one-line purpose + exports + change history |
| chase imports / callers across files | `kb_neighbors <path\|heading>` |
| read one doc section in full | `kb_get <path> <section>` |

**Fall-through (explicit):** if the kb call returns nothing relevant, `rg` /
source read is allowed — then add the missing directory `AGENTS.md` row per the
WRITE discipline. kb does NOT replace grep; it goes first.

<!-- dox-check -->
## Pull request check for `AGENTS.md` rows

`.github/workflows/dox.yml` reports on a pull request: a changed file whose row was not updated, a new file in
`src/` without a row, a new source directory in `src/` without an `AGENTS.md`, and a row that names a missing file.
Files in the repository root are not checked. With `--mode warn` in the workflow it only reports, with `--mode fail`
it fails the pull request. Run it before you push: `python3 .github/scripts/check-dox.py --base origin/develop`
(`origin/master` in a repository without `develop`).

Rows still right after the change? End a commit message with an empty line and then this line:
`Dox-Unchanged: <reason>`
It counts for every unchanged row of the pull request, so read them all first.
