package hu.blackbelt.judo.meta.expression.builder.jql.esm;

/*-
 * #%L
 * JUDO :: Expression :: ESM Adapter :: JQL builder :: Test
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

import hu.blackbelt.judo.meta.esm.measure.DurationType;
import hu.blackbelt.judo.meta.esm.measure.MeasuredType;
import hu.blackbelt.judo.meta.esm.namespace.Package;
import hu.blackbelt.judo.meta.esm.structure.Class;
import hu.blackbelt.judo.meta.esm.structure.*;
import hu.blackbelt.judo.meta.esm.structure.util.builder.*;
import hu.blackbelt.judo.meta.esm.type.*;
import hu.blackbelt.judo.meta.esm.type.util.builder.BooleanTypeBuilder;
import hu.blackbelt.judo.meta.esm.type.util.builder.StringTypeBuilder;
import hu.blackbelt.judo.meta.expression.*;
import hu.blackbelt.judo.meta.expression.builder.jql.JqlExpressionBuildException;
import hu.blackbelt.judo.meta.expression.constant.*;
import hu.blackbelt.judo.meta.expression.constant.util.builder.ConstantBuilders;
import hu.blackbelt.judo.meta.expression.logical.*;
import hu.blackbelt.judo.meta.expression.numeric.*;
import hu.blackbelt.judo.meta.expression.operator.*;
import hu.blackbelt.judo.meta.expression.string.*;
import hu.blackbelt.judo.meta.expression.temporal.*;
import hu.blackbelt.judo.meta.jql.jqldsl.DateLiteral;
import hu.blackbelt.judo.meta.jql.runtime.JqlParseException;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigInteger;
import java.time.*;
import java.util.*;
import java.util.Map.Entry;
import java.util.stream.Stream;

import static hu.blackbelt.judo.meta.esm.measure.util.builder.MeasureBuilders.newMeasuredTypeBuilder;
import static hu.blackbelt.judo.meta.esm.structure.util.builder.StructureBuilders.newNamespaceSequenceBuilder;
import static hu.blackbelt.judo.meta.esm.structure.util.builder.StructureBuilders.newTwoWayRelationMemberBuilder;
import static hu.blackbelt.judo.meta.esm.type.util.builder.TypeBuilders.*;
import static hu.blackbelt.judo.meta.expression.builder.jql.expression.JqlNavigationFeatureTransformer.INVALID_ATTRIBUTE_SELECTOR;
import static hu.blackbelt.judo.meta.expression.esm.EsmTestModelCreator.*;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;

@Slf4j
public class EsmJqlExpressionBuilderTest extends AbstractEsmJqlExpressionBuilderTest {

    @Test
    @WithDefaultModel
    void testConstants() {
        createExpression("1");
    }

    @Test
    @WithDefaultModel
    void testUnaryOperations() {
        createExpression("-1");
        createExpression("-1.0");
        createExpression("not true");
    }

    @Test
    void testStringOperations() {
        StringType stringType = newStringTypeBuilder().withName("string").build();
        EntityType category = new EntityCreator("Category").withAttribute("categoryName", stringType).create();
        initResources(createTestModel(stringType, category));
        createExpression(category, "self.categoryName < 'c'");
        // Concatenate
        createExpression("'a'+'b'");
    }

    @Test
    void testStringOperationsRelation() {
        StringType stringType = newStringTypeBuilder().withName("string").build();
        EntityType company = new EntityCreator("Company").withAttribute("companyName", stringType).create();
        EntityType order = new EntityCreator("Order").withObjectRelation("shipper", company).create();
        initResources(createTestModel(stringType, company, order));
        createExpression(order, "self.shipper.companyName + self.shipper.companyName");
        createExpression(order, "'_' + self.shipper.companyName");
    }

    @Test
    void testDateAddition() {
        DateType dateType = newDateTypeBuilder().withName("date").build();
        EntityType company = new EntityCreator("Company").withAttribute("producedOn", dateType).create();
        initResources(createTestModel(dateType, company));
        createExpression(company, "self.producedOn");
        Expression expression = createExpression(company, "self.producedOn + 1[day]");
    }

    @Test
    void testEnums() {
        EnumerationType countryEnum = createEnum("Countries", "HU", "US", "AT");
        EnumerationType titleEnum = createEnum("Titles", "MR", "MS");
        Package enumPackage = createPackage("enums", countryEnum, titleEnum);
        initResources(createTestModel(enumPackage));
        Expression expression = createExpression("1 < 2 ? demo::enums::Countries#AT : demo::enums::Countries#HU");
        assertThrows(IllegalArgumentException.class, () -> createExpression("true ? demo::enums::Countries#AT : demo::enums::Titles#MR"));
    }

    @Test
    void testMeasures() {
        MeasuredType velocityType = newMeasuredTypeBuilder().withName("Velocity").withStoreUnit(measureMap.get("Velocity").getUnits().get(0)).build();
        EntityType vehicle = new EntityCreator("Vehicle").withAttribute("maxSpeed", velocityType).create();
        initResources(createTestModel(createPackage("entities", vehicle), velocityType));

        createExpression("5[demo::measures::Mass#mg]");
        NumericExpression velocityExpression = (NumericExpression) createExpression(vehicle, "self.maxSpeed * 5[demo::measures::Time#s]");
        assertTrue(modelAdapter.isMeasured(velocityExpression));
        assertThat(modelAdapter.buildMeasureName(modelAdapter.getMeasure(velocityExpression).get()).get().getName(), is("Length"));
    }

    @Test
    void testCast() {
        StringType stringType = newStringTypeBuilder().withName("string").build();
        TwoWayRelationMember twr = newTwoWayRelationMemberBuilder()
                .withName("customer")
                .withUpper(1).build();
        Class order = new EntityCreator("Order").withTwoWayRelation(twr).create();
        Class address = new EntityCreator("Address").create();
        Class customer = new EntityCreator("Customer").withTwoWayRelation("orders", order, twr, true).withCollectionRelation("addresses", address).create();
        twr.setTarget(customer);

        Class internationalOrder = new EntityCreator("InternationalOrder").withGeneralization(order).create();
        Class internationalAddress = new EntityCreator("InternationalAddress")
                .withAttribute("country", stringType)
                .withGeneralization(address)
                .create();
        Class company = new EntityCreator("Company").withGeneralization(customer).create();

        initResources(createTestModel(createPackage("entities", order, internationalOrder, customer, address, internationalAddress, company), stringType));
        Expression expression = createExpression(customer, "self=>orders!asCollection(demo::entities::InternationalOrder)");
        Expression expression1 = createExpression(customer, "self=>addresses!sort()!head()!asType(demo::entities::InternationalAddress).country");

        createExpression(order, "self=>customer!asType(demo::entities::Company)");

    }

    @Test
    void testCastWithShortenedNames() {
        StringType stringType = newStringTypeBuilder().withName("string").build();
        TwoWayRelationMember twr = newTwoWayRelationMemberBuilder()
                .withName("customer")
                .withUpper(1).build();
        Class order = new EntityCreator("Order").withTwoWayRelation(twr).create();
        Class address = new EntityCreator("Address").create();
        Class customer = new EntityCreator("Customer").withTwoWayRelation("orders", order, twr, true).withCollectionRelation("addresses", address).create();
        twr.setTarget(customer);

        Class internationalOrder = new EntityCreator("InternationalOrder").withGeneralization(order).create();
        Class internationalAddress = new EntityCreator("InternationalAddress")
                .withAttribute("country", stringType)
                .withGeneralization(address)
                .create();
        Class company = new EntityCreator("Company").withGeneralization(customer).create();

        initResources(createTestModel(createPackage("entities", order, internationalOrder, customer, address, internationalAddress, company), stringType));
        Expression expression = createExpression(customer, "self=>orders!asCollection(InternationalOrder)");
        Expression expression1 = createExpression(customer, "self=>addresses!sort()!head()!asType(InternationalAddress).country");

        createExpression(order, "self=>customer!asType(Company)");

    }

    @Test
    void testStaticExpressions() {
        EntityType product = new EntityCreator("Product").create();
        EntityType order = new EntityCreator("Order").create();
        EntityType employee = new EntityCreator("Employee").withCollectionRelation("orders", order).create();
        Package entities = createPackage("entities", product, order, employee);
        initResources(createTestModel(entities));
        Expression allProducts = createExpression("demo::entities::Product");
        assertThat(allProducts, instanceOf(CollectionExpression.class));
        Expression allOrdersCount = createExpression("demo::entities::Order!count()");
        assertThat(allOrdersCount, instanceOf(IntegerExpression.class));
        Expression allEmployeeOrders = createExpression("demo::entities::Employee=>orders");
        assertThat(allEmployeeOrders, instanceOf(CollectionExpression.class));
        assertThat(allEmployeeOrders, collectionOf("Order"));
        Expression allProductsSorted = createExpression("demo::entities::Product!sort()");
        assertThat(allProductsSorted, collectionOf("Product"));
    }

    @Test
    void testSequence() {
        EntityType product = new EntityCreator("Product").withSequence("ProductSequence").create();
        EntityType order = new EntityCreator("Order").withObjectRelation("product", product).create();
        NamespaceSequence globalSequence = newNamespaceSequenceBuilder().withName("GlobalSequence").build();
        Package entities = createPackage("entities", product, order, globalSequence);
        initResources(createTestModel(entities));

        Expression staticSequenceExpression = createExpression("demo::entities::GlobalSequence!next()");
        assertThat(staticSequenceExpression, instanceOf(SequenceExpression.class));
        assertThat(((SequenceExpression) staticSequenceExpression).getSequence(), instanceOf(StaticSequence.class));
        assertThat(((SequenceExpression) staticSequenceExpression).getOperator(), is(SequenceOperator.NEXT));

        Expression entitySequenceExpression = createExpression("demo::entities::Product!sort()!head().ProductSequence!current()");
        assertThat(entitySequenceExpression, instanceOf(SequenceExpression.class));
        assertThat(((SequenceExpression) entitySequenceExpression).getSequence(), instanceOf(ObjectSequence.class));
        assertThat(((SequenceExpression) entitySequenceExpression).getOperator(), is(SequenceOperator.CURRENT));

        Expression objectSequenceExpression = createExpression(order, "self->product.ProductSequence!current()");
        assertThat(objectSequenceExpression, instanceOf(SequenceExpression.class));
        assertThat(((SequenceExpression) objectSequenceExpression).getSequence(), instanceOf(ObjectSequence.class));
        assertThat(((SequenceExpression) objectSequenceExpression).getOperator(), is(SequenceOperator.CURRENT));
    }

    private static Stream<String> testValidEqualsWithBooleanExpressionsSource() {
        List<String> booleanExpressions = List.of("true", "(1 == 1)", "self!isDefined()");
        List<String> operators = List.of("==", "!=");
        List<String> expressions = new ArrayList<>();
        for (String left : booleanExpressions) {
            for (String right : booleanExpressions) {
                for (String operator : operators) {
                    expressions.add(String.format("%s %s %s", left, operator, right));
                }
            }
        }
        return expressions.stream();
    }

    @ParameterizedTest
    @MethodSource("testValidEqualsWithBooleanExpressionsSource")
    public void testValidEqualsWithBooleanExpressions(final String expression) {
        BooleanType bool = newBooleanTypeBuilder().withName("boolean").build();
        EntityType tester = new EntityCreator("Tester")
                .withAttribute("b", bool)
                .create();
        initResources(createTestModel(createPackage("entities", bool, tester)));
        assertDoesNotThrow(() -> createExpression(tester, expression));
    }

    private static Stream<String> testInvalidEqualsWithBooleanExpressionsSource() {
        List<String> operators = List.of("==", "!=");
        List<String> expressions = new ArrayList<>();
        for (String expression : List.of("1", "'apple'", "demo::entities::Tester!count()")) {
            for (String operator : operators) {
                expressions.add(String.format("true %s %s", operator, expression));
                expressions.add(String.format("%s %s true", expression, operator));
            }
        }
        return expressions.stream();
    }

    @ParameterizedTest
    @MethodSource("testInvalidEqualsWithBooleanExpressionsSource")
    public void testInvalidEqualsWithBooleanExpressions(final String expression) {
        EntityType tester = new EntityCreator("Tester").create();
        initResources(createTestModel(createPackage("entities", tester)));
        assertThrows(UnsupportedOperationException.class, () -> createExpression(expression));
    }

    private static Stream<String> testUsingNonFQNamesSource() {
        return Stream.of(
                "Tester",
                "Tester!any()",
                "Timestamp!now()",
                "AncientTester!any()!asType(Tester)",
                "AncientTester!any()!kindOf(Tester)",
                "AncientTester!any()!typeOf(Tester)",
                "AncientTester!asCollection(Tester)",
                "String!getVariable('SYSTEM', 'variable')",
                "Tester!filter(e | Tester!any().attr == e.attr)",
                "Tester!filter(Tester | demo::entities::Tester!any().attr == Tester.attr)"
                // TODO: !container(...) => TODO add option for containment test
        );
    }

    @ParameterizedTest
    @MethodSource("testUsingNonFQNamesSource")
    public void testUsingNonFQNames(final String script) {
        StringType string = newStringTypeBuilder().withName("String").withMaxLength(255).build();
        TimestampType timestamp = newTimestampTypeBuilder().withName("Timestamp").build();
        EntityType ancientTester = new EntityCreator("AncientTester").create();
        EntityType tester = new EntityCreator("Tester")
                .withAttribute("attr", string)
                .withGeneralization(ancientTester)
                .create();
        initResources(createTestModel(createPackage("entities", ancientTester, tester, string, timestamp)));

        assertDoesNotThrow(() -> createExpression(tester, script));
    }

    private static Stream<Entry<String, String>> testInvalidUsingNonFQNamesSource() {
        return Stream.of(
                Map.entry("tester", "Unknown symbol: tester"),
                Map.entry("tester!any()", "Unknown symbol: tester"),
                Map.entry("Tester!filter(e | tester!any().attr == e.attr)", "Unknown symbol: tester"),
                Map.entry("AncientTester!any()!asType(tester)", "Type not found: demo::entities::tester"),
                Map.entry("AncientTester!any()!kindOf(tester)", "Type not found: demo::entities::tester"),
                Map.entry("AncientTester!any()!typeOf(tester)", "Type not found: demo::entities::tester"),
                Map.entry("AncientTester!asCollection(tester)", "Type not found: demo::entities::tester"),
                Map.entry("Tester!filter(e | demo::entities::tester!any().attr == e.attr)", "Type not found: demo::entities::tester")
                // TODO: !container(...) => TODO add option for containment test
        );
    }

    @ParameterizedTest
    @MethodSource("testInvalidUsingNonFQNamesSource")
    public void testInvalidUsingNonFQNames(final Entry<String, String> scriptEntry) {
        StringType string = newStringTypeBuilder().withName("String").withMaxLength(255).build();
        TimestampType timestamp = newTimestampTypeBuilder().withName("Timestamp").build();
        EntityType ancientTester = new EntityCreator("AncientTester").create();
        EntityType tester = new EntityCreator("Tester")
                .withAttribute("attr", string)
                .withGeneralization(ancientTester)
                .create();
        initResources(createTestModel(createPackage("entities", ancientTester, tester, string, timestamp)));

        Exception exception = assertThrows(Exception.class, () -> createExpression(tester, scriptEntry.getKey()));
        assertThat(exception.getMessage(), containsString(scriptEntry.getValue()));
    }

    @Test
    public void testUsingNonFQNamesInDifferentPackage() {
        StringType string = newStringTypeBuilder().withName("String").withMaxLength(255).build();
        EntityType tester = new EntityCreator("Tester")
                .withAttribute("attr", string)
                .create();
        EntityType tester1 = new EntityCreator("Tester1")
                .withAttribute("attr", string)
                .create();
        Package types = createPackage("types", string);
        Package entities = createPackage("entities", tester);
        Package entities1 = createPackage("entities1", tester1);
        initResources(createTestModel(entities, entities1, types));

        assertDoesNotThrow(() -> createExpression(tester, "Tester"));
        assertDoesNotThrow(() -> createExpression(tester1, "Tester1"));

        Exception exception = assertThrows(Exception.class, () -> createExpression(tester, "Tester1"));
        assertThat(exception.getMessage(), containsString("Unknown symbol: Tester1"));
        Exception exception1 = assertThrows(Exception.class, () -> createExpression(tester1, "Tester"));
        assertThat(exception1.getMessage(), containsString("Unknown symbol: Tester"));
    }

    @Test
    public void testAttributeSelector() {
        StringType string = newStringTypeBuilder().withName("String").withMaxLength(255).build();
        EntityType tester = new EntityCreator("Tester")
                .withAttribute("name", string)
                .create();
        initResources(createTestModel(tester, string));
        assertDoesNotThrow(() -> createExpression("demo::Tester!any().name"));
        JqlExpressionBuildException exception =
                assertThrows(JqlExpressionBuildException.class, () -> createExpression("demo::Tester.name"));
        assertThat(exception.getMessage(), containsString(INVALID_ATTRIBUTE_SELECTOR));
    }

    @Test
    public void testLowerAndUpper() {
        initResources(null);
        assertTrue(assertDoesNotThrow(() -> createExpression("'str'!upper()")) instanceof UpperCase);
        assertTrue(assertDoesNotThrow(() -> createExpression("'str'!upperCase()")) instanceof UpperCase);
        assertTrue(assertDoesNotThrow(() -> createExpression("'STR'!lower()")) instanceof LowerCase);
        assertTrue(assertDoesNotThrow(() -> createExpression("'STR'!lowerCase()")) instanceof LowerCase);
    }

    @Test
    public void testCapitalize() {
        initResources(null);
        assertDoesNotThrow(() -> createExpression("'str'!capitalize()"));
    }

    @Test
    public void testTrim() {
        initResources(null);
        Expression trim = assertDoesNotThrow(() -> createExpression("'  str  '!trim()"));
        assertTrue(trim instanceof Trim);
        assertEquals(TrimType.BOTH, ((Trim) trim).getTrimType());
        Expression ltrim = assertDoesNotThrow(() -> createExpression("'  str  '!ltrim()"));
        assertTrue(ltrim instanceof Trim);
        assertEquals(TrimType.LEFT, ((Trim) ltrim).getTrimType());
        Expression rtrim = assertDoesNotThrow(() -> createExpression("'  str  '!rtrim()"));
        assertTrue(rtrim instanceof Trim);
        assertEquals(TrimType.RIGHT, ((Trim) rtrim).getTrimType());
    }

    @Test
    public void testNumericFunctions() {
        initResources(null);
        assertTrue(assertDoesNotThrow(() -> createExpression("6!abs()")) instanceof AbsoluteExpression);
        assertTrue(assertDoesNotThrow(() -> createExpression("6!ceil()")) instanceof CeilExpression);
        assertTrue(assertDoesNotThrow(() -> createExpression("6!floor()")) instanceof FloorExpression);
        assertTrue(assertDoesNotThrow(() -> createExpression("6.5!abs()")) instanceof AbsoluteExpression);
        assertTrue(assertDoesNotThrow(() -> createExpression("6.5!ceil()")) instanceof CeilExpression);
        assertTrue(assertDoesNotThrow(() -> createExpression("6.5!floor()")) instanceof FloorExpression);
    }

    @Test
    public void testTimeCreation() {
        TimeType timeType = newTimeTypeBuilder().withName("Time").build();
        initResources(createTestModel(timeType));

        Expression expression = assertDoesNotThrow(() -> createExpression("`11:11`"));
        assertTrue(expression instanceof TimeConstant);
        assertEquals(LocalTime.parse("11:11"), ((TimeConstant) expression).getValue());

        Expression expression1 = assertDoesNotThrow(() -> createExpression("`11:11:11`"));
        assertTrue(expression1 instanceof TimeConstant);
        assertEquals(LocalTime.parse("11:11:11"), ((TimeConstant) expression1).getValue());

        Expression expression2 = assertDoesNotThrow(() -> createExpression("`11:11:11.111`"));
        assertTrue(expression2 instanceof TimeConstant);
        assertEquals(LocalTime.parse("11:11:11.111"), ((TimeConstant) expression2).getValue());

        Expression expression3 = assertDoesNotThrow(() -> createExpression("demo::Time!of(11, 11)"));
        Expression expression4 = assertDoesNotThrow(() -> createExpression("demo::Time!of(11, 11, 11)"));
        Expression expression5 = assertDoesNotThrow(() -> createExpression("demo::Time!of(11, 11, 11, 111)"));

        assertThrows(JqlExpressionBuildException.class, () -> createExpression("demo::Time!of()"));
        assertThrows(JqlExpressionBuildException.class, () -> createExpression("demo::Time!of(11)"));
        assertThrows(JqlExpressionBuildException.class, () -> createExpression("demo::Time!of(11, 11, 11, 11, 11)"));
    }

    @Test
    public void testTimestampCreation() {
        TimestampType timestampType = newTimestampTypeBuilder().withName("Timestamp").build();
        DateType dateType = newDateTypeBuilder().withName("Date").build();
        TimeType timeType = newTimeTypeBuilder().withName("Time").build();
        initResources(createTestModel(timestampType, dateType, timeType));

        Expression timestampConstant1 = assertDoesNotThrow(() -> createExpression("`2023-03-17T11:11`"));
        assertTrue(timestampConstant1 instanceof TimestampConstant);
        assertEquals(((TimestampConstant) timestampConstant1).getValue(), LocalDateTime.parse("2023-03-17T11:11"));

        Expression timestampConstant2 = assertDoesNotThrow(() -> createExpression("`2023-03-17T11:11Z`"));
        assertTrue(timestampConstant2 instanceof TimestampConstant);
        assertEquals(((TimestampConstant) timestampConstant2).getValue(), OffsetDateTime.parse("2023-03-17T11:11Z").atZoneSameInstant(ZoneOffset.UTC).toLocalDateTime());

        Expression timestampConstant3 = assertDoesNotThrow(() -> createExpression("`2023-03-17T11:11+01`"));
        assertTrue(timestampConstant3 instanceof TimestampConstant);
        assertEquals(((TimestampConstant) timestampConstant3).getValue(), OffsetDateTime.parse("2023-03-17T11:11+01").atZoneSameInstant(ZoneOffset.UTC).toLocalDateTime());

        Expression timestampConstant4 = assertDoesNotThrow(() -> createExpression("`2023-03-17T11:11-01`"));
        assertTrue(timestampConstant4 instanceof TimestampConstant);
        assertEquals(((TimestampConstant) timestampConstant4).getValue(), OffsetDateTime.parse("2023-03-17T11:11-01").atZoneSameInstant(ZoneOffset.UTC).toLocalDateTime());

        Expression timestampConstant5 = assertDoesNotThrow(() -> createExpression("`2023-03-17T11:11+01:01`"));
        assertTrue(timestampConstant5 instanceof TimestampConstant);
        assertEquals(((TimestampConstant) timestampConstant5).getValue(), OffsetDateTime.parse("2023-03-17T11:11+01:01").atZoneSameInstant(ZoneOffset.UTC).toLocalDateTime());

        Expression timestampConstant6 = assertDoesNotThrow(() -> createExpression("`2023-03-17T11:11-01:01`"));
        assertTrue(timestampConstant6 instanceof TimestampConstant);
        assertEquals(((TimestampConstant) timestampConstant6).getValue(), OffsetDateTime.parse("2023-03-17T11:11-01:01").atZoneSameInstant(ZoneOffset.UTC).toLocalDateTime());

        Expression timestampConstant7 = assertDoesNotThrow(() -> createExpression("`2023-03-17T11:11:11`"));
        assertTrue(timestampConstant7 instanceof TimestampConstant);
        assertEquals(((TimestampConstant) timestampConstant7).getValue(), LocalDateTime.parse("2023-03-17T11:11:11"));

        Expression timestampConstant8 = assertDoesNotThrow(() -> createExpression("`2023-03-17T11:11:11Z`"));
        assertTrue(timestampConstant8 instanceof TimestampConstant);
        assertEquals(((TimestampConstant) timestampConstant8).getValue(), OffsetDateTime.parse("2023-03-17T11:11:11Z").atZoneSameInstant(ZoneOffset.UTC).toLocalDateTime());

        Expression timestampConstant9 = assertDoesNotThrow(() -> createExpression("`2023-03-17T11:11:11+01`"));
        assertTrue(timestampConstant9 instanceof TimestampConstant);
        assertEquals(((TimestampConstant) timestampConstant9).getValue(), OffsetDateTime.parse("2023-03-17T11:11:11+01").atZoneSameInstant(ZoneOffset.UTC).toLocalDateTime());

        Expression timestampConstant10 = assertDoesNotThrow(() -> createExpression("`2023-03-17T11:11:11-01`"));
        assertTrue(timestampConstant10 instanceof TimestampConstant);
        assertEquals(((TimestampConstant) timestampConstant10).getValue(), OffsetDateTime.parse("2023-03-17T11:11:11-01").atZoneSameInstant(ZoneOffset.UTC).toLocalDateTime());

        Expression timestampConstant11 = assertDoesNotThrow(() -> createExpression("`2023-03-17T11:11:11+01:01`"));
        assertTrue(timestampConstant11 instanceof TimestampConstant);
        assertEquals(((TimestampConstant) timestampConstant11).getValue(), OffsetDateTime.parse("2023-03-17T11:11:11+01:01").atZoneSameInstant(ZoneOffset.UTC).toLocalDateTime());

        Expression timestampConstant12 = assertDoesNotThrow(() -> createExpression("`2023-03-17T11:11:11-01:01`"));
        assertTrue(timestampConstant12 instanceof TimestampConstant);
        assertEquals(((TimestampConstant) timestampConstant12).getValue(), OffsetDateTime.parse("2023-03-17T11:11:11-01:01").atZoneSameInstant(ZoneOffset.UTC).toLocalDateTime());

        Expression timestampConstant13 = assertDoesNotThrow(() -> createExpression("`2023-03-17T11:11:11.111`"));
        assertTrue(timestampConstant13 instanceof TimestampConstant);
        assertEquals(((TimestampConstant) timestampConstant13).getValue(), LocalDateTime.parse("2023-03-17T11:11:11.111"));

        Expression timestampConstant14 = assertDoesNotThrow(() -> createExpression("`2023-03-17T11:11:11.111Z`"));
        assertTrue(timestampConstant14 instanceof TimestampConstant);
        assertEquals(((TimestampConstant) timestampConstant14).getValue(), OffsetDateTime.parse("2023-03-17T11:11:11.111Z").atZoneSameInstant(ZoneOffset.UTC).toLocalDateTime());

        Expression timestampConstant15 = assertDoesNotThrow(() -> createExpression("`2023-03-17T11:11:11.111+01`"));
        assertTrue(timestampConstant15 instanceof TimestampConstant);
        assertEquals(((TimestampConstant) timestampConstant15).getValue(), OffsetDateTime.parse("2023-03-17T11:11:11.111+01").atZoneSameInstant(ZoneOffset.UTC).toLocalDateTime());

        Expression timestampConstant16 = assertDoesNotThrow(() -> createExpression("`2023-03-17T11:11:11.111-01`"));
        assertTrue(timestampConstant16 instanceof TimestampConstant);
        assertEquals(((TimestampConstant) timestampConstant16).getValue(), OffsetDateTime.parse("2023-03-17T11:11:11.111-01").atZoneSameInstant(ZoneOffset.UTC).toLocalDateTime());

        Expression timestampConstant17 = assertDoesNotThrow(() -> createExpression("`2023-03-17T11:11:11.111+01:01`"));
        assertTrue(timestampConstant17 instanceof TimestampConstant);
        assertEquals(((TimestampConstant) timestampConstant17).getValue(), OffsetDateTime.parse("2023-03-17T11:11:11.111+01:01").atZoneSameInstant(ZoneOffset.UTC).toLocalDateTime());

        Expression timestampConstant18 = assertDoesNotThrow(() -> createExpression("`2023-03-17T11:11:11.111-01:01`"));
        assertTrue(timestampConstant18 instanceof TimestampConstant);
        assertEquals(((TimestampConstant) timestampConstant18).getValue(), OffsetDateTime.parse("2023-03-17T11:11:11.111-01:01").atZoneSameInstant(ZoneOffset.UTC).toLocalDateTime());

        Expression timestampFromDate = assertDoesNotThrow(() -> createExpression("demo::Timestamp!of(`2022-09-19`)"));
        Expression timestampFromDateAndTime = assertDoesNotThrow(() -> createExpression("demo::Timestamp!of(`2022-09-19`, `11:11`)"));
        Expression timestampFromDateAndTime1 = assertDoesNotThrow(() -> createExpression("demo::Timestamp!of(`2022-09-19`, `11:11:11`)"));
        Expression timestampFromDateAndTime2 = assertDoesNotThrow(() -> createExpression("demo::Timestamp!of(`2022-09-19`, `11:11:11.111`)"));
        Expression timestampFromDateAndTimeConstruction = assertDoesNotThrow(() -> createExpression("demo::Timestamp!of(demo::Date!of(2022, 09, 19), demo::Time!of(11, 11))"));
        Expression timestampFromDateAndTimeConstruction1 = assertDoesNotThrow(() -> createExpression("demo::Timestamp!of(demo::Date!of(2022, 09, 19), demo::Time!of(11, 11, 11))"));
        Expression timestampFromDateAndTimeConstruction2 = assertDoesNotThrow(() -> createExpression("demo::Timestamp!of(demo::Date!of(2022, 09, 19), demo::Time!of(11, 11, 11, 11))"));
        Expression timestampFromIntegers = assertDoesNotThrow(() -> createExpression("demo::Timestamp!of(2022, 9, 19, 11, 11)"));
        Expression timestampFromIntegers1 = assertDoesNotThrow(() -> createExpression("demo::Timestamp!of(2022, 9, 19, 11, 11, 11)"));
        Expression timestampFromIntegers2 = assertDoesNotThrow(() -> createExpression("demo::Timestamp!of(2022, 9, 19, 11, 11, 11, 11)"));

        assertThrows(JqlExpressionBuildException.class, () -> createExpression("demo::Timestamp!of(`11:11:11`)"));
        assertThrows(JqlExpressionBuildException.class, () -> createExpression("demo::Timestamp!of(`11:11:11`, `2022-09-19`)"));
        assertThrows(JqlExpressionBuildException.class, () -> createExpression("demo::Timestamp!of(2022, 9, 19, 11)"));
        assertThrows(JqlExpressionBuildException.class, () -> createExpression("demo::Timestamp!of(2022, 9, 19, 11, 11, 11, 11, 11)"));
    }

    @Test
    public void testTimestampConversion() {
        TimestampType timestampType = newTimestampTypeBuilder().withName("Timestamp").build();
        DateType dateType = newDateTypeBuilder().withName("Date").build();
        initResources(createTestModel(timestampType, dateType));

        Expression timestampAsMilliseconds = createExpression("demo::Timestamp!of(`2022-09-19`)!asMilliseconds()");
        Expression timestampFromMilliseconds = createExpression("demo::Timestamp!fromMilliseconds(9999999999)");

        assertThrows(JqlExpressionBuildException.class, () -> createExpression("demo::Timestamp!fromMilliseconds()"));
        assertThrows(JqlExpressionBuildException.class, () -> createExpression("demo::Timestamp!fromMilliseconds(9999999999, 999999)"));
        assertThrows(JqlExpressionBuildException.class, () -> createExpression("demo::Date!fromMilliseconds(9999999999)"));
    }

    @Test
    public void testDateAndTimeOfTimestamp() {
        TimestampType timestampType = newTimestampTypeBuilder().withName("Timestamp").build();
        NumericType integerType = newNumericTypeBuilder().withName("Integer").withPrecision(15).withScale(0).build();
        initResources(createTestModel(timestampType, integerType));

        Expression dateOfTimestamp = createExpression("demo::Timestamp!of(`2022-09-21`, `11:11:11`)!date()");
        Expression timeOfTimestamp = createExpression("demo::Timestamp!of(`2022-09-21`, `11:11:11`)!time()");
    }

    @Test
    public void testTimestampPlus() {
        TimestampType timestampType = newTimestampTypeBuilder().withName("Timestamp").build();
        NumericType integerType = newNumericTypeBuilder().withName("Integer").withPrecision(15).withScale(0).build();
        initResources(createTestModel(timestampType, integerType));

        Expression plusYears = createExpression("demo::Timestamp!of(`2022-09-21`, `11:11:11`)!plusYears(1)");
        Expression plusMonths = createExpression("demo::Timestamp!of(`2022-09-21`, `11:11:11`)!plusMonths(1)");
        Expression plusDays = createExpression("demo::Timestamp!of(`2022-09-21`, `11:11:11`)!plusDays(1)");
        Expression plusHours = createExpression("demo::Timestamp!of(`2022-09-21`, `11:11:11`)!plusHours(1)");
        Expression plusMinutes = createExpression("demo::Timestamp!of(`2022-09-21`, `11:11:11`)!plusMinutes(1)");
        Expression plusSeconds = createExpression("demo::Timestamp!of(`2022-09-21`, `11:11:11`)!plusSeconds(1)");
        Expression plusMilliseconds = createExpression("demo::Timestamp!of(`2022-09-21`, `11:11:11`)!plusMilliseconds(1)");

        Expression plusYearsM = createExpression("demo::Timestamp!of(`2022-09-21`, `11:11:11`)!plusYears(-1)");
        Expression plusMonthsM = createExpression("demo::Timestamp!of(`2022-09-21`, `11:11:11`)!plusMonths(-1)");
        Expression plusDaysM = createExpression("demo::Timestamp!of(`2022-09-21`, `11:11:11`)!plusDays(-1)");
        Expression plusHoursM = createExpression("demo::Timestamp!of(`2022-09-21`, `11:11:11`)!plusHours(-1)");
        Expression plusMinutesM = createExpression("demo::Timestamp!of(`2022-09-21`, `11:11:11`)!plusMinutes(-1)");
        Expression plusSecondsM = createExpression("demo::Timestamp!of(`2022-09-21`, `11:11:11`)!plusSeconds(-1)");
        Expression plusMillisecondsM = createExpression("demo::Timestamp!of(`2022-09-21`, `11:11:11`)!plusMilliseconds(-1)");
    }

    @Test
    public void testRound() {
        NumericType integerType = newNumericTypeBuilder().withName("Integer").withPrecision(15).withScale(0).build();
        NumericType doubleType = newNumericTypeBuilder().withName("Integer").withPrecision(15).withScale(5).build();
        initResources(createTestModel(doubleType, integerType));

        Expression integerRound = createExpression("15!round()");
        Expression doubleRound = createExpression("15.5!round()");
        Expression doubleRoundWithScale = createExpression("15.348615!round(2)");
    }

    @Test
    public void testNumericOperators() {
        NumericType integerType = newNumericTypeBuilder().withName("Integer").withPrecision(15).withScale(0).build();
        NumericType doubleType = newNumericTypeBuilder().withName("Integer").withPrecision(15).withScale(5).build();
        initResources(createTestModel(doubleType, integerType));

        final List<String> operators = List.of("+", "-", "/", "*", "mod", "div");
        final List<String> numbers = List.of("1", "1.9");

        for (String left : numbers) {
            for (String right : numbers) {
                for (String operator : operators) {
                    createExpression(String.format("%s %s %s", left, operator, right));
                }
            }
        }
    }

    @Test
    public void testPadding() {
        initResources(null);
        Expression lpad = createExpression("'str'!lpad(10)");
        Expression lpad1 = createExpression("'str'!lpad(10, '*')");
        Expression rpad = createExpression("'str'!rpad(10)");
        Expression rpad1 = createExpression("'str'!rpad(10, '*')");
    }

    @Test
    public void testTimeConversion() {
        TimeType timeType = newTimeTypeBuilder().withName("Time").build();
        DateType dateType = newDateTypeBuilder().withName("Date").build();
        initResources(createTestModel(timeType, dateType));

        Expression timeAsMilliseconds = createExpression("demo::Time!of(11, 11, 11)!asMilliseconds()");
        Expression timeFromMilliseconds = createExpression("demo::Time!fromMilliseconds(99999999)");

        assertThrows(JqlExpressionBuildException.class, () -> createExpression("demo::Time!fromMilliseconds()"));
        assertThrows(JqlExpressionBuildException.class, () -> createExpression("demo::Time!fromMilliseconds(9999999999, 999999)"));
        assertThrows(JqlExpressionBuildException.class, () -> createExpression("demo::Date!fromMilliseconds(9999999999)"));
    }

    @Test
    public void testDateExtract() {
        DateType dateType = newDateTypeBuilder().withName("Date").build();
        initResources(createTestModel(dateType));

        Expression dayOfWeek = createExpression("`2022-10-07`!dayOfWeek()");
        Expression dayOfYear = createExpression("`2022-10-07`!dayOfYear()");
    }

    @Test
    public void testIsDefinedOnAll() {
        StringType stringType = StringTypeBuilder.create().withName("String").withMaxLength(255).build();

        EntityType tester = EntityTypeBuilder.create()
                                             .withName("Tester")
                                             .withAttributes(DataMemberBuilder.create()
                                                                              .withName("undefined")
                                                                              .withDataType(stringType)
                                                                              .withMemberType(MemberType.STORED)
                                                                              .build())
                                             .build();
        tester.getRelations().add(OneWayRelationMemberBuilder.create()
                                                             .withName("t")
                                                             .withTarget(tester)
                                                             .withLower(0).withUpper(1)
                                                             .withMemberType(MemberType.STORED)
                                                             .build());

        initResources(createTestModel(stringType, tester));

        Expression trueDefined = assertDoesNotThrow(() -> createExpression("true!isDefined()"));
        assertTrue(trueDefined instanceof NegationExpression);
        assertTrue(((NegationExpression) trueDefined).getExpression() instanceof UndefinedComparison);
        Expression logicalDefined = assertDoesNotThrow(() -> createExpression("(true and true)!isDefined()"));
        assertTrue(logicalDefined instanceof NegationExpression);
        assertTrue(((NegationExpression) logicalDefined).getExpression() instanceof UndefinedComparison);
        Expression oneDefined = assertDoesNotThrow(() -> createExpression("1!isDefined()"));
        assertTrue(oneDefined instanceof NegationExpression);
        assertTrue(((NegationExpression) oneDefined).getExpression() instanceof UndefinedComparison);
        Expression integerArithmeticDefined = assertDoesNotThrow(() -> createExpression("(1 + 2)!isDefined()"));
        assertTrue(integerArithmeticDefined instanceof NegationExpression);
        assertTrue(((NegationExpression) integerArithmeticDefined).getExpression() instanceof UndefinedComparison);
        Expression dateDefined = assertDoesNotThrow(() -> createExpression("`2022-10-11`!isDefined()"));
        assertTrue(dateDefined instanceof NegationExpression);
        assertTrue(((NegationExpression) dateDefined).getExpression() instanceof UndefinedComparison);
        Expression selfUndefined = assertDoesNotThrow(() -> createExpression(tester, "self.undefined!isDefined()"));
        assertTrue(selfUndefined instanceof NegationExpression);
        assertTrue(((NegationExpression) selfUndefined).getExpression() instanceof UndefinedComparison);
        Expression stringArithmeticDefined = assertDoesNotThrow(() -> createExpression(tester, "(self.undefined + 'apple')!isDefined()"));
        assertTrue(stringArithmeticDefined instanceof NegationExpression);
        assertTrue(((NegationExpression) stringArithmeticDefined).getExpression() instanceof UndefinedComparison);
        Expression relationDefined = assertDoesNotThrow(() -> createExpression(tester, "self.t!isDefined()"));
        assertTrue(relationDefined instanceof NegationExpression);
        assertTrue(((NegationExpression) relationDefined).getExpression() instanceof UndefinedComparison);
        Expression attributeOfRelationDefined = assertDoesNotThrow(() -> createExpression(tester, "self.t.undefined!isDefined()"));
        assertTrue(attributeOfRelationDefined instanceof NegationExpression);
        assertTrue(((NegationExpression) attributeOfRelationDefined).getExpression() instanceof UndefinedComparison);
        Expression relationsAttributeStringArithmeticDefined = assertDoesNotThrow(() -> createExpression(tester, "(self.t.undefined + 'apple')!isDefined()"));
        assertTrue(relationsAttributeStringArithmeticDefined instanceof NegationExpression);
        assertTrue(((NegationExpression) relationsAttributeStringArithmeticDefined).getExpression() instanceof UndefinedComparison);
    }

    @Test
    public void testBooleanAggregators() {
        BooleanType booleanType = BooleanTypeBuilder.create().withName("Boolean").build();

        EntityType booler = EntityTypeBuilder.create().withName("Booler")
                                             .withAttributes(DataMemberBuilder.create()
                                                                              .withName("b")
                                                                              .withDataType(booleanType)
                                                                              .withMemberType(MemberType.STORED)
                                                                              .build())
                                             .build();

        initResources(createTestModel(booleanType, booler));

        Expression anyTrue = createExpression("demo::Booler!anyTrue(b | b.b)");
        assertTrue(anyTrue instanceof Exists);

        Expression allTrue = createExpression("demo::Booler!allTrue(b | b.b)");
        assertTrue(allTrue instanceof ForAll);
        LogicalExpression allTrueCondition = ((ForAll) allTrue).getCondition();
        assertTrue(allTrueCondition instanceof KleeneExpression);
        LogicalExpression allTrueConditionLeft = ((KleeneExpression) allTrueCondition).getLeft();
        assertTrue(allTrueConditionLeft instanceof NegationExpression);
        assertEquals(LogicalOperator.AND, ((KleeneExpression) allTrueCondition).getOperator());
        assertTrue(((NegationExpression) allTrueConditionLeft).getExpression() instanceof UndefinedComparison);

        Expression anyFalse = createExpression("demo::Booler!anyFalse(b | b.b)");
        assertTrue(anyFalse instanceof Exists);
        assertTrue(((Exists) anyFalse).getCondition() instanceof NegationExpression);

        Expression allFalse = createExpression("demo::Booler!allFalse(b | b.b)");
        assertTrue(allFalse instanceof ForAll);
        LogicalExpression allFalseCondition = ((ForAll) allFalse).getCondition();
        assertTrue(allFalseCondition instanceof KleeneExpression);
        LogicalExpression allFalseConditionLeft = ((KleeneExpression) allFalseCondition).getLeft();
        assertTrue(allFalseConditionLeft instanceof NegationExpression);
        assertTrue(((KleeneExpression) allFalseCondition).getRight() instanceof NegationExpression);
        assertEquals(LogicalOperator.AND, ((KleeneExpression) allFalseCondition).getOperator());
        assertTrue(((NegationExpression) allFalseConditionLeft).getExpression() instanceof UndefinedComparison);
    }

    @Test
    public void testLike() {
        StringType stringType = StringTypeBuilder.create().withName("String").withMaxLength(255).build();
        BooleanType booleanType = BooleanTypeBuilder.create().withName("Boolean").build();

        initResources(createTestModel(stringType, booleanType));

        Expression like = createExpression("'str'!like('%')");
        assertTrue(like instanceof Like);
        assertFalse(((Like) like).isCaseInsensitive());

        Expression ilike = createExpression("'str'!ilike('%')");
        assertTrue(ilike instanceof Like);
        assertTrue(((Like) ilike).isCaseInsensitive());
    }

    @Test
    public void testTernaryWithPrimitives() {
        StringType string = newStringTypeBuilder().withName("String").withMaxLength(255).build();
        NumericType numeric = newNumericTypeBuilder().withName("Numeric").withPrecision(10).withScale(0).build();
        DateType date = newDateTypeBuilder().withName("Date").build();
        TimeType time = newTimeTypeBuilder().withName("Time").withBaseUnit(DurationType.MILLISECOND).build();
        TimestampType timestamp = newTimestampTypeBuilder().withName("Timestamp").withBaseUnit(DurationType.MILLISECOND).build();
        BooleanType booleanType = newBooleanTypeBuilder().withName("Boolean").build();

        initResources(createTestModel(string, numeric, date, time, timestamp, booleanType));

        assertDoesNotThrow(() -> createExpression("true ? 't' : 'f'"));
        assertDoesNotThrow(() -> createExpression("true ? 1 : 0"));
        assertDoesNotThrow(() -> createExpression("true ? `2023-03-28` : `2023-03-29`"));
        assertDoesNotThrow(() -> createExpression("true ? `11:11` : `11:11:11.111`"));
        assertDoesNotThrow(() -> createExpression("true ? `2023-03-28T11:11` : `2023-03-29T11:11:11.111`"));
        assertDoesNotThrow(() -> createExpression("true ? true : false"));
    }

    @Test
    public void testTernaryWithEnum() {
        EnumerationType enumerationType =
                newEnumerationTypeBuilder().withName("TestEnum")
                                           .withMembers(newEnumerationMemberBuilder().withName("TestLiteral1").withOrdinal(1).build(),
                                                        newEnumerationMemberBuilder().withName("TestLiteral2").withOrdinal(2).build())
                                           .build();

        initResources(createTestModel(enumerationType));

        assertDoesNotThrow(() -> createExpression("true ? demo::TestEnum#TestLiteral1 : demo::TestEnum#TestLiteral2"));
    }

    @Test
    public void testEnumOperators() {
        EnumerationType enumerationType =
                newEnumerationTypeBuilder().withName("TestEnum")
                                           .withMembers(newEnumerationMemberBuilder().withName("TestLiteral1").withOrdinal(1).build(),
                                                        newEnumerationMemberBuilder().withName("TestLiteral2").withOrdinal(2).build())
                                           .build();

        initResources(createTestModel(enumerationType));

        Expression expression = assertDoesNotThrow(() -> createExpression("demo::TestEnum#TestLiteral1 < demo::TestEnum#TestLiteral2"));
        assertTrue(expression instanceof EnumerationComparison);
        assertEquals(EnumerationComparator.LESS_THAN, ((EnumerationComparison) expression).getOperator());

        Expression expression1 = assertDoesNotThrow(() -> createExpression("demo::TestEnum#TestLiteral1 > demo::TestEnum#TestLiteral2"));
        assertTrue(expression1 instanceof EnumerationComparison);
        assertEquals(EnumerationComparator.GREATER_THAN, ((EnumerationComparison) expression1).getOperator());

        Expression expression2 = assertDoesNotThrow(() -> createExpression("demo::TestEnum#TestLiteral1 <= demo::TestEnum#TestLiteral2"));
        assertTrue(expression2 instanceof EnumerationComparison);
        assertEquals(EnumerationComparator.LESS_OR_EQUAL, ((EnumerationComparison) expression2).getOperator());

        Expression expression3 = assertDoesNotThrow(() -> createExpression("demo::TestEnum#TestLiteral1 >= demo::TestEnum#TestLiteral2"));
        assertTrue(expression3 instanceof EnumerationComparison);
        assertEquals(EnumerationComparator.GREATER_OR_EQUAL, ((EnumerationComparison) expression3).getOperator());

        Expression expression4 = assertDoesNotThrow(() -> createExpression("demo::TestEnum#TestLiteral1 == demo::TestEnum#TestLiteral2"));
        assertTrue(expression4 instanceof EnumerationComparison);
        assertEquals(EnumerationComparator.EQUAL, ((EnumerationComparison) expression4).getOperator());

        Expression expression5 = assertDoesNotThrow(() -> createExpression("demo::TestEnum#TestLiteral1 != demo::TestEnum#TestLiteral2"));
        assertTrue(expression5 instanceof EnumerationComparison);
        assertEquals(EnumerationComparator.NOT_EQUAL, ((EnumerationComparison) expression5).getOperator());
    }

}
