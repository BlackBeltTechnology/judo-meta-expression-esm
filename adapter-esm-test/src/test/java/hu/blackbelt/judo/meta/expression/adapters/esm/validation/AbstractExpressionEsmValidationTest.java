package hu.blackbelt.judo.meta.expression.adapters.esm.validation;

/*-
 * #%L
 * JUDO :: Expression :: ESM Adapter :: Test
 * %%
 * Copyright (C) 2018 - 2022 BlackBelt Technology
 * %%
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * http://www.eclipse.org/legal/epl-2.0.
 *
 * This Source Code may also be made available under the following Secondary
 * Licenses when the conditions for such availability set forth in the Eclipse
 * Public License, v. 2.0 are satisfied: GNU General Public License, version 2
 * with the GNU Classpath Exception which is
 * available at https://www.gnu.org/software/classpath/license.html.
 *
 * SPDX-License-Identifier: EPL-2.0 OR GPL-2.0 WITH Classpath-exception-2.0
 * #L%
 */

import hu.blackbelt.judo.meta.esm.namespace.Model;
import hu.blackbelt.judo.meta.esm.runtime.EsmModel;
import hu.blackbelt.judo.meta.esm.support.EsmModelResourceSupport;
import hu.blackbelt.judo.meta.expression.adapters.ModelAdapter;
import hu.blackbelt.judo.meta.expression.adapters.esm.EsmModelAdapter;
import hu.blackbelt.judo.meta.expression.runtime.ExpressionModel;
import hu.blackbelt.judo.meta.expression.runtime.ExpressionValidationException;
import hu.blackbelt.judo.meta.measure.support.MeasureModelResourceSupport;
import org.eclipse.emf.common.util.URI;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Assumptions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Method;
import java.util.Collection;

import static hu.blackbelt.judo.meta.esm.support.EsmModelResourceSupport.esmModelResourceSupportBuilder;
import static hu.blackbelt.judo.meta.expression.runtime.ExpressionModel.buildExpressionModel;
import static hu.blackbelt.judo.meta.expression.runtime.ExpressionValidator.validateExpression;

/**
 * Abstract base class for Expression ESM validation tests.
 *
 * <p>Provides common infrastructure for testing both EVL and Java validators
 * with the same test cases using JUnit 5 parameterized tests.</p>
 *
 * <p>This class imports and executes the expression validator from judo-meta-expression.
 * No validators are implemented in this project.</p>
 *
 * <p>Note: Java (Zeta) validation tests will be skipped if ExpressionZetaValidator
 * is not available in the classpath. This allows the tests to run even when only
 * EVL validation is available.</p>
 *
 * <p>Example usage:</p>
 * <pre>{@code
 * public class ExpressionEsmValidationTest extends AbstractExpressionEsmValidationTest {
 *
 *     @ParameterizedTest(name = "testValidExpression [{0}]")
 *     @EnumSource(ValidatorType.class)
 *     void testValidExpression(ValidatorType type) throws Exception {
 *         this.validatorType = type;
 *         initModels();
 *
 *         // ... build ESM model and expression model ...
 *
 *         runValidation(
 *             ImmutableList.of(), // expected errors
 *             ImmutableList.of()  // expected warnings
 *         );
 *     }
 * }
 * }</pre>
 *
 * @see ValidatorType
 */
public abstract class AbstractExpressionEsmValidationTest {

    protected final Logger log = LoggerFactory.getLogger(getClass());

    protected static final String ESM_RESOURCE_URI = "urn:esm.judo-meta-esm";
    protected static final String EXPRESSION_RESOURCE_URI = "urn:expression.judo-meta-expression";
    protected static final String MEASURE_RESOURCE_URI = "urn:measure.judo-meta-measure";

    private static final String ZETA_VALIDATOR_CLASS = "hu.blackbelt.judo.meta.expression.validation.ExpressionZetaValidator";
    private static final Boolean ZETA_VALIDATOR_AVAILABLE = isZetaValidatorAvailable();

    protected EsmModelResourceSupport esmModelResourceSupport;
    protected MeasureModelResourceSupport measureModelResourceSupport;
    protected ExpressionModel expressionModel;
    protected EsmModelAdapter modelAdapter;
    protected ValidatorType validatorType;

    /**
     * Check if the ExpressionZetaValidator class is available on the classpath.
     */
    private static boolean isZetaValidatorAvailable() {
        try {
            Class.forName(ZETA_VALIDATOR_CLASS);
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    /**
     * Check if the Zeta (Java) validator is available.
     *
     * @return true if ExpressionZetaValidator is on the classpath
     */
    protected static boolean isJavaValidatorAvailable() {
        return ZETA_VALIDATOR_AVAILABLE;
    }

    /**
     * Initialize the test with fresh models.
     * Call this at the start of each parameterized test method.
     *
     * @param esmModel the ESM model to use (can include measure definitions)
     */
    protected void initModels(Model esmModel) {
        initModels(esmModel, null);
    }

    /**
     * Initialize the test with fresh models.
     * Call this at the start of each parameterized test method.
     *
     * @param esmModel the ESM model to use
     * @param measureModel separate measure model (optional, can be null if measures are in esmModel)
     */
    protected void initModels(Model esmModel, Model measureModel) {
        // Initialize ESM model
        esmModelResourceSupport = esmModelResourceSupportBuilder()
                .uri(URI.createURI(ESM_RESOURCE_URI))
                .build();
        if (esmModel != null) {
            esmModelResourceSupport.addContent(esmModel);
        }

        // Initialize measure model (use ESM resource if no separate measure model)
        measureModelResourceSupport = MeasureModelResourceSupport.measureModelResourceSupportBuilder()
                .uri(URI.createURI(MEASURE_RESOURCE_URI))
                .build();
        if (measureModel != null) {
            measureModelResourceSupport.addContent(measureModel);
        }

        // Initialize expression model
        expressionModel = buildExpressionModel()
                .name("test-expression")
                .uri(URI.createURI(EXPRESSION_RESOURCE_URI))
                .build();

        // Create model adapter
        modelAdapter = new EsmModelAdapter(
                esmModelResourceSupport.getResourceSet(),
                measureModelResourceSupport.getResourceSet()
        );
    }

    /**
     * Run validation using the selected validator type.
     *
     * <p>This method executes the expression validator from judo-meta-expression
     * using either EVL or Java (Zeta) validation depending on the validatorType.</p>
     *
     * <p>If Java validation is selected but ExpressionZetaValidator is not available,
     * the test will be skipped with an assumption failure.</p>
     *
     * @param expectedErrors expected error constraint names (empty collection if no errors expected)
     * @param expectedWarnings expected warning constraint names (empty collection if no warnings expected)
     * @throws Exception if validation fails unexpectedly
     */
    protected void runValidation(
            Collection<String> expectedErrors,
            Collection<String> expectedWarnings
    ) throws Exception {
        Assertions.assertNotNull(expressionModel, "Expression model must be initialized");
        Assertions.assertNotNull(modelAdapter, "Model adapter must be initialized");
        Assertions.assertNotNull(validatorType, "Validator type must be set");

        log.info("Running {} validation...", validatorType);

        try {
            switch (validatorType) {
                case EVL:
                    runEvlValidation(expectedErrors, expectedWarnings);
                    break;
                case JAVA:
                    runJavaValidation(expectedErrors, expectedWarnings);
                    break;
                default:
                    throw new IllegalStateException("Unknown validator type: " + validatorType);
            }
            log.info("{} validation passed", validatorType);
        } catch (ExpressionValidationException ex) {
            log.error("{} validation failed", validatorType, ex);
            throw ex;
        }
    }

    /**
     * Run EVL-based validation using ExpressionValidator.
     */
    private void runEvlValidation(
            Collection<String> expectedErrors,
            Collection<String> expectedWarnings
    ) throws ExpressionValidationException {
        validateExpression(
                log,
                expressionModel,
                modelAdapter,
                "ESM",
                esmModelResourceSupport.getResource(),
                "MEASURE",
                measureModelResourceSupport.getResource(),
                expectedErrors,
                expectedWarnings
        );
    }

    /**
     * Run Java-based (Zeta) validation using ExpressionZetaValidator.
     *
     * <p>If ExpressionZetaValidator is not available on the classpath,
     * the test will be skipped.</p>
     */
    private void runJavaValidation(
            Collection<String> expectedErrors,
            Collection<String> expectedWarnings
    ) throws Exception {
        // Skip test if Zeta validator is not available
        Assumptions.assumeTrue(
                ZETA_VALIDATOR_AVAILABLE,
                "ExpressionZetaValidator is not available - skipping Java validation test"
        );

        // Use reflection to invoke the validator
        Class<?> validatorClass = Class.forName(ZETA_VALIDATOR_CLASS);
        Method validateMethod = validatorClass.getMethod(
                "validateExpression",
                Logger.class,
                ExpressionModel.class,
                Object.class, // ModelAdapter
                Collection.class,
                Collection.class,
                boolean.class
        );

        try {
            validateMethod.invoke(
                    null, // static method
                    log,
                    expressionModel,
                    modelAdapter,
                    expectedErrors,
                    expectedWarnings,
                    false // Sequential for deterministic results
            );
        } catch (java.lang.reflect.InvocationTargetException e) {
            if (e.getCause() instanceof ExpressionValidationException) {
                throw (ExpressionValidationException) e.getCause();
            }
            throw e;
        }
    }

    /**
     * Get the ESM model resource support for adding content.
     */
    protected EsmModelResourceSupport getEsmModelResourceSupport() {
        return esmModelResourceSupport;
    }

    /**
     * Get the expression model for adding expressions.
     */
    protected ExpressionModel getExpressionModel() {
        return expressionModel;
    }

    /**
     * Get the model adapter for building type names and other adapter operations.
     */
    protected EsmModelAdapter getModelAdapter() {
        return modelAdapter;
    }
}
