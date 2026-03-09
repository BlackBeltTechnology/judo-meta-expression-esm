package hu.blackbelt.judo.meta.expression.esm.osgi.itest;

/*-
 * #%L
 * JUDO :: Expression :: Model :: ESM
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

import hu.blackbelt.judo.meta.expression.adapters.ModelAdapter;
import hu.blackbelt.judo.meta.expression.adapters.esm.EsmModelAdapter;
import hu.blackbelt.judo.meta.expression.operator.DecimalOperator;
import hu.blackbelt.judo.meta.expression.runtime.ExpressionModel;
import hu.blackbelt.judo.meta.expression.runtime.ExpressionModel.ExpressionValidationException;
import hu.blackbelt.judo.meta.esm.measure.DurationType;
import hu.blackbelt.judo.meta.esm.measure.Measure;
import hu.blackbelt.judo.meta.esm.namespace.Model;
import hu.blackbelt.judo.meta.esm.namespace.Package;
import hu.blackbelt.judo.meta.esm.runtime.EsmModel;
import hu.blackbelt.judo.meta.esm.runtime.EsmModel.EsmValidationException;
import hu.blackbelt.judo.meta.esm.runtime.EsmModel.SaveArguments;
import hu.blackbelt.judo.meta.expression.support.ExpressionModelResourceSupport;
import hu.blackbelt.osgi.utils.osgi.api.BundleTrackerManager;
import lombok.extern.slf4j.Slf4j;
import org.junit.Assume;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.ops4j.pax.exam.Configuration;
import org.ops4j.pax.exam.Option;
import org.ops4j.pax.exam.junit.PaxExam;
import org.ops4j.pax.exam.spi.reactors.ExamReactorStrategy;
import org.ops4j.pax.exam.spi.reactors.PerClass;
import org.osgi.framework.*;

import javax.inject.Inject;
import java.io.*;
import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static hu.blackbelt.judo.meta.expression.adapters.esm.ExpressionValidatorOnEsm.validateExpressionOnEsm;
import static hu.blackbelt.judo.meta.expression.constant.util.builder.ConstantBuilders.newDecimalConstantBuilder;
import static hu.blackbelt.judo.meta.expression.constant.util.builder.ConstantBuilders.newMeasuredDecimalBuilder;
import static hu.blackbelt.judo.meta.expression.esm.osgi.itest.EsmTestModelCreator.createPackage;
import static hu.blackbelt.judo.meta.expression.esm.osgi.itest.KarafFeatureProvider.karafConfig;
import static hu.blackbelt.judo.meta.expression.numeric.util.builder.NumericBuilders.newDecimalArithmeticExpressionBuilder;
import static hu.blackbelt.judo.meta.expression.runtime.ExpressionModel.buildExpressionModel;
import static hu.blackbelt.judo.meta.esm.namespace.util.builder.NamespaceBuilders.*;
import static hu.blackbelt.judo.meta.esm.runtime.EsmModel.buildEsmModel;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.ops4j.pax.exam.CoreOptions.*;
import static org.ops4j.pax.exam.OptionUtils.combine;
import static org.ops4j.pax.swissbox.core.BundleUtils.getBundle;
import static org.ops4j.pax.tinybundles.core.TinyBundles.bundle;
import static org.ops4j.pax.tinybundles.core.TinyBundles.withBnd;

@RunWith(PaxExam.class)
@ExamReactorStrategy(PerClass.class)
@Slf4j
public class ExpressionWithESMAdapterBundleITest {

    public static final String HU_BLACKBELT_JUDO_META_EXPRESSION_OSGI = "hu.blackbelt.judo.meta.expression.osgi";
    public static final String HU_BLACKBELT_JUDO_META_EXPRESSION_MODEL_ADAPTER_MEASURE = "hu.blackbelt.judo.meta.expression.model.adapter.measure";
    public static final String HU_BLACKBELT_JUDO_META = "hu.blackbelt.judo.meta";
    public static final String HU_BLACKBELT_JUDO_META_EXPRESSION_MODEL_ADAPTER_ESM = "hu.blackbelt.judo.meta.expression.model.adapter.esm";
    public static final String HU_BLACKBELT_JUDO_META_MEASURE_OSGI = "hu.blackbelt.judo.meta.measure.osgi";
    public static final String HU_BLACKBELT_JUDO_META_ESM_OSGI = "hu.blackbelt.judo.meta.esm.osgi";

    private static final String DEMO_ESM = "northwind-esm";
    private static final String DEMO_EXPRESSION = "t002";

    private Map<String, Measure> measureMap = new HashMap<>();
    private Model measureModel;

    @Inject
    protected BundleTrackerManager bundleTrackerManager;

    @Inject
    BundleContext bundleContext;

    @Inject
    EsmModel esmModel;

    @Inject
    ExpressionModel expressionModel;

    @Configuration
    public Option[] config() throws IOException, ExpressionValidationException, EsmValidationException {

        return combine(karafConfig(this.getClass()),
                mavenBundle(maven()
                        .groupId(HU_BLACKBELT_JUDO_META)
                        .artifactId(HU_BLACKBELT_JUDO_META_EXPRESSION_OSGI)
                        .versionAsInProject()),

                mavenBundle(maven()
                        .groupId(HU_BLACKBELT_JUDO_META)
                        .artifactId(HU_BLACKBELT_JUDO_META_ESM_OSGI)
                        .versionAsInProject()),

                mavenBundle(maven()
                        .groupId(HU_BLACKBELT_JUDO_META)
                        .artifactId(HU_BLACKBELT_JUDO_META_MEASURE_OSGI)
                        .versionAsInProject()),

                mavenBundle(maven()
                        .groupId(HU_BLACKBELT_JUDO_META)
                        .artifactId(HU_BLACKBELT_JUDO_META_EXPRESSION_MODEL_ADAPTER_ESM)
                        .versionAsInProject()),

                mavenBundle(maven()
                        .groupId(HU_BLACKBELT_JUDO_META)
                        .artifactId(HU_BLACKBELT_JUDO_META_EXPRESSION_MODEL_ADAPTER_MEASURE)
                        .versionAsInProject()),
                getProvisonModelBundle()

        );
    }

    @Test
    public void testBundleActive() {
        assertNotNull(getBundle(bundleContext, HU_BLACKBELT_JUDO_META_EXPRESSION_OSGI));
        assertEquals(Bundle.ACTIVE, getBundle(bundleContext, HU_BLACKBELT_JUDO_META_EXPRESSION_OSGI)
                .getState());

        assertNotNull(getBundle(bundleContext, HU_BLACKBELT_JUDO_META_ESM_OSGI));
        assertEquals(Bundle.ACTIVE, getBundle(bundleContext, HU_BLACKBELT_JUDO_META_ESM_OSGI)
                .getState());

        assertNotNull(getBundle(bundleContext, HU_BLACKBELT_JUDO_META_MEASURE_OSGI));
        assertEquals(Bundle.ACTIVE, getBundle(bundleContext, HU_BLACKBELT_JUDO_META_MEASURE_OSGI)
                .getState());

        assertNotNull(getBundle(bundleContext, HU_BLACKBELT_JUDO_META_EXPRESSION_MODEL_ADAPTER_ESM));
        assertEquals(Bundle.ACTIVE, getBundle(bundleContext, HU_BLACKBELT_JUDO_META_EXPRESSION_MODEL_ADAPTER_ESM)
                .getState());

        assertNotNull(getBundle(bundleContext, HU_BLACKBELT_JUDO_META_EXPRESSION_MODEL_ADAPTER_MEASURE));
        assertEquals(Bundle.ACTIVE, getBundle(bundleContext, HU_BLACKBELT_JUDO_META_EXPRESSION_MODEL_ADAPTER_MEASURE)
                .getState());

    }

    public Option getProvisonModelBundle() throws IOException, ExpressionValidationException, EsmValidationException {
        return provision(
                getEsmModelBundle(),
                getExpressionModelBundle()
        );
    }

    private InputStream getEsmModelBundle() throws IOException, EsmValidationException {

        EsmModel esmModel = buildEsmModel()
                .build();

        Model model = createMeasureModel();
        esmModel.addContent(model);

        ByteArrayOutputStream os = new ByteArrayOutputStream();

        esmModel.saveEsmModel(SaveArguments.esmSaveArgumentsBuilder().outputStream(os));

        return bundle()
                .add( "model/" + DEMO_ESM + ".judo-meta-esm",
                        new ByteArrayInputStream(os.toByteArray()))
                .set( Constants.BUNDLE_MANIFESTVERSION, "2")
                .set( Constants.BUNDLE_SYMBOLICNAME, DEMO_ESM + "-esm" )
                .set( "Esm-Models", "file=model/" + DEMO_ESM + ".judo-meta-esm;name=" + DEMO_ESM)
                .build( withBnd());
    }

    private Model createMeasureModel() {
        Measure mass = new EsmTestModelCreator.MeasureCreator("Mass").withUnit("kg").create();
        measureMap.put("Mass", mass);
        Measure length = new EsmTestModelCreator.MeasureCreator("Length").withUnit("m").withUnit("cm").create();
        measureMap.put("Length", length);
        Measure time = new EsmTestModelCreator.MeasureCreator("Time").withDurationUnit("s", DurationType.SECOND).create();
        measureMap.put("Time", time);
        Measure velocity = new EsmTestModelCreator.MeasureCreator("Velocity").withUnit("m/s").withTerm(length.getUnits().get(0), 1).withTerm(time.getUnits().get(0), -1).create();
        measureMap.put("Velocity", velocity);
        Package measures = createPackage("measures", mass, length, time, velocity);
        return newModelBuilder().withName("demo").withElements(Arrays.asList(measures)).build();
    }

    private InputStream getExpressionModelBundle() throws IOException, ExpressionValidationException {

        ExpressionModel expressionModel = buildExpressionModel()
                .name(DEMO_EXPRESSION)
                .build();

        populateExpressionModel(expressionModel);

        ByteArrayOutputStream os = new ByteArrayOutputStream();

        expressionModel.saveExpressionModel(hu.blackbelt.judo.meta.expression.runtime.ExpressionModel.SaveArguments
                .expressionSaveArgumentsBuilder().outputStream(os));

        return bundle()
                .add( "model/" + DEMO_EXPRESSION + ".judo-meta-expression",
                        new ByteArrayInputStream(os.toByteArray()))
                .set( Constants.BUNDLE_MANIFESTVERSION, "2")
                .set( Constants.BUNDLE_SYMBOLICNAME, DEMO_EXPRESSION + "-expression" )
                .set( "Expression-Models", "file=model/" + DEMO_EXPRESSION + ".judo-meta-expression;name=" + DEMO_EXPRESSION)
                .build( withBnd());
    }

    @Test
    public void testModelValidationEvl() throws Exception {
        log.info("Running EVL validation...");
        validateExpressionOnEsm(log, esmModel, expressionModel);
        log.info("EVL validation passed");
    }

    /**
     * Test Zeta (Java) validation in OSGi context.
     *
     * <p>This test uses reflection to invoke the ExpressionZetaValidator
     * since it may not be available in the released expression model.
     * The test is skipped if the validator is not available.</p>
     */
    @Test
    public void testModelValidationZeta() throws Exception {
        final String ZETA_VALIDATOR_CLASS = "hu.blackbelt.judo.meta.expression.validation.ExpressionZetaValidator";

        // Check if Zeta validator is available
        Class<?> validatorClass;
        try {
            validatorClass = Class.forName(ZETA_VALIDATOR_CLASS);
        } catch (ClassNotFoundException e) {
            log.info("ExpressionZetaValidator not available - skipping Zeta validation test");
            Assume.assumeTrue("ExpressionZetaValidator is not available", false);
            return;
        }

        log.info("Running Zeta (Java) validation...");

        // Create model adapter
        EsmModelAdapter modelAdapter = new EsmModelAdapter(
                esmModel.getResourceSet(),
                esmModel.getResourceSet()
        );

        // Use reflection to invoke the validator
        try {
            Method validateMethod = validatorClass.getMethod(
                    "validateExpression",
                    org.slf4j.Logger.class,
                    ExpressionModel.class,
                    ModelAdapter.class,
                    Collection.class,
                    Collection.class,
                    boolean.class
            );

            validateMethod.invoke(
                    null, // static method
                    log,
                    expressionModel,
                    modelAdapter,
                    Collections.emptyList(), // expected errors
                    Collections.emptyList(), // expected warnings
                    false // sequential for deterministic results
            );

            log.info("Zeta validation passed");
        } catch (java.lang.reflect.InvocationTargetException e) {
            if (e.getCause() instanceof ExpressionValidationException) {
                throw (ExpressionValidationException) e.getCause();
            }
            throw new RuntimeException("Zeta validation failed", e.getCause());
        }
    }



    public void populateExpressionModel(ExpressionModel expressionModel) {
        ExpressionModelResourceSupport expressionModelResourceSupport = expressionModel.getExpressionModelResourceSupport();
        // Valid: 1[kg] + 2[kg] - adding same measure
        expressionModelResourceSupport.addContent(newDecimalArithmeticExpressionBuilder()
                .withLeft(newMeasuredDecimalBuilder().withValue(BigDecimal.ONE).withUnitName("kg").build())
                .withOperator(DecimalOperator.ADD)
                .withRight(newMeasuredDecimalBuilder().withValue(BigDecimal.valueOf(2)).withUnitName("kg").build())
                .build());

        // Valid: 1[kg] * 10 - measured times dimensionless
        expressionModelResourceSupport.addContent(newDecimalArithmeticExpressionBuilder()
                .withLeft(newMeasuredDecimalBuilder().withValue(BigDecimal.ONE).withUnitName("kg").build())
                .withOperator(DecimalOperator.MULTIPLY)
                .withRight(newDecimalConstantBuilder().withValue(BigDecimal.TEN).build())
                .build());

        // Valid: 1[cm] + 10[m] - adding same measure (Length) with different units
        expressionModelResourceSupport.addContent(newDecimalArithmeticExpressionBuilder()
                .withLeft(newMeasuredDecimalBuilder().withValue(BigDecimal.ONE).withUnitName("cm").build())
                .withOperator(DecimalOperator.ADD)
                .withRight(newMeasuredDecimalBuilder().withValue(BigDecimal.TEN).withUnitName("m").build())
                .build());

        // Valid: 1 + 10 - dimensionless addition
        expressionModelResourceSupport.addContent(newDecimalArithmeticExpressionBuilder()
                .withLeft(newDecimalConstantBuilder().withValue(BigDecimal.ONE).build())
                .withOperator(DecimalOperator.ADD)
                .withRight(newDecimalConstantBuilder().withValue(BigDecimal.TEN).build())
                .build());

    }

}
