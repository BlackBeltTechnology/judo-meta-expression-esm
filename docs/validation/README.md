# Expression ESM Validation

This module provides dual validation testing infrastructure for expression models using the ESM (Enterprise Service Model) adapter.

## Overview

The validation tests run expression validation from the [judo-meta-expression](https://github.com/BlackBeltTechnology/judo-meta-expression) project using both:

- **EVL (Epsilon Validation Language)** - Traditional validation using Epsilon scripts
- **Java (Zeta framework)** - Native Java validation for better IDE support and performance

Both validators are imported from judo-meta-expression - no validators are implemented in this project.

## Test Infrastructure

### ValidatorType Enum

Selector for choosing which validation engine to use:

```java
public enum ValidatorType {
    EVL,   // Epsilon Validation Language
    JAVA   // Zeta Java validation
}
```

### AbstractExpressionEsmValidationTest

Base class providing common test infrastructure:

- Model initialization (ESM, Measure, Expression models)
- EsmModelAdapter setup
- Validator execution (EVL or Java based on type)
- Result comparison

### Usage Example

```java
public class MyValidationTest extends AbstractExpressionEsmValidationTest {

    @ParameterizedTest(name = "testMyValidation [{0}]")
    @EnumSource(ValidatorType.class)
    void testMyValidation(ValidatorType type) throws Exception {
        this.validatorType = type;

        // Build ESM model
        Model esmModel = createTestModel(...);
        initModels(esmModel, measureModel);

        // Add expressions to validate
        expressionModel.addContent(...);

        // Run validation
        runValidation(
            ImmutableList.of(),  // expected errors
            ImmutableList.of()   // expected warnings
        );
    }
}
```

## Performance Testing

Performance tests compare EVL and Java validator execution times:

```bash
# Run performance tests
mvn test -Dgroups=performance
```

Tests generate models with 10,000 elements and measure:
- EVL validation time
- Java validation time
- Speedup ratio

## Related Documentation

- [Zeta Validation Framework](https://github.com/BlackBeltTechnology/judo-zeta) - Java validation framework documentation
- [judo-meta-expression](https://github.com/BlackBeltTechnology/judo-meta-expression) - Expression metamodel and validators
- [judo-meta-esm](https://github.com/BlackBeltTechnology/judo-meta-esm) - ESM metamodel with similar dual validation pattern
