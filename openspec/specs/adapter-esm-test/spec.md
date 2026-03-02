# adapter-esm-test Specification

## Purpose
Provides unit tests for the `EsmModelAdapter` and `EsmMeasureProvider` classes, verifying type resolution, measure handling, attribute/reference lookup, generalization traversal, and expression validation against programmatically constructed ESM models.

## Architecture
The test module contains:

- **EsmModelAdapterTest** — JUnit 5 test class that constructs ESM models using builder utilities (`EsmTestModelCreator`, `StructureBuilders`, `MeasureBuilders`) and verifies `EsmModelAdapter` behavior
- **EsmTestModelCreator** — Helper class providing factory methods to create test ESM models with entities, attributes, relations, measures, units, and enumerations

Tests use `@BeforeEach` to initialize an `EsmModelResourceSupport` with a programmatically built model, then exercise the adapter's public API.

## Requirements

### Requirement: Test Model Construction
The test infrastructure SHALL provide reusable factory methods for building ESM test models with entities, primitives, measures, units, enumerations, and generalizations.

#### Scenario: Create test model
- **GIVEN** the `EsmTestModelCreator` utility
- **WHEN** `createTestModel()` is called
- **THEN** a fully-populated ESM model is created with multiple entity types, measured types, enumerations, and relations suitable for adapter testing

### Requirement: Type Resolution Tests
The test suite SHALL verify that the adapter correctly resolves ESM types via `TypeName` and classifies primitives.

#### Scenario: Verify type name round-trip
- **GIVEN** a test ESM model with known namespace elements
- **WHEN** `buildTypeName()` is called and then `get()` is called on the result
- **THEN** the original `NamespaceElement` is returned

### Requirement: Measure Operation Tests
The test suite SHALL verify measure resolution, unit rate calculation, duration conversion, and measured expression dimension analysis.

#### Scenario: Verify unit rates
- **GIVEN** a measure with units that have known rate dividend/divisor values
- **WHEN** `getUnitRates()` is called
- **THEN** the returned `UnitFraction` matches the expected values

#### Scenario: Verify duration base ratio
- **GIVEN** a duration unit with known conversion factors
- **WHEN** `getBaseDurationRatio()` is called with target SECOND or DAY
- **THEN** the calculated ratio correctly accounts for the base unit relationship

### Requirement: Attribute and Reference Tests
The test suite SHALL verify attribute and reference resolution including through generalization hierarchies.

#### Scenario: Verify inherited attribute resolution
- **GIVEN** a class hierarchy with attributes defined at different levels
- **WHEN** `getAttribute()` is called on a subclass
- **THEN** inherited attributes are found and returned correctly

### Requirement: Collection and Multiplicity Tests
The test suite SHALL verify that collection detection correctly interprets upper bound values.

#### Scenario: Verify collection references
- **GIVEN** references with various upper bound values (-1, 1, 5)
- **WHEN** `isCollectionReference()` is called
- **THEN** references with upper > 1 or -1 are identified as collections
