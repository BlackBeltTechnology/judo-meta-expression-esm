# Expression ESM Validation Testing

## ADDED Requirements

### Requirement: Dual Validation Testing Infrastructure

The system SHALL support running validation tests with both EVL and Java validators to ensure identical results.

#### Scenario: Parameterized test execution
- **WHEN** a validation test is annotated with @EnumSource(ValidatorType.class)
- **THEN** the test runs twice: once with EVL validator, once with Java validator
- **AND** both executions use the same test model and assertions

#### Scenario: EVL and Java result parity
- **WHEN** validation is run on a model with both validators
- **THEN** both validators return the same set of errors
- **AND** both validators return the same set of warnings

### Requirement: Expression Validator Import

The system SHALL import and execute the expression validator from judo-meta-expression without implementing any validators locally.

#### Scenario: Validator execution
- **WHEN** runValidation() is called in a test
- **THEN** the expression validator from judo-meta-expression is executed
- **AND** the ESM adapter provides the model context
- **AND** no local validator implementation is used

### Requirement: Performance Testing

The system SHALL include performance tests that generate large models and compare validation execution times.

#### Scenario: Large model generation
- **WHEN** generateLargeModel(10000) is called
- **THEN** a model with 10,000 expression elements is created
- **AND** the model is valid for validation testing

#### Scenario: Performance comparison
- **WHEN** performance test runs both validators
- **THEN** execution times are reported for Java validator
- **AND** execution times are reported for EVL validator
- **AND** speedup ratio is calculated and logged

### Requirement: Zeta Version Management

The system SHALL manage Zeta framework version via Maven property in parent POM.

#### Scenario: Version property exists
- **WHEN** pom.xml is examined
- **THEN** judo-zeta-version property is defined in properties section

### Requirement: Documentation Format

The system SHALL use Markdown format for documentation files (except pages/) and Mermaid for diagrams.

#### Scenario: AsciiDoc conversion
- **WHEN** documentation files are reviewed
- **THEN** no .adoc files exist outside of pages/ directory
- **AND** all documentation uses .md format

#### Scenario: Diagram format
- **WHEN** documentation contains diagrams
- **THEN** diagrams use Mermaid syntax
