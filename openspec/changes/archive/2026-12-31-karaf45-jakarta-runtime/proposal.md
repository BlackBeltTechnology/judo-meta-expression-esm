## Why

This change is part of the multi-module feature: **karaf45-jakarta-runtime**

### Master Feature Context
> Batch position 3 of 4. `karaf45-jakarta-spike` has the verdict `GO`; the scope comes from its findings.

## Why

Karaf 4.4 does not run on JDK 25, so the Karaf runtime of JUDO is limited to Java 21. Karaf 4.5 supports both. It runs on Java 21, which lets JUDO move the container first and the JDK later.

Karaf 4.5 uses Jakarta EE. Inside one container a bundle that uses `javax.ws.rs` or `javax.servlet` cannot work with services of the `jakarta` packages. Libraries, runtime, generators and application code therefore have to move together.

## What Changes

- **BREAKING**: Karaf 4.4.7 and 4.4.8 become 4.5.1, still on Java 21.
- **BREAKING**: REST, servlet and JAXB move from `javax.*` to `jakarta.*` in runtime, generators and templates. All other `javax` packages stay, because Karaf 4.5 and the libraries still work with them.
- CXF moves to 4.2.5, Jetty to 12, Jackson to 2.23.1. CXF 4 has no Karaf support any more, so JUDO maintains its own feature file and five classes.
- **BREAKING**: a new major version. Karaf 4.4 and the `javax` line get no more fixes after the switch.
- A migration guide for custom operations, interceptors and hand-written REST code.

## Capabilities

### New Capabilities
- `jakarta-karaf-runtime`: running JUDO applications on Karaf 4.5 with Jakarta APIs.

### Modified Capabilities
None at master level.

## Impact

- **19 modules** need real changes. Most work: `judo-platform`, `judo-runtime-core`, `cxf-jaxrs-application-manager`.
- **20 modules** only need the conversion script, for their integration tests.
- **Applications**: regenerate, and convert custom code that uses `javax` APIs.
- `judo-documentation` gets the migration guide; two of its pages show `javax.ws.rs` code.
- **`standalone-guice-runtime`** uses the same `judo-runtime-core` and moves to Jakarta too. Its application jars are rebuilt, or converted with Eclipse Transformer. Decided on 2026-12-30.
- **Out of scope**: JDK 25, removing Karaf, Spring Boot 4, the lightweight Karaf services (`karaf-web`, `karaf-light`).


### Module-Specific Context (judo-meta-expression-esm)
# judo-meta-expression-esm — module agent doctrine

## Module purpose

`judo-meta-expression-esm` is the **ESM-side binding of the JUDO expression
engine**: it teaches the metamodel-agnostic expression evaluator how to read an
*Entity Service Model* — the modeller-facing, service-shaped model where entity
structure, transfer objects, access points, operations, UI and measures all live
inside one `namespace::Model` tree. It owns no Ecore of its own. Its whole
contract is one class implementing someone else's interface: `EsmModelAdapter
implements ModelAdapter<NamespaceElement, Primitive, EnumerationType,
esm.structure.Class, PrimitiveTypedElement, ReferenceTypedElement,
TransferObjectType, PrimitiveTypedElement, ReferenceTypedElement, Sequence,
Measure, Unit>` — twelve type parameters that pin each abstract slot of the
expression type system onto a concrete ESM classifier.

The interesting part of that mapping is what ESM does *not* separate. Entity
attributes and transfer-object attributes are the **same** Java type
(`PrimitiveTypedElement`), as are entity references and transfer relations
(`ReferenceTypedElement`) — so the adapter cannot dispatch on type and instead
distinguishes the two worlds by *interrogation*: `getAttribute` /
`getTransferAttribute`, `getReference` / `getTransferRelation`,
`isDerivedAttribute` / `isDerivedTransferAttribute`,
`getReferenceGetter` / `getTransferRelationGetter` each walk the ESM model
differently over identical parameter types. It resolves generalizations through
`getSuperTypes`, mixin inclusion through `isMixin(included, mixin)`, containment
through `getContainerTypesOf`, static sequences through `getAllStaticSequences`
/ `isSequence`, and it names every element with the ESM `::` namespace
separator.

Measures are the second ESM-specific fact. In ESM, `Measure`, `Unit`,
`MeasuredType`, `DurationType` and `DurationUnit` are ordinary namespace
members living *inside the same model*, so `EsmMeasureProvider` (a
`MeasureProvider<Measure, Unit>`) walks ESM `Package` namespaces rather than a
separate measure resource, registers an `EContentAdapter` so
`MeasureChangedHandler` sees live edits, and whitelists only
`MILLISECOND…WEEK` as duration units that may take part in addition. That is
why `ExpressionValidatorOnEsm.validateExpressionOnEsm` hands
`esmModel.getResourceSet()` to the adapter **twice** — once tagged `"ESM"`,
once tagged `"MEASURE"` — before delegating to
`ExpressionValidator.validateExpression`, with `expectedErrors` /
`expectedWarnings` collections so a test can assert on diagnostics instead of
just on an exception.

Everything ships as one Eclipse plugin (`Export-Package:
hu.blackbelt.judo.meta.expression.adapters.esm`, bundle symbolic name
`hu.blackbelt.judo.meta.expression.model.adapter.esm`, singleton, lazy
activation, `JavaSE-21`), plus an Eclipse feature and a P2 update site.

**Repository:** BlackBeltTechnology/judo-meta-expression-esm ·
**Artifact:** `hu.blackbelt.judo.meta:hu.blackbelt.judo.meta.expression.esm`
(packaging `pom`, version `${revision}` = `1.0.2-SNAPSHOT`) ·
**License:** EPL-2.0 · **Java:** 21 · **Build:** Maven 3.9.4+ / Eclipse Tycho 4.0.13.

## Reactor map

The root `pom.xml` declares its `<modules>` inside the `modules` profile, which
is active unless `-DskipModules=true` is passed. Build order is the declared
order — `adapter-esm` produces the artifact every other module consumes.

<modules>
  <module>adapter-esm</module>
  <module>adapter-esm-test</module>
  <module>builder-jql-esm-test</module>
  <module>feature-adapter-esm</module>
  <module>osgi-itest</module>
  <module>site</module>
</modules>

| Module | Artifact / packaging | What it contributes |
|---|---|---|
| `adapter-esm` | `…expression.model.adapter.esm`, `eclipse-plugin` | The entire shipped surface: `EsmModelAdapter` (the 12-parameter `ModelAdapter` binding, ~811 lines), `EsmMeasureProvider` (namespace-walking `MeasureProvider` with `EContentAdapter` change notification), `ExpressionValidatorOnEsm` (static entry point that wires an ESM `ResourceSet` in as both model and measure source). Tycho resolves its dependencies from `META-INF/MANIFEST.MF` `Import-Package`, not from `<dependencies>`. |
| `adapter-esm-test` | `…expression.esm.model.test`, `jar` | Proves the adapter contract directly: `EsmModelAdapterTest` covers type-name round-tripping, attribute/reference vs. transfer-attribute/transfer-relation lookup, collection detection, generalization and mixin traversal, sequences and measure resolution. Its `validation/` package (`ExpressionEsmValidationTest`, `ExpressionEsmValidationPerformanceTest`, `ValidatorType`) drives `ExpressionValidatorOnEsm` and asserts on expected error/warning sets. Ships `EsmTestModelCreator` in `src/main`, so models are *built* by ESM builder DSL rather than loaded from serialized files. |
| `builder-jql-esm-test` | `…expression.builder.jql.esm.test`, `jar` | The other half of the story: parses **JQL source text** against ESM through `judo-meta-jql`, checking that the JQL builder plus this adapter together produce correct expression graphs — `EsmJqlExpressionBuilderTest` (constants, arithmetic, navigation, filters) and `EsmJqlDerivedExpressionTest` (derived attribute/relation getters resolved through the adapter's `get*Getter` methods). No such module exists on the PSM side. |
| `feature-adapter-esm` | `…expression.adapter.esm.feature`, `eclipse-feature` | Installable Eclipse feature wrapping the adapter plugin. Descriptor only — no sources. |
| `osgi-itest` | `…expression.esm.osgi.test`, `jar` | Pax Exam 4.13.5 boots an Apache Karaf 4.4.7 container and asserts the bundle actually resolves and works there (`ExpressionWithESMAdapterBundleITest`, `KarafFeatureProvider`) — the check a JVM-only unit test structurally cannot make. Carries its own `EsmTestModelCreator` copy because the container classloader cannot see the test module's. |
| `site` | `…expression.esm.site`, `eclipse-repository` | Builds the P2 update site. `site/category.xml` publishes two categories — `esm_adapter` (`…adapter.esm.feature`) and `esm_adapters_source` (`…adapter.esm.feature.source`). |

**Unwired directory — do not assume it builds.** `feature-builder-jql-esm/`
exists on disk with a `pom.xml` and `feature.xml` declaring
`hu.blackbelt.judo.meta.expression.builder.jql.esm.feature`, but it is **not**
listed in the root `<modules>` and is **not** referenced by
`site/category.xml`. It is dead in the reactor. Adding it back means editing
both files, not just the POM.

## Build commands

Use the bundled Maven wrapper (`./mvnw`), never a repo-root `mvn`.

```bash
# Full build (compile, test, package, install)
./mvnw clean install

# Skip tests
./mvnw clean install -DskipTests

# Run all tests
./mvnw test

# Run a single test class
./mvnw test -pl adapter-esm-test -Dtest=EsmModelAdapterTest

# Run one test module
./mvnw test -pl builder-jql-esm-test

# Run the OSGi integration tests
./mvnw test -pl osgi-itest

# Set a custom version (CI-friendly)
./mvnw clean install -Drevision=1.0.2.20260225_custom
```

To skip compiling tests entirely use `-Dmaven.test.skip`; to let a whole reactor
run and report every failure at the end use `-fae`.

### Maven profiles

| Profile | Purpose |
|---|---|
| `modules` | Active by default (`skipModules != true`). Includes all six reactor modules. Disable with `-DskipModules=true`. |
| `sign-artifacts` | GPG-signs build artifacts for release (`sign-maven-plugin` 1.1.0). |
| `release-dummy` | Test deployment to a local `file:///tmp/...` repository. |
| `release-judong` | Deploys to the Judong Nexus repository. |
| `release-central` | Deploys to Maven Central via Sonatype OSSRH. |
| `generate-github-asciidoc-diagrams` | Generates diagram images / HTML from the AsciiDoc under `.github`. |
| `update-source-code-license` | Updates EPL-2.0 license headers across source files. |

## Technology stack

- **Eclipse EMF 2.21+** — metamodel infrastructure, `ResourceSet`-based model loading
- **Eclipse Tycho 4.0.13** — Eclipse plugin / feature / P2 site builds
- **Xtext / Xtend 2.39.0** (`emf-mwe2-launch` 2.13.0) — language infrastructure and code generation
- **OSGi** — modular runtime; the adapter bundle uses lazy activation
- **Lombok 1.18.48** — annotation processing (standard JAR modules only, never Tycho modules)
- **JUnit 5 (Jupiter)** + **Hamcrest** matchers; **Pax Exam 4.13.5** + **Apache Karaf 4.4.7** for OSGi ITs
- **JaCoCo 0.8.16**, **SonarQube** (`sonar-maven-plugin` 3.9.1.2184), **Surefire 3.5.1**
- **SLF4J 2.0.16** + **Logback 1.5.12** for logging
- **Flatten Maven Plugin** — resolves CI-friendly `${revision}` into the deployed POM
- **Judo Zeta / Epsilon runtime** 2.8.0 — validation support (Epsilon imports are `resolution:=optional`); `adapter-esm/pom.xml` declares `epsilon-runtime-execution` `provided` (adapter has no Epsilon code). See change: split-etl-artifacts.

### JUDO metamodel dependencies

- `judo-meta-expression` `1.0.5-SNAPSHOT` — the expression metamodel and the `ModelAdapter` / `MeasureProvider` / `MeasureAdapter` interfaces this module implements (`TypeName`, `MeasureName`, `NumericExpression`, `ReferenceSelector`, …)
- `judo-meta-esm` `1.2.0-SNAPSHOT` — the Entity Service Model being adapted (`namespace`, `structure`, `type`, `measure`, `accesspoint`, `operation`, `ui`, `script` packages plus `EsmUtils`)
- `judo-meta-jql` — the JQL metamodel, consumed by `builder-jql-esm-test`
- `judo-meta-measure` `1.0.2-SNAPSHOT` — the standalone measure metamodel

## Architecture pointers

- `adapter-esm/src/main/java/hu/blackbelt/judo/meta/expression/adapters/esm/` — the three shipped classes; start at `EsmModelAdapter`.
- `adapter-esm/META-INF/MANIFEST.MF` — the real dependency declaration for the Tycho build: `Import-Package` lists every consumed ESM/expression package, `Export-Package` exposes only `hu.blackbelt.judo.meta.expression.adapters.esm`, and `Bundle-RequiredExecutionEnvironment` pins `JavaSE-21`.
- `feature-adapter-esm/feature.xml` — Eclipse feature descriptor for the P2 site.
- `site/category.xml` — P2 categories published by the update site.
- The root `pom.xml` is the parent POM: `${revision}` versioning, dependency and plugin management, the `osgi-default-import` property, and every profile listed above.
- `logback-test.xml` at the repo root is the shared test logging config (root logger `INFO`, console appender); it reaches every test module through the `logback-test-config` property, which Surefire passes as `logback.configurationFile`.
- `.mvn/extensions.xml` — Maven transport extensions (`wagon-file`, `wagon-webdav-jackrabbit`).
- `.github/workflows/build.yml` — CI pipeline: build, test, deploy, tag, release.
- [README.md](README.md) — project overview with architecture diagrams.
- [.github/CIFLOW.md](.github/CIFLOW.md) — branching strategy, versioning rules, CI/CD detail.

## Development environment

**Required:** Java 21 JDK (Zulu, matching CI) · Maven 3.9.4+ (or `./mvnw`) ·
BlackBelt Nexus credentials in Maven `settings.xml` — private BlackBelt
artifacts do not resolve without them. EMF/Tycho builds are memory-hungry;
consider `MAVEN_OPTS=-Xmx1g`.

## Git workflow

- **Main branch:** `develop` — all feature branches merge here
- **Release branch:** `master` — receives merges from release branches only
- **Versioning:** `1.0.2-SNAPSHOT` (Maven) / `1.0.2.qualifier` (Eclipse), CI-friendly via `${revision}`
- **Branch naming:** `feature/JNG-<number>_<summary>`, `bugfix/JNG-<number>_<summary>`, `release/<version>`
- **Rule:** every commit must reference a JIRA ticket (`JNG-xxx`)
- **CI:** GitHub Actions on the `judong` runner, 30-minute timeout, deploys to Nexus

## Scope guard — invariants an edit must not break

1. **CI-friendly versioning is tooling-owned.** `${revision}` in the parent POM is flattened at build time by `flatten-maven-plugin`. Local builds get `1.0.2-SNAPSHOT`; CI overrides with `-Drevision=<version>`. Never hand-edit child POM versions.
2. **`adapter-esm` is a Tycho `eclipse-plugin`.** Its dependencies come from `META-INF/MANIFEST.MF` `Import-Package`, not from Maven `<dependencies>`. Adding a Java import without adding the package to the manifest compiles locally and fails in the Tycho build.
3. **Lombok cannot be used in the Eclipse plugin module.** Tycho does not run Lombok annotation processing; confine Lombok to the plain JAR test modules.
4. **The bundle symbolic name is a contract.** `hu.blackbelt.judo.meta.expression.model.adapter.esm`, singleton, lazy activation — downstream features and Karaf feature descriptors reference it by name.
5. **The 12 generic parameters of `EsmModelAdapter` are the ESM↔expression mapping.** Because ESM reuses `PrimitiveTypedElement` / `ReferenceTypedElement` for both the entity and the transfer side, changing one parameter silently changes the meaning of several method pairs. Understand the whole signature before touching it.
6. **Test models are constructed, not loaded.** `EsmTestModelCreator`, `StructureBuilders`, `MeasureBuilders` build EMF graphs programmatically; there are no serialized model fixtures to edit. `osgi-itest` keeps its own copy of `EsmTestModelCreator` on purpose.
7. **Shared test logging.** The repo-root `logback-test.xml` is the single source for every test module; do not add per-module copies.
8. **Xtend output under `xtend-gen/` is a build artifact** — regenerated every build, never hand-edited.
9. **`feature-builder-jql-esm/` is outside the reactor** — see the reactor map note before assuming a change there has any effect.

## Code instructions

1. First think through the problem, read the codebase for relevant files.
2. Before you make any major changes, check in with me and I will verify the plan.
3. Please every step of the way just give me a high level explanation of what changes you made.
4. Make every task and code change you do as simple as possible. We want to avoid making any massive or complex changes. Every change should impact as little code as possible. Everything is about simplicity.
5. Maintain a documentation file that describes how the architecture of the app works inside and out.
6. Never speculate about code you have not opened. If the user references a specific file, you MUST read the file before answering. Make sure to investigate and read relevant files BEFORE answering questions about the codebase. Never make any claims about code before investigating unless you are certain of the correct answer - give grounded and hallucination-free answers.
7. For implementation use TDD (Test-Driven Development): write or update tests first to define the expected behaviour, verify they fail, then write the minimal implementation to make them pass.
8. Use DRY (Don't Repeat Yourself): extract reusable logic into separate classes, utilities, or components. If the same pattern appears in multiple places, refactor it into a shared helper.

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


## What Changes

Changes specific to `judo-meta-expression-esm` as part of the karaf45-jakarta-runtime feature.
See design.md and tasks.md for implementation details.
