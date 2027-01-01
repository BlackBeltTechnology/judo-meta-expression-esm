# AGENTS.md — `builder-jql-esm-test/src/test/java/hu/blackbelt/judo/meta/expression/builder/jql/esm`

JUnit tests of the JQL expression builder against ESM models. One abstract base sets up resources and helpers; two concrete classes hold the cases.

| File | Purpose |
| --- | --- |
| `AbstractEsmJqlExpressionBuilderTest.java` | Base class: `initResources(Model)` builds `EsmModelAdapter` and `JqlExpressionBuilder`. `createExpression(...)` and `createExpressionWithInput(...)` assert non-null. `@WithDefaultModel` calls `initResources(null)`, so the ESM resource gets no content (the measure model is still loaded). |
| `EsmJqlDerivedExpressionTest.java` | Derived attributes, derived references, lambdas and circular references. `testDerivedReference` has its `JNG-1699` assertions commented out. `testDerivedSelf` asserts nothing beyond building the expression. |
| `EsmJqlExpressionBuilderTest.java` | Main JQL cases: `testConstants`, `testMeasures`, `testCast`, `testEnums`, `testSequence`, and parameterized equality and non-FQN name tests. The `TODO: !container(...)` case is not covered. |
