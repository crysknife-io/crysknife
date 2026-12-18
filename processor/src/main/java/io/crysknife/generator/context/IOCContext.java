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

package io.crysknife.generator.context;

import java.lang.annotation.Annotation;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import jakarta.enterprise.event.Observes;
import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.Elements;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.SetMultimap;
import io.crysknife.client.internal.event.EventManager;
import io.crysknife.definition.BeanDefinition;
import io.crysknife.definition.BeanDefinitionFactory;
import io.crysknife.exception.GenerationException;
import io.crysknife.exception.UnableToCompleteException;
import io.crysknife.generator.api.GeneratorOrder;
import io.crysknife.generator.api.IOCGenerator;
import io.crysknife.generator.api.InvocationHook;
import io.crysknife.generator.api.WiringElementType;
import io.github.classgraph.ClassInfo;
import io.github.classgraph.ClassInfoList;



/**
 * @author Dmitrii Tikhomirov Created by treblereel 3/2/19
 */
public class IOCContext {

    private final SetMultimap<IOCGeneratorMeta, IOCGenerator<?>> generators = HashMultimap.create();

    private final Map<TypeMirror, BeanDefinition> beans = new HashMap<>();

    private final GenerationContext generationContext;

    private final Set<TypeMirror> orderedBeans = new LinkedHashSet<>();

    private final List<String> buildIn = new ArrayList<>() {
        {
            add(EventManager.class.getCanonicalName());
        }
    };

    private final Map<String, Set<TypeElement>> classesByAnnotation = new HashMap<>();

    private final Map<String, Set<ExecutableElement>> methodsByAnnotation = new HashMap<>();

    private final Map<String, Set<VariableElement>> fieldsByAnnotation = new HashMap<>();

    private final Map<String, Set<VariableElement>> parametersByAnnotation = new HashMap<>();

    private final Set<String> annotationsOfPrivateMethods =
            new HashSet<>(Set.of(PostConstruct.class.getCanonicalName(),
                    PreDestroy.class.getCanonicalName(), Observes.class.getCanonicalName()));

    private final BeanDefinitionFactory beanDefinitionFactory;

    private final Set<Runnable> tasks = new LinkedHashSet<>();

    private final List<InvocationHook> invocationHooks = new ArrayList<>();

    public IOCContext(GenerationContext generationContext) {
        this.generationContext = generationContext;
        this.beanDefinitionFactory = new BeanDefinitionFactory(this, null);
    }

    public void register(final Class annotation, final WiringElementType wiringElementType,
                         final IOCGenerator generator) {
        register(annotation, Object.class, wiringElementType, generator);
    }

    public void register(final Class annotation, Class exactType,
                         final WiringElementType wiringElementType, final IOCGenerator generator) {
        TypeElement type =
                getGenerationContext().getElements().getTypeElement(exactType.getCanonicalName());
        if (type == null) {
            // the type is not on the application's classpath, so no injection point can name it:
            // a generator on the processor path whose api the application does not use
            return;
        }
        generators.put(new IOCGeneratorMeta(annotation.getCanonicalName(), type, wiringElementType),
                generator);
        if (!exactType.equals(Object.class)) {
            BeanDefinition beanDefinition = null;
            try {
                beanDefinition = getBeanDefinitionOrCreateAndReturn(type.asType());
            } catch (UnableToCompleteException e) {
                e.printStackTrace();
            }
            selectGenerator(beanDefinition, generator);
            beans.put(type.asType(), beanDefinition);
        }
    }

    public void register(final Class annotation, TypeElement type,
                         final WiringElementType wiringElementType, final IOCGenerator generator) {
        generators.put(new IOCGeneratorMeta(annotation.getCanonicalName(), type, wiringElementType),
                generator);
        if (type != null) {
            BeanDefinition beanDefinition = null;
            try {
                beanDefinition = getBeanDefinitionOrCreateAndReturn(type.asType());
            } catch (UnableToCompleteException e) {
                e.printStackTrace();
            }
            selectGenerator(beanDefinition, generator);
            beans.put(type.asType(), beanDefinition);
        }
    }

    public GenerationContext getGenerationContext() {
        return generationContext;
    }

    private void selectGenerator(BeanDefinition beanDefinition, IOCGenerator generator) {
        Optional<IOCGenerator<BeanDefinition>> current = beanDefinition.getIocGenerator();
        if (current.isEmpty() || GeneratorOrder.COMPARATOR.compare(generator, current.get()) < 0) {
            beanDefinition.setIocGenerator(generator);
        }
    }


    public BeanDefinition getBeanDefinitionOrCreateAndReturn(TypeMirror typeElement)
            throws UnableToCompleteException {
        TypeMirror candidate = generationContext.getTypes().erasure(typeElement);
        BeanDefinition beanDefinition;
        if (beans.containsKey(candidate)) {
            return beans.get(candidate);
        } else {
            beanDefinition = beanDefinitionFactory.of(candidate);
            beans.put(candidate, beanDefinition);
        }
        return beanDefinition;
    }

    public Map<TypeMirror, BeanDefinition> getBeans() {
        return beans;
    }

    public BeanDefinition getBean(TypeMirror type) {
        TypeMirror erased = generationContext.getTypes().erasure(type);

        if (!beans.containsKey(erased)) {
            throw new GenerationException("Unable to find Bean [" + erased + "], check scopes");
        }

        return beans.get(erased);
    }

    public Set<TypeMirror> getOrderedBeans() {
        return orderedBeans;
    }

    /** Adds code that runs around the business methods the hook applies to. */
    public void addInvocationHook(InvocationHook hook) {
        invocationHooks.add(hook);
    }

    /** The hooks generators added, in the order they added them. */
    public List<InvocationHook> getInvocationHooks() {
        return Collections.unmodifiableList(invocationHooks);
    }

    public List<String> getBuildIn() {
        return buildIn;
    }

    // TODO j2cl-m-p workaround
    public Set<TypeElement> getTypeElementsByAnnotation(String annotation) {
        if (classesByAnnotation.containsKey(annotation)) {
            return classesByAnnotation.get(annotation);
        }

        Set<TypeElement> results =
                getElementsByAnnotation(annotation).stream().filter(elm -> (elm instanceof TypeElement))
                        .map(element -> ((TypeElement) element)).collect(Collectors.toSet());

        ClassInfoList routeClassInfoList =
                generationContext.getScanResult().getClassesWithAnnotation(annotation);
        for (ClassInfo routeClassInfo : routeClassInfoList) {
            TypeElement type = generationContext.getElements().getTypeElement(routeClassInfo.getName());
            if (type != null) {
                results.add(type);
            }
        }
        classesByAnnotation.put(annotation, results);
        return results;
    }

    private Set<Element> getElementsByAnnotation(String annotation) {
        Elements elements = generationContext.getElements();
        return (Set<Element>) annotatedWith(elements, annotation);
    }

    /** The elements of this round that carry the annotation; none if it is not on the classpath. */
    private Set<? extends Element> annotatedWith(Elements elements, String annotation) {
        TypeElement type = elements.getTypeElement(annotation);
        if (type == null) {
            return Collections.emptySet();
        }
        return generationContext.getRoundEnvironment().getElementsAnnotatedWith(type);
    }

    /**
     * Declares that the generated code calls private methods that carry the annotation, on the
     * method or on one of its parameters. Such a method of a bean or of its superclass that the
     * class path scan finds and the compiler's model lacks is reported as an error, see
     * {@link io.crysknife.task.HiddenPrivateMethodCheckTask}.
     */
    public void registerAnnotationOfPrivateMethods(Class<? extends Annotation> annotation) {
        annotationsOfPrivateMethods.add(annotation.getCanonicalName());
    }

    public Set<String> getAnnotationsOfPrivateMethods() {
        return annotationsOfPrivateMethods;
    }

    public Set<ExecutableElement> getMethodsByAnnotation(String annotation) {
        if (methodsByAnnotation.containsKey(annotation)) {
            return methodsByAnnotation.get(annotation);
        }

        Elements elements = getGenerationContext().getElements();
        Set<ExecutableElement> results = annotatedWith(elements, annotation).stream()
                .filter(elm -> (elm instanceof ExecutableElement))
                .map(element -> ((ExecutableElement) element)).collect(Collectors.toSet());

        ClassInfoList routeClassInfoList =
                generationContext.getScanResult().getClassesWithMethodAnnotation(annotation);
        for (ClassInfo routeClassInfo : routeClassInfoList) {
            if (!routeClassInfo.getDeclaredMethodInfo().asMap().isEmpty()) {
                TypeElement type = elements.getTypeElement(routeClassInfo.getName());
                if (type == null) {
                    // on the processor path only: not part of the application
                    continue;
                }
                type.getEnclosedElements().stream()
                        .filter(elm -> elm.getAnnotationMirrors().stream()
                                .map(a -> a.getAnnotationType().toString()).filter(a -> a.equals(annotation))
                                .count() > 0)
                        .map(method -> ((ExecutableElement) method)).forEach(results::add);
            }
        }
        methodsByAnnotation.put(annotation, results);
        return results;
    }

    public Set<VariableElement> getParametersByAnnotation(String annotation) {
        if (parametersByAnnotation.containsKey(annotation)) {
            return parametersByAnnotation.get(annotation);
        }

        Elements elements = getGenerationContext().getElements();
        Set<VariableElement> results = annotatedWith(elements, annotation).stream()
                .filter(elm -> elm.getKind().equals(ElementKind.PARAMETER))
                .map(element -> ((VariableElement) element)).collect(Collectors.toSet());

        ClassInfoList routeClassInfoList =
                generationContext.getScanResult().getClassesWithMethodParameterAnnotation(annotation);
        for (ClassInfo routeClassInfo : routeClassInfoList) {
            if (!routeClassInfo.getDeclaredMethodInfo().asMap().isEmpty()) {
                TypeElement type = elements.getTypeElement(routeClassInfo.getName());
                if (type == null) {
                    // on the processor path only: not part of the application
                    continue;
                }
                for (Element elm : type.getEnclosedElements()) {
                    if ((elm instanceof ExecutableElement)) {
                        ExecutableElement method = ((ExecutableElement) elm);
                        method.getParameters().forEach(param -> param.getAnnotationMirrors().forEach(ano -> {
                            if (ano.getAnnotationType().toString().equals(annotation)) {
                                results.add(param);
                            }
                        }));
                    }
                }
            }
        }
        parametersByAnnotation.put(annotation, results);
        return results;
    }

    public TypeMirror getTypeMirror(Class clazz) {
        return getTypeMirror(clazz.getCanonicalName());
    }

    public TypeMirror getTypeMirror(String clazz) {
        return generationContext.getElements().getTypeElement(clazz).asType();
    }

    public Set<VariableElement> getFieldsByAnnotation(String annotation) {
        if (fieldsByAnnotation.containsKey(annotation)) {
            return fieldsByAnnotation.get(annotation);
        }
        Elements elements = getGenerationContext().getElements();
        Set<VariableElement> results = annotatedWith(elements, annotation).stream()
                .filter(elm -> (elm instanceof VariableElement)).map(element -> ((VariableElement) element))
                .collect(Collectors.toSet());

        ClassInfoList routeClassInfoList =
                generationContext.getScanResult().getClassesWithFieldAnnotation(annotation);
        for (ClassInfo routeClassInfo : routeClassInfoList) {
            if (!routeClassInfo.getDeclaredFieldInfo().asMap().isEmpty()) {
                TypeElement type = elements.getTypeElement(routeClassInfo.getName());
                if (type != null) {
                    type.getEnclosedElements().stream().filter(elm -> (elm instanceof VariableElement))
                            .filter(elm -> elm.getAnnotationMirrors().stream()
                                    .map(a -> a.getAnnotationType().toString()).filter(a -> a.equals(annotation))
                                    .count() > 0)
                            .map(method -> ((VariableElement) method)).forEach(results::add);
                }
            }
        }
        fieldsByAnnotation.put(annotation, results);
        return results;
    }

    public void addTask(Runnable task) {
        tasks.add(task);
    }

    public void runTasks() {
        tasks.forEach(Runnable::run);
    }

    public Optional<IOCGenerator> getGenerator(String annotation, TypeElement type,
                                               WiringElementType wiringElementType) {
        IOCContext.IOCGeneratorMeta meta =
                new IOCContext.IOCGeneratorMeta(annotation, type, wiringElementType);
        return getGenerators().get(meta).stream().min(GeneratorOrder.COMPARATOR)
                .map(generator -> (IOCGenerator) generator);
    }

    public SetMultimap<IOCGeneratorMeta, IOCGenerator<?>> getGenerators() {
        return generators;
    }

    public List<IOCGenerator<?>> getOrderedGenerators() {
        return generators.values().stream().distinct().sorted(GeneratorOrder.COMPARATOR)
                .collect(Collectors.toList());
    }

    public static class IOCGeneratorMeta {

        public final String annotation;
        public final TypeElement exactType;
        public final WiringElementType wiringElementType;

        public IOCGeneratorMeta(String annotation, TypeElement exactType,
                                WiringElementType wiringElementType) {
            this.annotation = annotation;
            this.wiringElementType = wiringElementType;
            this.exactType = exactType;
        }

        @Override
        public int hashCode() {
            return Objects.hash(annotation, exactType, wiringElementType);
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof IOCGeneratorMeta)) {
                return false;
            }
            IOCGeneratorMeta that = (IOCGeneratorMeta) o;
            return Objects.equals(annotation, that.annotation)
                    && Objects.equals(exactType, that.exactType)
                    && wiringElementType == that.wiringElementType;
        }

        @Override
        public String toString() {
            return "IOCGeneratorMeta{" + "annotation='" + annotation + '\'' + ", exactType=" + exactType
                    + ", wiringElementType=" + wiringElementType + '}';
        }
    }
}
