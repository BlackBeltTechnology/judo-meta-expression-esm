# osgi-itest Specification

## Purpose
Verifies that the Expression ESM Adapter bundles resolve correctly and function as expected within a real OSGi runtime environment (Apache Karaf), ensuring that all package imports, service registrations, and bundle dependencies are satisfied.

## Architecture
The integration test module uses:

- **ExpressionWithESMAdapterBundleITest** — Pax Exam test class that boots a Karaf 4.4.7 container, installs the adapter bundle and its dependencies, and verifies bundle resolution
- **Pax Exam 4.13.5** — OSGi integration testing framework that manages container lifecycle
- Test configuration provisions bundles from Maven artifacts and P2 repositories

The test runs in a full Karaf container, not a mocked environment, to catch real-world OSGi wiring issues such as missing imports, version range mismatches, and unsatisfied requirements.

## Requirements

### Requirement: Bundle Resolution
The adapter OSGi bundle SHALL resolve successfully in a Karaf container with all Import-Package dependencies satisfied.

#### Scenario: Bundle resolves in Karaf
- **GIVEN** a Karaf 4.5.1 container with EMF, ESM, Expression, and Measure bundles installed
- **WHEN** the `hu.blackbelt.judo.meta.expression.model.adapter.esm` bundle is installed
- **THEN** the bundle reaches ACTIVE or RESOLVED state without errors

### Requirement: Package Import Satisfaction
All packages declared in the bundle's `Import-Package` manifest header SHALL be resolvable from the installed bundle set.

#### Scenario: ESM packages available
- **GIVEN** the ESM model bundles are installed
- **WHEN** the adapter bundle attempts to resolve ESM packages (`hu.blackbelt.judo.meta.esm.*`)
- **THEN** all non-optional ESM package imports are satisfied

#### Scenario: Expression packages available
- **GIVEN** the Expression model bundles are installed
- **WHEN** the adapter bundle attempts to resolve Expression packages (`hu.blackbelt.judo.meta.expression.*`)
- **THEN** all expression package imports are satisfied

### Requirement: Execution Environment
The bundle SHALL require JavaSE-21 execution environment as specified in its `Require-Capability` manifest header.

#### Scenario: Java 21 environment
- **GIVEN** a Karaf container running on Java 21
- **WHEN** the bundle's `Require-Capability` for `osgi.ee` is evaluated
- **THEN** the JavaSE-21 requirement is satisfied
