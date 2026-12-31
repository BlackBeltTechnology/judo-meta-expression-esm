## MODIFIED Requirements

### Requirement: Bundle Resolution
The adapter OSGi bundle SHALL resolve successfully in a Karaf container with all Import-Package dependencies satisfied.

#### Scenario: Bundle resolves in Karaf
- **GIVEN** a Karaf 4.5.1 container with EMF, ESM, Expression, and Measure bundles installed
- **WHEN** the `hu.blackbelt.judo.meta.expression.model.adapter.esm` bundle is installed
- **THEN** the bundle reaches ACTIVE or RESOLVED state without errors
