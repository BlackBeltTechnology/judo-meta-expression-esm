# JUDO Expression ESM Adapter - Project Documentation

## Project Overview


**Repository:** BlackBeltTechnology/judo-meta-expression-esm
**License:** Eclipse Public License 2.0 (EPL-2.0)
**Java Version:** 21
**Build System:** Maven 3.9.4+ with Tycho 4.0.13 for Eclipse/OSGi plugin builds

1. Bridges the JUDO Expression metamodel with the Entity Service Model (ESM) metamodel, enabling expression evaluation over ESM-based models
2. Provides `EsmModelAdapter` that implements the `ModelAdapter` interface to translate ESM types, attributes, references, and generalizations into the expression engine's type system
3. Provides `EsmMeasureProvider` that implements `MeasureProvider` to resolve measures, units, and duration types from ESM measure models
4. Provides `ExpressionValidatorOnEsm` for validating expression models against ESM context
5. Packaged as OSGi bundles and Eclipse features for deployment via P2 repositories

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
judo-meta-expression-esm/
├── adapter-esm/                  # Core Eclipse plugin — adapter implementation
├── adapter-esm-test/             # Unit tests for the adapter
├── builder-jql-esm-test/         # JQL expression builder tests on ESM
├── feature-adapter-esm/          # Eclipse feature packaging (P2)
├── feature-builder-jql-esm/      # Eclipse feature packaging for JQL builder (P2)
├── osgi-itest/                   # OSGi integration tests (Pax Exam + Karaf)
├── site/                         # Maven site generation
├── .github/workflows/            # CI/CD (GitHub Actions)
├── logback-test.xml              # Shared test logging config
├── pom.xml                       # Parent POM
└── mvnw / mvnw.cmd              # Maven wrapper
```

## Core Modules

### Adapter Layer

| Module | Type | Purpose |
|--------|------|---------|
| `adapter-esm/` | Eclipse Plugin | Core implementation: `EsmModelAdapter`, `EsmMeasureProvider`, `ExpressionValidatorOnEsm` in package `hu.blackbelt.judo.meta.expression.adapters.esm` |

### Test Modules

| Module | Type | Purpose |
|--------|------|---------|
| `adapter-esm-test/` | JUnit 5 | Tests `EsmModelAdapter` type resolution, measure handling, collection references, generalizations, and attribute/reference lookup |
| `builder-jql-esm-test/` | JUnit 5 | Tests JQL expression parsing and building over ESM models — constants, arithmetic, navigation, derived expressions |
| `osgi-itest/` | Integration | Verifies OSGi bundle resolution and runtime behavior using Pax Exam 4.13.5 in Apache Karaf 4.4.7 container |

### Packaging Modules

| Module | Type | Purpose |
|--------|------|---------|
| `feature-adapter-esm/` | Eclipse Feature | P2 repository packaging for the adapter plugin |
| `feature-builder-jql-esm/` | Eclipse Feature | P2 repository packaging for the JQL builder |
| `site/` | Maven Site | Documentation site generation |

## Technology Stack

### Core Technologies
- **Eclipse Modeling Framework (EMF) 2.21+** — metamodel infrastructure, ResourceSet-based model loading
- **Xtext 2.39.0 / Xtend 2.39.0** — language infrastructure and code generation
- **OSGi** — modular runtime; bundles use lazy activation policy
- **Lombok 1.18.34** — boilerplate reduction (`@Slf4j`, builder patterns)

### JUDO Metamodel Dependencies
- `judo-meta-expression` — Expression metamodel (TypeName, MeasureName, NumericExpression, ReferenceSelector, etc.)
- `judo-meta-esm` — Entity Service Model (Class, Primitive, EnumerationType, TransferObjectType, Measure, Unit, etc.)
- `judo-meta-jql` — JUDO Query Language metamodel for JQL expression parsing
- `judo-meta-measure` — Measures and units metamodel

### Build & Quality
- Maven 3.9.4+ with Maven wrapper (`./mvnw`)
- Tycho 4.0.13 for Eclipse plugin builds
- JUnit 5 (Jupiter) for unit tests
- Hamcrest for assertion matchers
- Pax Exam 4.13.5 + Karaf 4.4.7 for OSGi integration tests
- JaCoCo 0.8.12 for code coverage
- SonarQube for code analysis
- SLF4J 2.0.16 + Logback 1.5.12 for logging

## Build Commands

Maven wrapper is included (`./mvnw`):

```bash
# Full build (compile, test, package, install)
./mvnw clean install

# Skip tests
./mvnw clean install -DskipTests

# Run all tests
./mvnw test

# Run a single test class
./mvnw test -pl adapter-esm-test -Dtest=EsmModelAdapterTest

# Run a specific test module
./mvnw test -pl builder-jql-esm-test

# Run OSGi integration tests
./mvnw test -pl osgi-itest

# Set a custom version (CI-friendly)
./mvnw clean install -Drevision=1.0.2.20260225_custom
```

### Maven Profiles

| Profile | Purpose |
|---------|---------|
| `modules` | Activates all submodules (active by default) |
| `sign-artifacts` | GPG-signs build artifacts for release |
| `release-judong` | Deploys to JuDong Nexus repository |
| `release-central` | Deploys to Maven Central via OSSRH |
| `generate-github-asciidoc-diagrams` | Generates diagram images for documentation |
| `update-source-code-license` | Updates EPL-2.0 license headers across source files |

## Key Configuration Files

| File | Purpose |
|------|---------|
| `pom.xml` | Parent POM — defines all module versions, dependency management, plugin configuration, and profiles |
| `adapter-esm/META-INF/MANIFEST.MF` | OSGi bundle manifest — exports `hu.blackbelt.judo.meta.expression.adapters.esm`, requires JavaSE-21 |
| `logback-test.xml` | Shared test logging configuration (root logger at INFO, console appender) |
| `.mvn/extensions.xml` | Maven transport extensions (wagon-file, wagon-webdav-jackrabbit) |
| `.github/workflows/build.yml` | CI pipeline — build, test, deploy, tag, release |
| `feature-adapter-esm/feature.xml` | Eclipse feature descriptor for P2 repository |

## Development Environment

**Required:**
- Java 21 JDK (Zulu distribution recommended, matching CI)
- Maven 3.9.4+ (or use included `./mvnw` wrapper)
- Sufficient memory for EMF/Tycho builds (consider `MAVEN_OPTS=-Xmx1g`)

## Git Workflow

- **Main Branch:** `develop` — all feature branches merge here
- **Release Branch:** `master` — receives merges from release branches only
- **Versioning:** `1.0.2-SNAPSHOT` (CI-friendly via `${revision}` property)
- **Branch naming:** `feature/JNG-<number>_<summary>`, `bugfix/JNG-<number>_<summary>`, `release/<version>`
- **Commit rule:** Every commit must reference a JIRA ticket (`JNG-xxx`)
- **CI:** GitHub Actions on `judong` runner, 30-minute timeout, deploys to Nexus

## Important Notes

1. The project uses CI-friendly versioning: the `${revision}` property in the parent POM is flattened during build by the `flatten-maven-plugin`. For local builds, the default `1.0.2-SNAPSHOT` is used; CI overrides it via `-Drevision=<version>`.
2. The `adapter-esm` module is an Eclipse plugin (packaging type `eclipse-plugin`) built by Tycho. Its dependencies are managed via `MANIFEST.MF` Import-Package, not standard Maven `<dependencies>`.
3. OSGi bundle symbolic name: `hu.blackbelt.judo.meta.expression.model.adapter.esm` with singleton activation and lazy loading.
4. The `EsmModelAdapter` type signature is heavily parameterized with 12 generic type parameters mapping ESM types to the `ModelAdapter` interface contract. Understanding this mapping is essential for modifications.
5. Test models are constructed programmatically using EMF builder utilities (e.g., `EsmTestModelCreator`, `StructureBuilders`, `MeasureBuilders`) rather than loaded from serialized model files.
6. The `logback-test.xml` at the project root is shared across all test modules via the `logback.configurationFile` system property passed through Surefire configuration.
7. Xtend-generated code outputs to `xtend-gen` directories — these are build artifacts and should not be manually edited.

## Related Documentation

- [README.md](README.md) — Project overview with architecture diagrams
- [.github/CIFLOW.md](.github/CIFLOW.md) — Branching strategy, versioning rules, and CI/CD workflow details
