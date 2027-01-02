# AGENTS.md — `adapter-esm-test/src/test/java/hu/blackbelt/judo/meta/expression/adapters/esm/validation`

Validation tests of the ESM expression adapter. `ExpressionEsmValidationTest` runs each test once with EVL and once with JAVA (Zeta) through `ValidatorType`. The performance test runs both engines inside one method.

| File | Purpose |
| --- | --- |
| `AbstractExpressionEsmValidationTest.java` | Base class: `initModels(Model, Model)` creates ESM, measure and expression resources and `modelAdapter`. `runValidation` calls EVL `validateExpression`, or JAVA by reflection on `ExpressionZetaValidator`, which is skipped via `Assumptions` when missing. |
| `ExpressionEsmValidationPerformanceTest.java` | Tests tagged `performance`: 10,000 and 1,000 entities. Each run validates with EVL and JAVA and logs times. The log format `{:.2f}` is not an SLF4J placeholder, so `{:.2f}` prints as text and the speedup value is not shown. `speedup` has no zero check on `javaTime`. |
| `ExpressionEsmValidationTest.java` | Dual EVL/JAVA tests via `@EnumSource(ValidatorType.class)`: `testEmptyExpressionModel`, `testValidObjectVariableReference`, `testComplexModelValidation`. All expect no errors or warnings. `testComplexModelValidation` adds only an `Instance`. |
| `ValidatorType.java` | Enum `EVL` and `JAVA` selecting the engine in `AbstractExpressionEsmValidationTest`. Holds no logic. Javadoc names `ExpressionValidator.validateExpression()` and `ExpressionZetaValidator.validateExpression()`. |
