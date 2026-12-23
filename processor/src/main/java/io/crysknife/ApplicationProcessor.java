/*
 * Copyright © 2020 Treblereel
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

package io.crysknife;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import javax.annotation.processing.AbstractProcessor;
import javax.annotation.processing.RoundEnvironment;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.Element;
import javax.lang.model.element.TypeElement;

import io.crysknife.annotation.Application;
import io.crysknife.exception.GenerationException;
import io.crysknife.generator.BeanManagerProducerGenerator;
import io.crysknife.generator.BootstrapperGenerator;
import io.crysknife.generator.ManagedBeanGenerator;
import io.crysknife.generator.ObservesGenerator;
import io.crysknife.generator.ProducesGenerator;
import io.crysknife.generator.ProxyGenerator;
import io.crysknife.generator.api.Generator;
import io.crysknife.generator.api.GeneratorOrder;
import io.crysknife.generator.api.IOCGenerator;
import io.crysknife.generator.context.GenerationContext;
import io.crysknife.generator.context.IOCContext;
import io.crysknife.logger.PrintWriterTreeLogger;
import io.crysknife.logger.TreeLogger;
import io.crysknife.platform.Platform;
import io.crysknife.platform.PlatformSelector;
import io.crysknife.task.AfterBurnFactoryStepTask;
import io.crysknife.task.BeanProcessorTask;
import io.crysknife.task.CheckCyclesTask;
import io.crysknife.task.DecoratorProcessorTask;
import io.crysknife.task.FactoryGeneratorTask;
import io.crysknife.task.FireBeforeTask;
import io.crysknife.task.HiddenPrivateMethodCheckTask;
import io.crysknife.task.IOCProviderTask;
import io.crysknife.task.InterceptorBindingProcessorTask;
import io.crysknife.task.InvocationHookTask;
import io.crysknife.task.MethodParamDecoratorTask;
import io.crysknife.task.ProcessGraphTask;
import io.crysknife.task.ProcessSubClassesTask;
import io.crysknife.task.TaskGroup;
import io.github.classgraph.ClassInfo;
import io.github.classgraph.ClassInfoList;
import io.github.classgraph.ScanResult;

public class ApplicationProcessor extends AbstractProcessor {

    /**
     * The cascade layer that {@code @Templated} stylesheets are wrapped in; {@code none} installs
     * them unlayered. Read by the template generator, declared here so javac accepts it.
     */
    public static final String CSS_LAYER_OPTION = "crysknife.cssLayer";

    @Override
    public SourceVersion getSupportedSourceVersion() {
        return SourceVersion.latestSupported();
    }

    @Override
    public Set<String> getSupportedOptions() {
        return Set.of(PlatformSelector.OPTION, CSS_LAYER_OPTION);
    }

    @Override
    public Set<String> getSupportedAnnotationTypes() {
        return Set.of(Application.class.getCanonicalName());
    }

    @Override
    public boolean process(Set<? extends TypeElement> annotations,
                           RoundEnvironment roundEnvironment) {
        if (roundEnvironment.processingOver()) {
            // the other processors read the context only in the rounds before this one
            ContextHolder.getInstance().release();
            return false;
        }
        if (annotations.isEmpty()) {
            return false;
        }

        final TreeLogger logger = new PrintWriterTreeLogger();
        final long start = System.currentTimeMillis();

        Optional<TypeElement> maybeApplication = processApplicationAnnotation(roundEnvironment, logger);
        if (maybeApplication.isEmpty()) {
            return false;
        }

        logger.log(TreeLogger.INFO, "Crysknife generation started ...");

        TypeElement application = maybeApplication.get();
        GenerationContext context = new GenerationContext(application, roundEnvironment, processingEnv,
                logger.branch(TreeLogger.DEBUG, "start classpath scan ..."));

        final long finished = (System.currentTimeMillis() - start);

        logger.log(TreeLogger.INFO, "classpath processed in " + finished / 1000 + "s");
        if (finished > 1000) {
            logger.log(TreeLogger.INFO,
                    "ClassPath scan is slow, reduce the number of jars in the classpath/dependencies.");
        }

        IOCContext iocContext = new IOCContext(context);
        ContextHolder.getInstance().setContext(iocContext);

        logger.log(TreeLogger.INFO,
                "IOCContext created in " + (System.currentTimeMillis() - start) + " ms");

        long startgen = System.currentTimeMillis();

        initAndRegisterGenerators(iocContext, logger.branch(TreeLogger.DEBUG, "start generators scan"));

        logger.log(TreeLogger.INFO,
                "Generators registered in  " + (System.currentTimeMillis() - startgen) + " ms");

        TaskGroup taskGroup = new TaskGroup(logger.branch(TreeLogger.DEBUG, "start processing"));
        taskGroup.addTask(new FireBeforeTask(iocContext, logger));
        taskGroup.addTask(new IOCProviderTask(iocContext, logger));
        taskGroup.addTask(new BeanProcessorTask(iocContext, logger));
        taskGroup.addTask(new ProcessSubClassesTask(iocContext, logger));
        taskGroup.addTask(new CheckCyclesTask(iocContext, logger));
        taskGroup.addTask(new ProcessGraphTask(iocContext, logger, application));
        taskGroup.addTask(new HiddenPrivateMethodCheckTask(iocContext, logger));
        taskGroup.addTask(new InterceptorBindingProcessorTask(iocContext, logger));
        taskGroup.addTask(new InvocationHookTask(iocContext, logger));
        taskGroup.addTask(new DecoratorProcessorTask(iocContext, logger));
        taskGroup.addTask(new MethodParamDecoratorTask(iocContext, logger));
        taskGroup.addTask(new FactoryGeneratorTask(iocContext, logger));
        context.getPlatform().extraTasks(iocContext, logger).forEach(taskGroup::addTask);
        taskGroup.addTask(new AfterBurnFactoryStepTask(iocContext, logger));
        taskGroup.execute();


        logger.log(TreeLogger.INFO,
                "Crysknife generation finished in " + (System.currentTimeMillis() - start) + " ms");

        return true;
    }

    private Optional<TypeElement> processApplicationAnnotation(RoundEnvironment roundEnvironment,
                                                               TreeLogger logger) {
        Set<Element> applications =
                (Set<Element>) roundEnvironment.getElementsAnnotatedWith(Application.class);

        if (applications.isEmpty()) {
            logger.log(TreeLogger.ERROR, "No classes annotated with @Application detected");
            return Optional.empty();
        }

        if (applications.size() > 1) {
            logger.log(TreeLogger.ERROR, "There is must be only one class annotated with @Application\"");
            throw new GenerationException();
        }

        Optional<Element> candidate = applications.stream().findFirst();

        if (candidate.isPresent()) {
            if (!candidate.get().getKind().isClass()) {
                logger.log(TreeLogger.ERROR, "The class annotated with @Application must be a class\"");
                throw new GenerationException();
            }

            if (candidate.get().getModifiers().contains(javax.lang.model.element.Modifier.ABSTRACT)) {
                logger.log(TreeLogger.ERROR,
                        "The class annotated with @Application must not be abstract\"");
                throw new GenerationException();
            }
            return candidate.map(TypeElement.class::cast);
        }
        return Optional.empty();
    }

    private void initAndRegisterGenerators(IOCContext iocContext, TreeLogger logger) {
        Set<IOCGenerator<?>> buildIn = new HashSet<>();
        buildIn.add(new BeanManagerProducerGenerator(logger, iocContext));
        buildIn.add(new BootstrapperGenerator(logger, iocContext));
        buildIn.add(new ObservesGenerator(logger, iocContext));
        buildIn.add(new ProducesGenerator(logger, iocContext));
        buildIn.add(new ProxyGenerator(logger, iocContext));
        buildIn.add(new ManagedBeanGenerator(logger, iocContext));

        List<Class<?>> generatorTypes = new ArrayList<>();

        ScanResult scanResult = iocContext.getGenerationContext().getScanResult();

        ClassInfoList routeClassInfoList =
                scanResult.getClassesWithAnnotation(Generator.class.getCanonicalName());

        for (ClassInfo routeClassInfo : routeClassInfoList) {
            try {
                generatorTypes.add(Class.forName(routeClassInfo.getName()));
            } catch (ClassNotFoundException e) {
                throw new GenerationException(e);
            }
        }
        generatorTypes.stream().distinct().sorted(GeneratorOrder.TYPE_COMPARATOR)
                .filter(type -> buildIn.stream().noneMatch(generator -> generator.getClass() == type))
                .filter(type -> supportsPlatform(type, iocContext))
                .map(type -> createGenerator(type, iocContext, logger)).forEach(buildIn::add);
        buildIn.stream().sorted(GeneratorOrder.COMPARATOR).forEach(IOCGenerator::register);
    }

    /**
     * Reports a generator whose {@code @Generator(platforms)} leaves this platform out, as the
     * platform reports its mode: a note where builds must stay free of warnings.
     */
    private boolean supportsPlatform(Class<?> type, IOCContext iocContext) {
        Platform platform = iocContext.getGenerationContext().getPlatform();
        Optional<String> unsupported = platform.unsupportedGenerator(type);
        unsupported.ifPresent(message -> processingEnv.getMessager()
                .printMessage(platform.modeMessageKind(), message));
        return unsupported.isEmpty();
    }

    private IOCGenerator<?> createGenerator(Class<?> type, IOCContext iocContext, TreeLogger logger) {
        try {
            Constructor<?> constructor = type.getConstructor(TreeLogger.class, IOCContext.class);
            return (IOCGenerator<?>) constructor.newInstance(
                    logger.branch(TreeLogger.INFO, "register generator: " + type.getName()), iocContext);
        } catch (InstantiationException | IllegalAccessException | NoSuchMethodException
                 | InvocationTargetException e) {
            throw new GenerationException(e);
        }
    }

}
