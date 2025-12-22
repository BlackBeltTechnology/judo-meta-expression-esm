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

import com.google.common.collect.ImmutableList;
import hu.blackbelt.judo.meta.esm.measure.DurationType;
import hu.blackbelt.judo.meta.esm.measure.Measure;
import hu.blackbelt.judo.meta.esm.namespace.Model;
import hu.blackbelt.judo.meta.esm.namespace.NamespaceElement;
import hu.blackbelt.judo.meta.esm.namespace.Package;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.type.StringType;
import hu.blackbelt.judo.meta.expression.constant.Instance;
import hu.blackbelt.judo.meta.expression.esm.EsmTestModelCreator.EntityCreator;
import hu.blackbelt.judo.meta.expression.esm.EsmTestModelCreator.MeasureCreator;
import hu.blackbelt.judo.meta.expression.object.ObjectVariableReference;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static hu.blackbelt.judo.meta.esm.namespace.util.builder.NamespaceBuilders.newModelBuilder;
import static hu.blackbelt.judo.meta.esm.namespace.util.builder.NamespaceBuilders.newPackageBuilder;
import static hu.blackbelt.judo.meta.esm.type.util.builder.TypeBuilders.newStringTypeBuilder;
import static hu.blackbelt.judo.meta.expression.constant.util.builder.ConstantBuilders.newInstanceBuilder;
import static hu.blackbelt.judo.meta.expression.esm.EsmTestModelCreator.createPackage;
import static hu.blackbelt.judo.meta.expression.object.util.builder.ObjectBuilders.newObjectVariableReferenceBuilder;

/**
 * Performance tests for Expression ESM validation.
 *
 * <p>These tests generate large models with many elements and compare
 * the execution times of EVL and Java (Zeta) validators.</p>
 *
 * <p>Tests are tagged with "performance" to exclude from normal test runs.
 * Run with: {@code mvn test -Dgroups=performance}</p>
 */
@Tag("performance")
public class ExpressionEsmValidationPerformanceTest extends AbstractExpressionEsmValidationTest {

    private static final Logger performanceLog = LoggerFactory.getLogger("performance");

    private static final int DEFAULT_ELEMENT_COUNT = 10_000;

    /**
     * Performance test with 10,000 entities.
     * Compares EVL and Java validator execution times.
     */
    @Test
    void testLargeModelValidationPerformance() throws Exception {
        testPerformance(DEFAULT_ELEMENT_COUNT);
    }

    /**
     * Performance test with configurable element count.
     *
     * @param elementCount number of entities to generate
     */
    private void testPerformance(int elementCount) throws Exception {
        log.info("Generating model with {} elements...", elementCount);

        // Generate large model
        Model esmModel = generateLargeEsmModel(elementCount);

        // Create measure model
        Measure length = new MeasureCreator("Length").withUnit("m").create();
        Measure time = new MeasureCreator("Time").withDurationUnit("s", DurationType.SECOND).create();
        Package measures = createPackage("measures", length, time);
        Model measureModel = newModelBuilder().withName("demo").withElements(Arrays.asList(measures)).build();

        log.info("Model generated. Running performance tests...");

        // Run EVL validation
        long evlTime = runTimedValidation(ValidatorType.EVL, esmModel, measureModel, elementCount);

        // Run Java validation
        long javaTime = runTimedValidation(ValidatorType.JAVA, esmModel, measureModel, elementCount);

        // Calculate speedup
        double speedup = evlTime > 0 ? (double) evlTime / javaTime : 0;

        // Report results
        performanceLog.info("=== Performance Results ({} elements) ===", elementCount);
        performanceLog.info("EVL validation:  {} ms", evlTime);
        performanceLog.info("Java validation: {} ms", javaTime);
        performanceLog.info("Speedup: {:.2f}x", speedup);

        log.info("Performance test completed. EVL: {}ms, Java: {}ms, Speedup: {:.2f}x",
                evlTime, javaTime, speedup);
    }

    /**
     * Run validation and measure execution time.
     *
     * @return execution time in milliseconds
     */
    private long runTimedValidation(
            ValidatorType type,
            Model esmModel,
            Model measureModel,
            int elementCount
    ) throws Exception {
        this.validatorType = type;
        initModels(esmModel, measureModel);

        // Add expressions to model for a more realistic test
        generateExpressions(elementCount / 10); // Add 1/10th of element count as expressions

        // Warm-up run (optional, helps JIT compilation)
        // runValidation(ImmutableList.of(), ImmutableList.of());

        // Timed run
        long startTime = System.currentTimeMillis();
        runValidation(ImmutableList.of(), ImmutableList.of());
        long endTime = System.currentTimeMillis();

        return endTime - startTime;
    }

    /**
     * Generate a large ESM model with the specified number of entities.
     *
     * @param entityCount number of entities to generate
     * @return generated Model
     */
    private Model generateLargeEsmModel(int entityCount) {
        StringType stringType = newStringTypeBuilder()
                .withName("String")
                .withMaxLength(255)
                .build();

        List<NamespaceElement> elements = new ArrayList<>();
        elements.add(stringType);

        // Generate entities in packages of 100
        int packagesCount = (entityCount + 99) / 100;
        for (int p = 0; p < packagesCount; p++) {
            List<NamespaceElement> packageElements = new ArrayList<>();

            int entitiesInPackage = Math.min(100, entityCount - p * 100);
            for (int e = 0; e < entitiesInPackage; e++) {
                int entityIndex = p * 100 + e;
                EntityType entity = new EntityCreator("Entity" + entityIndex)
                        .withAttribute("name" + entityIndex, stringType)
                        .withAttribute("description" + entityIndex, stringType)
                        .create();
                packageElements.add(entity);
            }

            Package pkg = newPackageBuilder()
                    .withName("package" + p)
                    .withElements(packageElements)
                    .build();
            elements.add(pkg);
        }

        return newModelBuilder()
                .withName("demo")
                .withElements(elements)
                .build();
    }

    /**
     * Generate expressions for the model.
     *
     * <p>Creates instance expressions that reference entities from the generated model.
     * Each expression references an entity from the correct package based on its index.</p>
     *
     * @param count number of expressions to generate
     */
    private void generateExpressions(int count) {
        for (int i = 0; i < count; i++) {
            // Calculate which package this entity is in
            int packageIndex = i / 100;

            // Create simple instance expressions
            Instance instance = newInstanceBuilder()
                    .withName("instance" + i)
                    .withElementName(
                            hu.blackbelt.judo.meta.expression.util.builder.ExpressionBuilders
                                    .newTypeNameBuilder()
                                    .withNamespace("demo::package" + packageIndex)
                                    .withName("Entity" + i)
                                    .build()
                    )
                    .build();

            ObjectVariableReference variableRef = newObjectVariableReferenceBuilder()
                    .withVariable(instance)
                    .build();

            expressionModel.addContent(instance);
            expressionModel.addContent(variableRef);
        }
    }

    /**
     * Small performance test for CI environments (fewer elements).
     */
    @Test
    @Tag("performance")
    void testSmallModelValidationPerformance() throws Exception {
        testPerformance(1_000);
    }
}
