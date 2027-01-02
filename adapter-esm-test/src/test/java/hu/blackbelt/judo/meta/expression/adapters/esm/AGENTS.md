# AGENTS.md — `adapter-esm-test/src/test/java/hu/blackbelt/judo/meta/expression/adapters/esm`

JUnit tests of `EsmModelAdapter` on ESM models built in code with `EsmTestModelCreator`. The `validation` subdirectory holds the validation tests.

| File | Purpose |
| --- | --- |
| `EsmModelAdapterTest.java` | Tests adapter lookups (type names, measures, units, dimensions, references, attributes, supertypes). `setUp` builds the `measures` package with `Mass`, `Length`, `Time` and `Velocity`. `initResources` declares a local `measureModelResourceSupport` that shadows the field of the same name, so the field is never set. |
