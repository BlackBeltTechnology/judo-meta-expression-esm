# adapter-esm Specification

## Purpose
Provides the core adapter layer that bridges the JUDO Expression metamodel with the Entity Service Model (ESM), enabling expression evaluation, type resolution, measure handling, and validation over ESM-based models.

## Architecture
The module contains three main classes in package `hu.blackbelt.judo.meta.expression.adapters.esm`:

- **EsmModelAdapter** — Implements `ModelAdapter<NamespaceElement, Primitive, EnumerationType, Class, PrimitiveTypedElement, ReferenceTypedElement, TransferObjectType, PrimitiveTypedElement, ReferenceTypedElement, Sequence, Measure, Unit>`. Uses an EMF `ResourceSet` for ESM model access and delegates measure operations to `EsmMeasureProvider` and `MeasureAdapter`.
- **EsmMeasureProvider** — Implements `MeasureProvider<Measure, Unit>`. Resolves measures, units, base measures, and duration types from the ESM measure metamodel via a `ResourceSet`.
- **ExpressionValidatorOnEsm** — Static utility that creates an `EsmModelAdapter` and delegates to `ExpressionValidator.validateExpression()` for expression model validation.

Key relationships:
- `EsmModelAdapter` → `EsmMeasureProvider` (composition, created in constructor)
- `EsmModelAdapter` → `MeasureAdapter` (composition, created in constructor)
- `ExpressionValidatorOnEsm` → `EsmModelAdapter` (creates per validation call)

## Requirements

### Requirement: Type Name Resolution
The adapter SHALL resolve ESM `NamespaceElement` instances to `TypeName` objects using fully-qualified namespace paths separated by `::`.

#### Scenario: Build TypeName from NamespaceElement
- **GIVEN** an ESM model with a `Namespace` containing a `NamespaceElement` named "Order"
- **WHEN** `buildTypeName(namespaceElement)` is called
- **THEN** a `TypeName` is returned with the correct namespace FQName and name "Order"

#### Scenario: Resolve NamespaceElement from TypeName
- **GIVEN** a `TypeName` with namespace "demo::model" and name "Customer"
- **WHEN** `get(typeName)` is called
- **THEN** the corresponding ESM `NamespaceElement` is returned from the ResourceSet

### Requirement: Type Classification
The adapter SHALL correctly classify ESM primitive types into categories: numeric, integer, decimal, boolean, string, enumeration, date, timestamp, time, measured, and custom.

#### Scenario: Classify numeric types
- **GIVEN** a `NumericType` with scale 0
- **WHEN** `isInteger(primitive)` is called
- **THEN** it returns `true`

#### Scenario: Classify measured types
- **GIVEN** a `MeasuredType` primitive
- **WHEN** `isMeasuredType(primitive)` is called
- **THEN** it returns `true` and `getMeasureOfType()` returns the associated `Measure`

### Requirement: Attribute and Reference Resolution
The adapter SHALL resolve attributes and references on ESM `Class` instances, including inherited members via the generalization hierarchy.

#### Scenario: Resolve attribute on class
- **GIVEN** an ESM `Class` with a `DataFeature` attribute named "price"
- **WHEN** `getAttribute(clazz, "price")` is called
- **THEN** the `PrimitiveTypedElement` for "price" is returned

#### Scenario: Resolve inherited reference
- **GIVEN** a `Class` that inherits from a parent via `Generalization`, where the parent has a relation named "items"
- **WHEN** `getReference(clazz, "items")` is called
- **THEN** the inherited `ReferenceTypedElement` for "items" is returned

#### Scenario: Resolve transfer object attributes and relations
- **GIVEN** a `TransferObjectType` with attributes and relations
- **WHEN** `getTransferAttribute()` or `getTransferRelation()` is called
- **THEN** the matching transfer-level member is returned

### Requirement: Collection Reference Detection
The adapter SHALL determine whether a reference is a collection based on its upper bound multiplicity.

#### Scenario: Collection reference
- **GIVEN** a `ReferenceTypedElement` with upper bound -1 (unbounded)
- **WHEN** `isCollectionReference(reference)` is called
- **THEN** it returns `true`

#### Scenario: Single reference
- **GIVEN** a `ReferenceTypedElement` with upper bound 1
- **WHEN** `isCollectionReference(reference)` is called
- **THEN** it returns `false`

### Requirement: Measure and Unit Resolution
The adapter SHALL resolve measures, units, and unit rates from the ESM measure model, including duration unit conversion ratios.

#### Scenario: Get unit rates
- **GIVEN** a `Unit` with rateDividend and rateDivisor values
- **WHEN** `getUnitRates(unit)` is called
- **THEN** a `UnitFraction` with the correct dividend and divisor is returned

#### Scenario: Duration base ratio calculation
- **GIVEN** a `DurationUnit` of type DAY with a known rate to the base unit
- **WHEN** `getBaseDurationRatio(unit, DurationType.SECOND)` is called
- **THEN** the correct conversion ratio from the base unit is returned

### Requirement: Generalization Hierarchy Traversal
The adapter SHALL traverse the full generalization hierarchy of an ESM `Class`, including transitive parents.

#### Scenario: Get all super types
- **GIVEN** a class hierarchy A → B → C (C extends B extends A)
- **WHEN** `getSuperTypes(C)` is called
- **THEN** both A and B are returned

### Requirement: Transfer Object Type Queries
The adapter SHALL provide queries for all entity types, all mapped transfer object types, all unmapped transfer object types, and actor types.

#### Scenario: Get mapped transfer object types
- **WHEN** `getAllMappedTransferObjectTypes()` is called
- **THEN** only `TransferObjectType` instances where `isMapped()` is true are returned

### Requirement: Derived Attribute and Reference Handling
The adapter SHALL identify derived members and provide access to their getter expressions.

#### Scenario: Derived attribute getter
- **GIVEN** a `DataMember` with `memberType` DERIVED and a getter expression "self.price * self.quantity"
- **WHEN** `isDerivedAttribute(attribute)` returns true and `getAttributeGetter(attribute)` is called
- **THEN** the getter expression string is returned

### Requirement: Mixin Compatibility Check
The adapter SHALL determine whether one `TransferObjectType` is a mixin of another by comparing all attributes and relations structurally.

#### Scenario: Compatible mixin
- **GIVEN** two `TransferObjectType` instances with identical attribute names, types, and relation targets
- **WHEN** `isMixin(included, mixin)` is called
- **THEN** it returns `true`

### Requirement: Expression Validation on ESM
The `ExpressionValidatorOnEsm` SHALL validate expression models against ESM context, throwing `ExpressionValidationException` on validation failures.

#### Scenario: Successful validation
- **GIVEN** a valid `ExpressionModel` and `EsmModel`
- **WHEN** `validateExpressionOnEsm(log, esmModel, expressionModel)` is called
- **THEN** no exception is thrown

#### Scenario: Validation with expected errors
- **GIVEN** an `ExpressionModel` with known validation errors
- **WHEN** `validateExpressionOnEsm(log, esmModel, expressionModel, expectedErrors, expectedWarnings)` is called
- **THEN** validation passes if all errors match the expected error list

### Requirement: Measure Provider Operations
The `EsmMeasureProvider` SHALL provide measure lookup by namespace and name, unit lookup by name or symbol, base measure decomposition, and duration addition support detection.

#### Scenario: Lookup measure by namespace and name
- **GIVEN** an ESM model with a `Measure` named "Mass" in namespace "units"
- **WHEN** `getMeasure("units", "Mass")` is called
- **THEN** the corresponding `Measure` is returned

#### Scenario: Duration addition support
- **GIVEN** a `DurationUnit` of type MILLISECOND
- **WHEN** `isDurationSupportingAddition(unit)` is called
- **THEN** it returns `true` (MILLISECOND, SECOND, MINUTE, HOUR, DAY, WEEK support addition)

#### Scenario: Base measure decomposition
- **GIVEN** a derived `Measure` with `MeasureDefinitionTerm` entries
- **WHEN** `getBaseMeasures(measure)` is called
- **THEN** a map of base measures to exponents is returned
