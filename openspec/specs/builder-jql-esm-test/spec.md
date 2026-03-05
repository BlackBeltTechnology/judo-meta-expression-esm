# builder-jql-esm-test Specification

## Purpose
Tests the JQL (JUDO Query Language) expression builder functionality when operating over ESM models. Verifies that JQL expression strings are correctly parsed and transformed into the Expression metamodel's AST representation using the ESM adapter.

## Architecture
The test module contains:

- **AbstractEsmJqlExpressionBuilderTest** — Base test class that sets up the ESM model, initializes the JQL parser, and provides `createExpression(String jql)` helper for parsing JQL strings into Expression model objects
- **EsmJqlExpressionBuilderTest** — Comprehensive test class covering constants, unary operations, arithmetic, navigation, string operations, temporal expressions, collection operations, and error cases. Uses `@WithDefaultModel` annotation for test model setup.
- **EsmJqlDerivedExpressionTest** — Tests derived expression resolution, verifying that derived attributes and references with getter expressions are correctly built into Expression AST nodes

Key test patterns:
- JQL strings like `"1"`, `"-1.0"`, `"not true"`, `"self.price * self.quantity"` are parsed and the resulting Expression AST structure is verified
- Tests use Hamcrest matchers (`assertThat`, `is`, `instanceOf`) and JUnit 5 assertions
- Parameterized tests via `@MethodSource` for testing multiple expression variants

## Requirements

### Requirement: Constant Expression Parsing
The JQL builder SHALL parse literal constants (integers, decimals, strings, booleans, dates, timestamps) into the corresponding Expression constant nodes.

#### Scenario: Parse integer constant
- **GIVEN** the ESM model adapter is initialized
- **WHEN** `createExpression("1")` is called
- **THEN** an `IntegerConstant` expression node is created with value 1

#### Scenario: Parse boolean constant
- **WHEN** `createExpression("true")` is called
- **THEN** a boolean constant expression node is created

### Requirement: Unary Operation Parsing
The JQL builder SHALL parse unary operations (`-`, `not`) into the correct expression nodes.

#### Scenario: Parse negation
- **WHEN** `createExpression("-1")` is called
- **THEN** a negated integer expression is created

#### Scenario: Parse logical not
- **WHEN** `createExpression("not true")` is called
- **THEN** a logical negation expression is created

### Requirement: Arithmetic Expression Parsing
The JQL builder SHALL parse binary arithmetic operations into `DecimalArithmeticExpression` or `IntegerArithmeticExpression` nodes with correct operator types.

#### Scenario: Parse multiplication
- **GIVEN** an entity with numeric attributes "price" and "quantity"
- **WHEN** `createExpression("self.price * self.quantity")` is called
- **THEN** a `DecimalArithmeticExpression` with MULTIPLY operator is created, with `NumericAttribute` operands

### Requirement: Navigation Expression Parsing
The JQL builder SHALL parse dot-notation navigation expressions into `ObjectNavigationExpression` and attribute/reference selector nodes.

#### Scenario: Parse attribute navigation
- **GIVEN** an entity "Order" with attribute "total"
- **WHEN** `createExpression("self.total")` is called
- **THEN** a `NumericAttribute` expression referencing the "total" attribute is created

#### Scenario: Parse reference navigation
- **GIVEN** an entity "Order" with reference "customer"
- **WHEN** `createExpression("self.customer")` is called
- **THEN** an `ObjectNavigationExpression` through the "customer" reference is created

### Requirement: Derived Expression Building
The JQL builder SHALL resolve derived attributes and references by parsing their getter expressions and building the corresponding Expression AST.

#### Scenario: Build derived attribute expression
- **GIVEN** a `DataMember` with memberType DERIVED and getter expression "self.price * self.discount"
- **WHEN** the derived expression builder processes this attribute
- **THEN** the getter expression is parsed and an arithmetic expression AST is produced

### Requirement: Collection Expression Parsing
The JQL builder SHALL parse collection operations (filter, count, sum, min, max, any, etc.) into the corresponding collection expression nodes.

#### Scenario: Parse collection count
- **GIVEN** an entity with a collection reference "items"
- **WHEN** `createExpression("self.items!count()")` is called
- **THEN** a collection count expression is created

### Requirement: Error Handling
The JQL builder SHALL throw `JqlExpressionBuildException` or `JqlParseException` for invalid expressions.

#### Scenario: Invalid attribute selector
- **GIVEN** a navigation to a non-existent attribute
- **WHEN** the expression is built
- **THEN** a `JqlExpressionBuildException` with `INVALID_ATTRIBUTE_SELECTOR` message is thrown
