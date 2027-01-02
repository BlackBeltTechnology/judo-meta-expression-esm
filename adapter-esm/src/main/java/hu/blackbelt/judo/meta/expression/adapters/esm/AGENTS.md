# AGENTS.md — `adapter-esm/src/main/java/hu/blackbelt/judo/meta/expression/adapters/esm`

Package of the ESM adapter: binds the expression metamodel to ESM models and their measure metamodel, for validation and building. Entry points are `ExpressionValidatorOnEsm` and `EsmModelAdapter`.

| File | Purpose |
| --- | --- |
| `EsmMeasureProvider.java` | Implements `MeasureProvider<Measure, Unit>` over an ESM `ResourceSet`: `getMeasures()`, `getUnits()`, `getBaseMeasures(Measure)`, `getUnitByNameOrSymbol(...)`. `getBaseMeasures` reads the accumulator by the term's measure but writes it by base measure `m`. `setMeasureChangeHandler` ignores its argument. |
| `EsmModelAdapter.java` | Implements `ModelAdapter` over ESM: `get(TypeName)`, `getReference(...)`, `getAttribute(...)`, `getMeasureOfType(...)`. `isMixin` null-check tests `mr.getBinding()` twice, not `ir`; the `EcoreUtil.equals` branch does compare with `ir`. Setters and `getAttributeDefault` return empty. `parseMeasureName` is unused. |
| `ExpressionValidatorOnEsm.java` | Static `validateExpressionOnEsm(Logger, EsmModel, ExpressionModel, ...)` entry point. Passes the ESM resource set as both model and measure resource set. Throws `ExpressionValidationException`. |
