# AGENTS.md — `osgi-itest/src/test/java/hu/blackbelt/judo/meta/expression/esm/osgi/itest`

Pax Exam / Karaf integration tests for the ESM adapter bundles, with the test model builders and Karaf helpers they use.

| File | Purpose |
| --- | --- |
| `EsmTestModelCreator.java` | Static builders for test ESM models: `createTestModel(NamespaceElement...)`, `createPackage`, `createRelation`, `createAttribute`, `createEnum`. Nested `MeasureCreator` and `EntityCreator` fluent builders. `createAttribute` and `createRelation` set `DERIVED` only when the getter is non-blank; `createPrimitiveQuery` and `createComplexQuery` always set `DERIVED`. |
| `ExpressionWithESMAdapterBundleITest.java` | `config()` installs the expression, ESM, measure and adapter bundles. `testModelValidationEvl` calls `validateExpressionOnEsm`. `testModelValidationZeta` is skipped via `Assume` when `ExpressionZetaValidator` is absent. `getProvisonModelBundle` is misspelt. |
| `KarafFeatureProvider.java` | Pax Exam helpers: `karafConfig(Class)`, `configureVmOptions()`, `getOsgiService(...)`, `waitWebPage(String)`, `sleepOrTimeout(...)`. `configureVmOptions` has a stray backtick inside a `systemProperty` name. `getOsgiService` never closes its `ServiceTracker`. |
