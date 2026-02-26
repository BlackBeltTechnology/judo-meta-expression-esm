# JUDO Expression ESM Adapter

The **judo-meta-expression-esm** module bridges the JUDO Expression metamodel with the Entity Service Model (ESM) metamodel. It provides model adapters, measure providers, and expression validators that allow expression evaluation and validation over ESM-based models.

This adapter is a core component of the JUDO framework's model processing pipeline — it enables the expression engine to understand ESM types, navigate entity relationships, resolve measures and units, and validate derived expressions within the ESM context.

## Module Overview

The project is organized as a multi-module Maven build with Tycho for Eclipse/OSGi plugin packaging:

```mermaid
graph TD
    AE[adapter-esm<br/>Core Eclipse Plugin]
    AET[adapter-esm-test<br/>Unit Tests]
    BJT[builder-jql-esm-test<br/>JQL Builder Tests]
    FAE[feature-adapter-esm<br/>Eclipse Feature]
    FBJT[feature-builder-jql-esm<br/>Builder Feature]
    OI[osgi-itest<br/>OSGi Integration Tests]
    S[site<br/>Documentation]

    AET -.->|tests| AE
    BJT -.->|tests| AE
    FAE -->|packages| AE
    OI -.->|integration tests| AE
    FBJT -->|packages| BJT
```

| Module | Type | Description |
|--------|------|-------------|
| `adapter-esm` | Eclipse Plugin | Core adapter implementation — `EsmModelAdapter`, `EsmMeasureProvider`, `ExpressionValidatorOnEsm` |
| `adapter-esm-test` | Test | Unit tests for adapter using EMF test utilities and model builders |
| `builder-jql-esm-test` | Test | Tests for JQL expression building and derived expression resolution on ESM models |
| `feature-adapter-esm` | Eclipse Feature | P2 repository packaging for the adapter plugin |
| `feature-builder-jql-esm` | Eclipse Feature | P2 repository packaging for the JQL builder |
| `osgi-itest` | Integration Test | OSGi runtime tests using Pax Exam + Apache Karaf |
| `site` | Site | Maven site generation |

## Architecture

The adapter implements a layered pattern that translates between ESM domain concepts and the generic expression metamodel:

```mermaid
classDiagram
    class ModelAdapter~NE, P, E, C, PTE, RTE, TO, TPA, TPR, S, M, U~ {
        <<interface>>
        +buildTypeName(NE) Optional~TypeName~
        +get(TypeName) Optional~NE~
        +getAttribute(C, String) Optional~PTE~
        +getReference(C, String) Optional~RTE~
        +isObjectType(NE) boolean
        +isPrimitiveType(NE) boolean
        +isNumeric(P) boolean
    }

    class EsmModelAdapter {
        -ResourceSet esmResourceSet
        -MeasureProvider measureProvider
        -MeasureAdapter measureAdapter
        +buildTypeName(NamespaceElement) Optional~TypeName~
        +get(TypeName) Optional~NamespaceElement~
        +getAttribute(Class, String) Optional~PrimitiveTypedElement~
        +getReference(Class, String) Optional~ReferenceTypedElement~
    }

    class MeasureProvider~M, U~ {
        <<interface>>
        +getMeasures() Stream~M~
        +getUnits(M) EList~U~
        +getMeasure(String, String) Optional~M~
    }

    class EsmMeasureProvider {
        -ResourceSet resourceSet
        +getMeasures() Stream~Measure~
        +getUnits(Measure) EList~Unit~
        +isDurationSupportingAddition(Unit) boolean
    }

    class ExpressionValidatorOnEsm {
        +validateExpressionOnEsm(Logger, EsmModel, ExpressionModel)$
    }

    ModelAdapter <|.. EsmModelAdapter
    MeasureProvider <|.. EsmMeasureProvider
    EsmModelAdapter --> EsmMeasureProvider : uses
    EsmModelAdapter --> MeasureAdapter : delegates measure ops
    ExpressionValidatorOnEsm --> EsmModelAdapter : creates
```

### Expression Evaluation Flow

When an expression is evaluated against an ESM model, the adapter translates ESM types and relationships into the expression engine's type system:

```mermaid
sequenceDiagram
    participant Client
    participant Validator as ExpressionValidatorOnEsm
    participant Adapter as EsmModelAdapter
    participant MP as EsmMeasureProvider
    participant ESM as ESM ResourceSet

    Client->>Validator: validateExpressionOnEsm(esmModel, exprModel)
    Validator->>Adapter: new EsmModelAdapter(resourceSet, measureResourceSet)
    Adapter->>MP: new EsmMeasureProvider(measureResourceSet)
    Validator->>Adapter: resolve types, attributes, references
    Adapter->>ESM: query ResourceSet (stream all contents)
    ESM-->>Adapter: NamespaceElement, Class, Primitive...
    Adapter->>MP: resolve measures and units
    MP->>ESM: query measures from ResourceSet
    MP-->>Adapter: Measure, Unit
    Adapter-->>Validator: validation result
    Validator-->>Client: success or ExpressionValidationException
```

## External Dependencies

The adapter relies on several JUDO metamodel libraries and the Eclipse ecosystem:

```mermaid
graph LR
    subgraph JUDO Metamodels
        ME[judo-meta-expression<br/>Expression metamodel]
        MESM[judo-meta-esm<br/>Entity Service Model]
        MJ[judo-meta-jql<br/>JUDO Query Language]
        MM[judo-meta-measure<br/>Measures & Units]
    end

    subgraph Eclipse / OSGi
        EMF[Eclipse EMF 2.21+]
        OSGi[OSGi Framework]
        Tycho[Tycho 4.0.13]
    end

    subgraph This Project
        Adapter[adapter-esm]
    end

    Adapter --> ME
    Adapter --> MESM
    Adapter --> MM
    Adapter --> EMF
    Adapter --> OSGi
```

## Build

Requires **Java 21** and **Maven 3.9.4+**. A Maven wrapper is included.

```bash
# Full build (compile, test, package)
./mvnw clean install

# Skip tests
./mvnw clean install -DskipTests

# Run all tests
./mvnw test

# Run a single test class
./mvnw test -pl adapter-esm-test -Dtest=EsmModelAdapterTest

# Run a specific test module
./mvnw test -pl builder-jql-esm-test

# Run OSGi integration tests only
./mvnw test -pl osgi-itest
```

### Maven Profiles

| Profile | Purpose |
|---------|---------|
| `modules` | Activates all submodules (active by default) |
| `sign-artifacts` | GPG-signs build artifacts for release |
| `release-judong` | Deploys to the JuDong Nexus repository |
| `release-central` | Deploys to Maven Central via OSSRH |
| `generate-github-asciidoc-diagrams` | Generates diagram images for GitHub rendering |
| `update-source-code-license` | Updates EPL-2.0 license headers in source files |

## CI/CD

The project uses GitHub Actions (`.github/workflows/build.yml`). Builds are triggered on pushes to `develop` and pull requests to `develop`, `master`, `increment/*`, and `release/*` branches. The pipeline builds with Maven, deploys artifacts to Nexus, creates version tags, and publishes GitHub releases for `develop` branch builds. See [CIFLOW.md](.github/CIFLOW.md) for the full branching and versioning strategy.

## License

[Eclipse Public License 2.0](https://www.eclipse.org/org/documents/epl-2.0/EPL-2.0.txt)
