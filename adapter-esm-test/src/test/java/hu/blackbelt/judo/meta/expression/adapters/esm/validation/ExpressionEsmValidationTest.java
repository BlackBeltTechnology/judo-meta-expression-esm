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
import hu.blackbelt.judo.meta.esm.namespace.Package;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.type.StringType;
import hu.blackbelt.judo.meta.expression.constant.Instance;
import hu.blackbelt.judo.meta.expression.esm.EsmTestModelCreator;
import hu.blackbelt.judo.meta.expression.esm.EsmTestModelCreator.EntityCreator;
import hu.blackbelt.judo.meta.expression.esm.EsmTestModelCreator.MeasureCreator;
import hu.blackbelt.judo.meta.expression.object.ObjectVariableReference;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.Arrays;

import static hu.blackbelt.judo.meta.esm.namespace.util.builder.NamespaceBuilders.newModelBuilder;
import static hu.blackbelt.judo.meta.esm.type.util.builder.TypeBuilders.newStringTypeBuilder;
import static hu.blackbelt.judo.meta.expression.constant.util.builder.ConstantBuilders.newInstanceBuilder;
import static hu.blackbelt.judo.meta.expression.object.util.builder.ObjectBuilders.newObjectVariableReferenceBuilder;
import static hu.blackbelt.judo.meta.expression.esm.EsmTestModelCreator.createPackage;
import static hu.blackbelt.judo.meta.expression.esm.EsmTestModelCreator.createTestModel;

/**
 * Dual validation tests for Expression ESM adapter.
 *
 * <p>Each test runs twice: once with EVL validator and once with Java (Zeta) validator.
 * Both validators should produce identical results.</p>
 */
public class ExpressionEsmValidationTest extends AbstractExpressionEsmValidationTest {

    /**
     * Test validation with a valid empty expression model.
     * Both validators should pass with no errors or warnings.
     */
    @ParameterizedTest(name = "testEmptyExpressionModel [{0}]")
    @EnumSource(ValidatorType.class)
    void testEmptyExpressionModel(ValidatorType type) throws Exception {
        this.validatorType = type;

        // Create minimal ESM model
        StringType stringType = newStringTypeBuilder().withName("String").withMaxLength(255).build();
        EntityType order = new EntityCreator("Order").withAttribute("name", stringType).create();
        Model esmModel = createTestModel(stringType, order);

        // Create measure model
        Measure length = new MeasureCreator("Length").withUnit("m").create();
        Measure time = new MeasureCreator("Time").withDurationUnit("s", DurationType.SECOND).create();
        Package measures = createPackage("measures", length, time);
        Model measureModel = newModelBuilder().withName("demo").withElements(Arrays.asList(measures)).build();

        initModels(esmModel, measureModel);

        // Run validation - empty expression model should have no errors
        runValidation(
                ImmutableList.of(), // no expected errors
                ImmutableList.of()  // no expected warnings
        );
    }

    /**
     * Test validation with a simple valid expression.
     * Tests that a basic object variable reference validates correctly.
     */
    @ParameterizedTest(name = "testValidObjectVariableReference [{0}]")
    @EnumSource(ValidatorType.class)
    void testValidObjectVariableReference(ValidatorType type) throws Exception {
        this.validatorType = type;

        // Create ESM model with entity
        StringType stringType = newStringTypeBuilder().withName("String").withMaxLength(255).build();
        EntityType customer = new EntityCreator("Customer").withAttribute("name", stringType).create();
        Model esmModel = createTestModel(stringType, customer);

        // Create measure model
        Measure length = new MeasureCreator("Length").withUnit("m").create();
        Package measures = createPackage("measures", length);
        Model measureModel = newModelBuilder().withName("demo").withElements(Arrays.asList(measures)).build();

        initModels(esmModel, measureModel);

        // Create valid expression: reference to Customer instance
        Instance customerInstance = newInstanceBuilder()
                .withName("self")
                .withElementName(modelAdapter.buildTypeName(customer).get())
                .build();
        ObjectVariableReference variableRef = newObjectVariableReferenceBuilder()
                .withVariable(customerInstance)
                .build();

        // Add expression to model
        expressionModel.addContent(customerInstance);
        expressionModel.addContent(variableRef);

        // Run validation - should pass with no errors
        runValidation(
                ImmutableList.of(),
                ImmutableList.of()
        );
    }

    /**
     * Test validation with multiple entities and relations.
     * Tests a more complex model structure.
     */
    @ParameterizedTest(name = "testComplexModelValidation [{0}]")
    @EnumSource(ValidatorType.class)
    void testComplexModelValidation(ValidatorType type) throws Exception {
        this.validatorType = type;

        // Create ESM model with multiple related entities
        StringType stringType = newStringTypeBuilder().withName("String").withMaxLength(255).build();

        EntityType address = new EntityCreator("Address")
                .withAttribute("street", stringType)
                .withAttribute("city", stringType)
                .create();

        EntityType order = new EntityCreator("Order")
                .withAttribute("orderNumber", stringType)
                .create();

        EntityType customer = new EntityCreator("Customer")
                .withAttribute("name", stringType)
                .withObjectRelation("address", address)
                .withCollectionRelation("orders", order)
                .create();

        Package entities = createPackage("entities", address, order, customer);
        Model esmModel = createTestModel(stringType, entities);

        // Create measure model
        Measure length = new MeasureCreator("Length").withUnit("m").create();
        Package measures = createPackage("measures", length);
        Model measureModel = newModelBuilder().withName("demo").withElements(Arrays.asList(measures)).build();

        initModels(esmModel, measureModel);

        // Create valid expression referencing customer
        Instance customerInstance = newInstanceBuilder()
                .withName("self")
                .withElementName(modelAdapter.buildTypeName(customer).get())
                .build();

        expressionModel.addContent(customerInstance);

        // Run validation - should pass
        runValidation(
                ImmutableList.of(),
                ImmutableList.of()
        );
    }
}
