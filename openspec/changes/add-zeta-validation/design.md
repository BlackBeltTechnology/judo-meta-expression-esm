# Design: Zeta Dual Validation Testing

## Context

The judo-meta-expression-esm project delegates validation to the expression model's validator:
- `ExpressionValidatorOnEsm` calls `ExpressionValidator.validateExpression()`
- Validation rules are in judo-meta-expression, not this project
- judo-meta-expression uses Zeta framework for Java validation

The goal is to enable dual validation testing:
- Run same tests with both EVL and Java validators
- Verify identical results from both validators
- Compare performance

## Goals / Non-Goals

### Goals
- Add Zeta version property to POM for consistency
- Create dual validation test infrastructure
- Import and execute expression validator from judo-meta-expression
- Add performance tests with 10,000 element models
- Convert documentation to Markdown format

### Non-Goals
- Implement any validators in this project
- Copy validation code from judo-meta-expression
- Create new validation rules
- Modify ExpressionValidatorOnEsm implementation

## Decisions

### Decision 1: Import Expression Validator

**What:** Use expression validator from judo-meta-expression as dependency

**Why:**
- Validation rules already exist in judo-meta-expression
- No duplication of validation logic
- Consistent with existing architecture

### Decision 2: Dual Validation Test Pattern

**What:** Parameterized tests run with both EVL and Java validators

```java
public enum ValidatorType {
    EVL,    // Uses Epsilon EVL from expression model
    JAVA    // Uses Zeta Java validator from expression model
}

@ParameterizedTest
@EnumSource(ValidatorType.class)
void testValidation(ValidatorType type) {
    // Build model with ESM adapter
    // Execute expression validator (imported) with specified type
    // Assert results
}
```

**Why:**
- Ensures both validators produce identical results
- Single test maintenance
- Mirrors judo-meta-esm approach

### Decision 3: Test Infrastructure Location

**What:** Place test infrastructure in adapter-esm-test module

```
adapter-esm-test/src/test/java/.../
├── ValidatorType.java
├── AbstractExpressionEsmValidationTest.java
└── ExpressionEsmValidationTest.java
```

**Why:**
- Follows existing test structure
- Reuses EsmTestModelCreator for model building
- Keeps test code separate from production code

## Risks / Trade-offs

### Risk 1: Expression Model Version Dependency
**Risk:** Expression validator API may change
**Mitigation:** Pin expression model version; update tests when API changes

### Risk 2: EVL/Java Parity
**Risk:** Validators may produce slightly different results
**Mitigation:** Tests will catch any parity issues

## Migration Plan

1. Add Zeta version property to POM
2. Create ValidatorType enum and base test class
3. Create validation tests using expression validator
4. Add performance test
5. Convert documentation

### Rollback
- Remove test classes
- Remove Zeta version property
- No production code changes to revert
