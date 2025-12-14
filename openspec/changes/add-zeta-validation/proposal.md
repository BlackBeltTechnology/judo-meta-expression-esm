# Change: Add Zeta Dual Validation Testing

## Why

The current project delegates validation to the expression model's validator via `ExpressionValidatorOnEsm`. To align with judo-meta-esm's validation architecture and ensure expression validation works correctly with both EVL and Java validators:
1. Enable dual validation testing (EVL and Java validators run same tests)
2. Verify expression validation produces identical results with both validators
3. Add performance comparison between EVL and Java validation

## What Changes

### 1. Add Zeta Framework Dependency
- Add `judo-zeta-version` property to parent POM (1.0.0-SNAPSHOT)
- Expression validator from judo-meta-expression already uses Zeta
- No validator implementation in this project - import and execute only

### 2. Dual Validation Test Infrastructure
- Create `ValidatorType` enum (EVL, JAVA) in adapter-esm-test
- Create `AbstractExpressionEsmValidationTest` base class
- Convert existing tests to `@ParameterizedTest` with `@EnumSource(ValidatorType.class)`
- Each test runs twice: once with EVL validator, once with Java validator
- Import and execute expression validator from judo-meta-expression
- Test with ESM adapter and created models

### 3. Performance Testing
- Add performance test generating 10,000 model elements
- Run both Java and EVL validators (imported from expression model)
- Compare execution times and report results

### 4. Documentation Updates
- Add references to Zeta documentation (links, not copies)
- Convert existing `.adoc` files (except under `pages/`) to Markdown
- Convert PlantUML diagrams to Mermaid

## Impact

- **Affected modules:**
  - `adapter-esm-test` - Dual validation test infrastructure
  - `pom.xml` - Zeta dependency version property
- **Breaking changes:** None (additive only)
- **Dependencies:** judo-zeta version property (expression model uses Zeta)

## Notes

- **No validator implementation** - import expression validator as dependency
- Execute expression validator with ESM adapter and test models
- Focus is on test infrastructure for dual validation
- Validation rules come from judo-meta-expression, not this project
