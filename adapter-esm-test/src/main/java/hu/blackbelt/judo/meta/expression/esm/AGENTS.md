# AGENTS.md — `adapter-esm-test/src/main/java/hu/blackbelt/judo/meta/expression/esm`

Main-scope code of the `adapter-esm-test` module: builds ESM test models in code with fluent creators and static factory methods.

| File | Purpose |
| --- | --- |
| `EsmTestModelCreator.java` | Fluent test-model builders: `MeasureCreator`, `EntityCreator`, `createRelation`, `createAttribute`, `createComplexQuery`, `createEnum`, `createTestModel`. `createRelation` and `createAttribute` set `DERIVED` only for a non-blank getter, otherwise `STORED`. `EntityCreator.create()` maps each entity to itself. |
