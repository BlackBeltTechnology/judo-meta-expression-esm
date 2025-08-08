package hu.blackbelt.judo.meta.expression.adapters.esm;

/*-
 * #%L
 * JUDO :: Expression :: ESM Adapter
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

import hu.blackbelt.judo.meta.expression.runtime.ExpressionValidator;
import hu.blackbelt.judo.meta.expression.runtime.ExpressionValidationException;
import org.slf4j.Logger;
import hu.blackbelt.judo.meta.esm.runtime.EsmModel;
import hu.blackbelt.judo.meta.expression.runtime.ExpressionModel;

import java.util.Collection;

import static hu.blackbelt.judo.meta.expression.runtime.ExpressionValidator.validateExpression;
import static java.util.Collections.emptyList;

public class ExpressionValidatorOnEsm {

    public static void validateExpressionOnEsm(Logger log, EsmModel esmModel, ExpressionModel expressionModel)
            throws ExpressionValidationException {
        validateExpressionOnEsm(log, esmModel, expressionModel, emptyList(), emptyList());
    }

    public static void validateExpressionOnEsm(Logger log, EsmModel esmModel, ExpressionModel expressionModel,
                                               Collection<String> expectedErrors, Collection<String> expectedWarnings)
            throws ExpressionValidationException {
        validateExpression(log, expressionModel, new EsmModelAdapter(esmModel.getResourceSet(), esmModel.getResourceSet()), expectedErrors, expectedWarnings);

//        final Map<String, Object> injections = new HashMap<>();
//        injections.put("evaluator", new ExpressionEvaluator());
//        injections.put("modelAdapter", new EsmModelAdapter(esmModel.getResourceSet(), esmModel.getResourceSet()));
//
//        ExecutionContext executionContext = executionContextBuilder()
//                .log(log)
//                .resourceSet(esmModel.getResourceSet())
//                .metaModels(emptyList())
//                .modelContexts(Arrays.asList(
//                        wrappedEmfModelContextBuilder()
//                                .log(log)
//                                .name("ESM")
//                                .resource(esmModel.getResource())
//                                .validateModel(false)
//                                .useCache(useCache)
//                                .build(),
//                        wrappedEmfModelContextBuilder()
//                                .log(log)
//                                .name("MEASURES")
//                                .resource(esmModel.getResource())
//                                .validateModel(false)
//                                .useCache(useCache)
//                                .build(),
//                        wrappedEmfModelContextBuilder()
//                                .log(log)
//                                .name("EXPR")
//                                .resource(expressionModel.getResource())
//                                .validateModel(false)
//                                .useCache(useCache)
//                                .build()))
//                .injectContexts(injections)
//                .build();
//
//        try {
//            // run the model / metadata loading
//            executionContext.load();
//
//            // Transformation script
//            executionContext
//                    .executeProgram(evlExecutionContextBuilder().source(UriUtil.resolve("expression.evl", scriptRoot))
//                            .parallel(true)
//                            .expectedErrors(expectedErrors).expectedWarnings(expectedWarnings).build());
//
//        } finally {
//            executionContext.commit();
//            try {
//                executionContext.close();
//            } catch (Exception e) {
//            }
//        }
    }
}
