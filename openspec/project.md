# Project Context

## Purpose

**Judo Expression ESM Adapter** is an Eclipse/Tycho-based adapter project that:
- Provides an ESM (Enterprise Service Model) adapter for the JUDO Expression metamodel
- Enables expression validation and processing on ESM models
- Provides measure support and type mappings between Expression and ESM metamodels
- Includes JQL (Judo Query Language) expression builder integration
- Distributes via both Maven Central and Eclipse P2 repositories

## Tech Stack

### Core Technologies
- **Java 21** - Primary language
- **Eclipse Modeling Framework (EMF)** 2.38.0+ - Metamodel foundation
- **Ecore** - Model definition language
- **Tycho** 4.0.13 - Eclipse plugin build
- **Expression Model** - Judo Expression metamodel (judo-meta-expression)
- **ESM Model** - Judo Enterprise Service Model metamodel (judo-meta-esm)

### Runtime
- **Apache Karaf** 4.4.7 - OSGi container
- **Pax Exam** 4.13.5 - OSGi integration testing

### Build & Testing
- **Maven** 3.9.4+ with wrapper
- **JUnit 5** - Unit testing
- **Hamcrest** - Test assertions
- **Mockito** - Mocking framework

## Project Conventions

### Code Style
- Java 21 language features
- Use Lombok for boilerplate reduction (`@Getter`, `@Setter`, `@Builder`, `@Slf4j`)
- EMF-generated code follows GenModel conventions
- Immutable objects preferred for validation results
- Functional interfaces for validation rules

### Architecture Patterns
- **Adapter pattern** for ESM-to-Expression model integration
- **Provider pattern** for measure support
- **Validator pattern** for expression validation on ESM

### Testing Strategy
- Unit tests in `adapter-esm-test/` module using JUnit 5
- JQL builder tests in `builder-jql-esm-test/`
- OSGi integration tests via Pax Exam in `osgi-itest/`
- Test model creators for fixture generation

### Git Workflow
- **Main Branch:** `develop`
- **Versioning:** SNAPSHOT-based development (currently 1.0.2-SNAPSHOT)
- Feature branches for significant changes
- OpenSpec proposals for architectural changes

## Module Overview

| Module | Purpose |
|--------|---------|
| `adapter-esm/` | Core ESM adapter, model adapter, measure provider, validator |
| `adapter-esm-test/` | Test utilities and adapter unit tests |
| `builder-jql-esm-test/` | JQL expression builder tests |
| `feature-adapter-esm/` | Eclipse feature packaging |
| `feature-builder-jql-esm/` | JQL builder feature packaging |
| `osgi-itest/` | OSGi integration tests |
| `site/` | P2 update site |

## Key Components

### Adapter Classes
| Class | Purpose |
|-------|---------|
| `EsmModelAdapter` | Adapts ESM models for expression processing (811 lines) |
| `EsmMeasureProvider` | Provides measure support for ESM models (201 lines) |
| `ExpressionValidatorOnEsm` | Validates expressions on ESM models (46 lines) |

### Current Validation Architecture
- No Epsilon (EVL) validation files in this project
- Validation delegated to expression model's validator via `ExpressionValidator.validateExpression()`
- Wrapper class `ExpressionValidatorOnEsm` provides ESM-specific context

## Domain Context

This project bridges two metamodels:
- **Expression Model** - Abstract expression representation
- **ESM Model** - Enterprise Service Model with types, entities, relations

The adapter translates ESM concepts to Expression model concepts:
- ESM types → Expression types
- ESM entities → Expression entity types
- ESM relations → Expression relation types
- ESM measures → Expression measure units

## External Dependencies

### Related Metamodels
- `judo-meta-expression` - Expression metamodel (version in POM)
- `judo-meta-esm` - Enterprise Service Model metamodel
- `judo-meta-jql` - JQL metamodel
- `judo-meta-measure` - Measure metamodel

### Zeta Framework (for validation)
- `judo-zeta` - Zeta validation framework (to be added)
  - `zeta-annotations` - Validation annotations
  - `validation-core` - Core validation engine

## Build Infrastructure
- Maven Central for artifact publication
- Eclipse P2 for plugin distribution
- Judong Nexus for internal snapshots

## Active Changes

See `openspec/changes/` for in-progress proposals.
