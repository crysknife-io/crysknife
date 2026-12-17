/*
 * Copyright © 2021 Treblereel
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file except
 * in compliance with the License. You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software distributed under the License
 * is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express
 * or implied. See the License for the specific language governing permissions and limitations under
 * the License.
 */

package io.crysknife.task;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import javax.lang.model.element.TypeElement;

import io.crysknife.exception.GenerationException;
import io.crysknife.exception.UnableToCompleteException;
import io.crysknife.generator.api.Generator;
import io.crysknife.generator.api.GeneratorOrder;
import io.crysknife.generator.api.IOCGenerator;
import io.crysknife.generator.context.IOCContext;
import io.crysknife.logger.TreeLogger;
import io.crysknife.validation.GeneratorValidator;
import io.github.classgraph.ClassInfo;
import io.github.classgraph.ClassInfoList;
import io.github.classgraph.ScanResult;



/**
 * @author Dmitrii Tikhomirov Created by treblereel 9/9/21
 */
public class InitAndRegisterGeneratorsTask implements Task {

    private IOCContext context;
    private TreeLogger logger;

    private GeneratorValidator generatorValidator;

    public InitAndRegisterGeneratorsTask(IOCContext context, TreeLogger logger) {
        this.context = context;
        this.logger = logger;
        this.generatorValidator = new GeneratorValidator(context);
    }

    @SuppressWarnings("unchecked")
    @Override
    public void execute() throws UnableToCompleteException {
        ScanResult scanResult = context.getGenerationContext().getScanResult();
        ClassInfoList routeClassInfoList =
                scanResult.getClassesWithAnnotation(Generator.class.getCanonicalName());
        List<Class<?>> generatorTypes = new ArrayList<>();
        for (ClassInfo routeClassInfo : routeClassInfoList) {
            try {
                generatorTypes.add(Class.forName(routeClassInfo.getName()));
            } catch (ClassNotFoundException e) {
                throw new GenerationException(e);
            }
        }
        generatorTypes.sort(GeneratorOrder.TYPE_COMPARATOR);
        for (Class<?> generatorType : generatorTypes) {
            try {
                String generator = generatorType.getName();
                TypeElement typeElement =
                        context.getGenerationContext().getElements().getTypeElement(generator);
                generatorValidator.validate(typeElement);
                Optional<String> unsupported = context.getGenerationContext().getPlatform()
                        .unsupportedGenerator(generatorType);
                if (unsupported.isPresent()) {
                    context.getGenerationContext().getProcessingEnvironment().getMessager()
                            .printMessage(context.getGenerationContext().getPlatform()
                                    .modeMessageKind(), unsupported.get());
                    continue;
                }
                Constructor<?> c = generatorType.getConstructor(TreeLogger.class, IOCContext.class);
                ((IOCGenerator<?>) c.newInstance(
                        logger.branch(TreeLogger.INFO, "register generator: " + generator),
                        this.context)).register();
            } catch (InstantiationException | IllegalAccessException
                     | NoSuchMethodException | InvocationTargetException e) {
                throw new GenerationException(e);
            }
        }
    }
}
