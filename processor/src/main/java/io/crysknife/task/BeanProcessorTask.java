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

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import jakarta.enterprise.context.Dependent;
import jakarta.enterprise.inject.Disposes;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Inject;
import jakarta.inject.Qualifier;
import javax.annotation.processing.RoundEnvironment;
import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.Elements;
import javax.lang.model.util.Types;
import javax.tools.Diagnostic;

import com.google.auto.common.MoreElements;
import com.google.auto.common.MoreTypes;
import io.crysknife.annotation.Application;
import io.crysknife.definition.BeanDefinition;
import io.crysknife.definition.BeanDefinitionFactory;
import io.crysknife.definition.InjectableVariableDefinition;
import io.crysknife.definition.MethodDefinition;
import io.crysknife.definition.MethodDefinitionFactory;
import io.crysknife.definition.ProducesBeanDefinition;
import io.crysknife.definition.VariableDefinition;
import io.crysknife.exception.GenerationException;
import io.crysknife.exception.UnableToCompleteException;
import io.crysknife.generator.api.GeneratorOrder;
import io.crysknife.generator.api.IOCGenerator;
import io.crysknife.generator.api.WiringElementType;
import io.crysknife.generator.context.IOCContext;
import io.crysknife.generator.context.oracle.BeanOracle;
import io.crysknife.logger.TreeLogger;
import io.crysknife.processor.DisposesProcessor;
import io.crysknife.processor.ProducesProcessor;
import io.crysknife.util.TypeUtils;

/**
 * @author Dmitrii Tikhomirov Created by treblereel 9/3/21
 */
public class BeanProcessorTask implements Task {

  private final IOCContext iocContext;
  private final TreeLogger logger;
  private final TypeMirror objectTypeMirror;
  private final Types types;
  private final Elements elements;
  private final RoundEnvironment roundEnvironment;
  private final BeanDefinitionFactory beanDefinitionFactory;
  private final MethodDefinitionFactory methodDefinitionFactory;
  private final Set<String> scoped;
  private final BeanOracle oracle;

  public BeanProcessorTask(IOCContext iocContext, TreeLogger logger) {
    this.iocContext = iocContext;
    this.logger = logger;
    this.oracle = new BeanOracle(iocContext, logger);
    this.beanDefinitionFactory = new BeanDefinitionFactory(iocContext, logger);
    this.methodDefinitionFactory = new MethodDefinitionFactory(iocContext, logger);

    this.types = iocContext.getGenerationContext().getTypes();
    this.elements = iocContext.getGenerationContext().getElements();
    this.roundEnvironment = iocContext.getGenerationContext().getRoundEnvironment();
    this.objectTypeMirror = elements.getTypeElement(Object.class.getCanonicalName()).asType();

    this.scoped = iocContext.getGenerators().entries().stream()
        .filter(gen -> gen.getKey().wiringElementType.equals(WiringElementType.BEAN))
        .sorted(Map.Entry.<IOCContext.IOCGeneratorMeta, IOCGenerator<?>>
            comparingByValue(GeneratorOrder.COMPARATOR).thenComparing(e -> e.getKey().annotation))
        .map(v -> v.getKey().annotation).collect(Collectors.toCollection(LinkedHashSet::new));
  }

  public void execute() {
    Set<TypeElement> elements = findClasspathAndRoundBeansAnnotatedWithScopeAnnotations();
    execute(elements);
  }

  public void execute(Set<TypeElement> elements) {
    elements.forEach(this::processBean);
    process();
  }

  private void process() {
    processInjectionPointsInUnscopedBeans();
    findProduces();
    findDisposers();

    processTypes();
    processTypeDecorators();
    processFieldDecorators();
    processMethodDecorators();

    logger.log(TreeLogger.INFO, "beans registered " + iocContext.getBeans().size());

    long count = iocContext.getBeans().values().stream().map(BeanDefinition::getFields)
        .mapToLong(Collection::size).sum();
    count = count + iocContext.getBeans().values().stream()
        .map(BeanDefinition::getConstructorParams).mapToLong(Collection::size).sum();

    logger.log(TreeLogger.INFO, "fields registered " + count);
  }

  private void processFieldDecorators() {
    iocContext.getGenerators().asMap().entrySet().stream()
        .filter(iocGeneratorMetaCollectionEntry -> iocGeneratorMetaCollectionEntry
            .getKey().wiringElementType.equals(WiringElementType.FIELD_DECORATOR))
        .forEach(iocGeneratorMetaCollectionEntry -> {
          iocGeneratorMetaCollectionEntry.getValue().forEach(gen -> {
            TypeElement annotation =
                elements.getTypeElement(iocGeneratorMetaCollectionEntry.getKey().annotation);

            Set<VariableElement> elements = roundEnvironment.getElementsAnnotatedWith(annotation)
                .stream().filter(elm -> elm.getKind().isField())
                .map(field -> MoreElements.asVariable(field)).collect(Collectors.toSet());

            elements.addAll(iocContext
                .getFieldsByAnnotation(iocGeneratorMetaCollectionEntry.getKey().annotation));

            Set<IOCGenerator<VariableDefinition>> generators =
                iocGeneratorMetaCollectionEntry.getValue().stream()
                    .map(em -> (IOCGenerator<VariableDefinition>) em)
                    .collect(Collectors.toSet());

            inDeclarationOrder(elements).forEach(field -> {
              TypeMirror erased = iocContext.getGenerationContext().getTypes()
                  .erasure(field.getEnclosingElement().asType());
              BeanDefinition bean = iocContext.getBeans().get(erased);
              if (bean != null) {
                boolean found = bean.getFields().stream()
                    .anyMatch(f -> f.getVariableElement().equals(field));
                if (found) {
                  bean.getFields().stream()
                      .filter(f -> f.getVariableElement().equals(field))
                      .forEach(f -> f.getDecorators().addAll(generators));
                } else {
                  VariableDefinition varDef = new VariableDefinition(bean, field);
                  varDef.getDecorators().addAll(generators);
                  bean.getDecoratedFields().add(varDef);
                }
              }
            });
          });
        });
  }

  /**
   * The fields by declaring type, then in the order they are declared, so that the generated code
   * decorates them in that order on every build.
   */
  private static List<VariableElement> inDeclarationOrder(Set<VariableElement> fields) {
    return fields.stream()
        .sorted(Comparator
            .comparing((VariableElement field) -> field.getEnclosingElement().toString())
            .thenComparingInt(
                field -> field.getEnclosingElement().getEnclosedElements().indexOf(field)))
        .collect(Collectors.toList());
  }

  private void processTypeDecorators() {
    iocContext.getGenerators().asMap().entrySet().stream()
        .filter(iocGeneratorMetaCollectionEntry -> iocGeneratorMetaCollectionEntry
            .getKey().wiringElementType.equals(WiringElementType.CLASS_DECORATOR))
        .forEach(iocGeneratorMetaCollectionEntry -> {
          iocContext
              .getTypeElementsByAnnotation(iocGeneratorMetaCollectionEntry.getKey().annotation)
              .stream().map(e -> iocContext.getGenerationContext().getTypes().erasure(e.asType()))
              .peek(this::processUnscopedDecoratedType)
              .forEach(type -> iocContext.getBean(type).getDecorators()
                  .addAll(iocGeneratorMetaCollectionEntry.getValue().stream()
                      .map(em -> (IOCGenerator<BeanDefinition>) em).collect(Collectors.toSet())));
        });
  }

  /**
   * A concrete class with a class decorator, such as a {@code @Bindable} model, but no scope is a
   * {@code @Dependent} bean, like an unscoped class with an injection point.
   */
  private void processUnscopedDecoratedType(TypeMirror type) {
    if (iocContext.getBeans().containsKey(type)) {
      return;
    }
    TypeElement typeElement = MoreTypes.asTypeElement(type);
    if (!typeElement.getKind().isClass()
        || typeElement.getModifiers().contains(Modifier.ABSTRACT)) {
      return;
    }
    if (typeElement.getAnnotation(io.crysknife.annotation.CircularDependency.class) != null) {
      throw new GenerationException("@CircularDependency bean " + typeElement.getQualifiedName()
          + " must be @ApplicationScoped or @Singleton");
    }
    IOCGenerator dependentGenerator = iocContext.getGenerator(Dependent.class.getCanonicalName(),
        MoreTypes.asTypeElement(objectTypeMirror), WiringElementType.BEAN).get();
    processBean(typeElement).ifPresent(bean -> bean.setIocGenerator(dependentGenerator));
  }

  private void processMethodDecorators() {
    iocContext.getGenerators().asMap().entrySet().stream()
        .filter(iocGeneratorMetaCollectionEntry -> iocGeneratorMetaCollectionEntry
            .getKey().wiringElementType.equals(WiringElementType.METHOD_DECORATOR))
        .forEach(iocGeneratorMetaCollectionEntry -> iocGeneratorMetaCollectionEntry.getValue()
            .forEach(gen -> {
              TypeElement annotation =
                  elements.getTypeElement(iocGeneratorMetaCollectionEntry.getKey().annotation);
              Set<ExecutableElement> elements =
                  iocContext.getMethodsByAnnotation(annotation.toString()).stream()
                      .filter(elm -> elm.getKind().equals(ElementKind.METHOD))
                      .map(elm -> MoreElements.asExecutable(elm)).collect(Collectors.toSet());

              elements.forEach(e -> {
                BeanDefinition bean = iocContext.getBeans()
                    .get(types.erasure(e.getEnclosingElement().asType()));
                // the class path scan also finds the methods of classes that are no beans
                if (bean == null) {
                  return;
                }
                methodDefinitionFactory.getOrCreate(bean, e).getDecorators()
                    .addAll(iocGeneratorMetaCollectionEntry.getValue().stream()
                        .map(em -> (IOCGenerator<MethodDefinition>) em)
                        .collect(Collectors.toSet()));
              });
            }));
  }

  private void findProduces() {
    ProducesProcessor producesProcessor = new ProducesProcessor(iocContext, logger);
    Set<Element> foundByAPT =
        (Set<Element>) roundEnvironment.getElementsAnnotatedWith(Produces.class);
    Set<Element> produces = new HashSet<>(foundByAPT);
    produces.addAll(iocContext.getMethodsByAnnotation(Produces.class.getCanonicalName()));
    List<UnableToCompleteException> errors = new ArrayList<>();

    for (Element produce : produces) {
      try {
        producesProcessor.process(produce);
      } catch (UnableToCompleteException e) {
        errors.add(e);
      }
    }

    if (!errors.isEmpty()) {
      for (UnableToCompleteException error : errors) {
        logger.log(TreeLogger.Type.ERROR, error.getMessage());
      }
      throw new GenerationException();
    }
  }

  private void findDisposers() {
    Set<Element> disposed = new HashSet<>(roundEnvironment.getElementsAnnotatedWith(Disposes.class));
    disposed.addAll(iocContext.getParametersByAnnotation(Disposes.class.getCanonicalName()));
    List<String> errors = new DisposesProcessor(iocContext).process(disposed);
    if (!errors.isEmpty()) {
      errors.forEach(error -> logger.log(TreeLogger.Type.ERROR, error));
      throw new GenerationException();
    }
  }

  private void processTypes() {
    List<String> errors = new ArrayList<>();
    Set<VariableElement> typeVariablePoints = new HashSet<>();
    iocContext.getBeans().forEach((type, definition) -> {
      Set<InjectableVariableDefinition> dependencies = new HashSet<>();
      dependencies.addAll(definition.getFields());
      dependencies.addAll(definition.getConstructorParams());

      for (InjectableVariableDefinition point : dependencies) {
        // CDI: an injection point whose type is a type variable is a definition error
        if (point.getVariableElement().asType().getKind() == TypeKind.TYPEVAR) {
          if (typeVariablePoints.add(point.getVariableElement())) {
            errors.add(reportTypeVariableError(point));
          }
          continue;
        }

        TypeMirror beanTypeMirror = types.erasure(point.getVariableElement().asType());
        TypeElement beanTypeElement = MoreTypes.asTypeElement(beanTypeMirror);

        Optional<IOCGenerator> candidate = iocContext.getGenerator(Inject.class.getCanonicalName(),
            beanTypeElement, WiringElementType.FIELD_TYPE);

        // Case 1: buildin type, annotations such as @Named are generator arguments, not qualifiers
        if (candidate.isPresent()) {
          point.setGenerator(candidate.get());
          BeanDefinition provided = oracle.guess(type, point);
          if (provided != null) {
            point.setImplementation(provided);
          }
          continue;
        }

        if (iocContext.getBeans().get(beanTypeMirror) instanceof ProducesBeanDefinition) {
          continue;
        }

        // Case 1b: a type provided by a ContextualTypeProvider. Its qualifiers are passed to the
        // provider as arguments (ContextualTypeProvider.provide), so they select nothing among
        // beans. A plain Provider<T> receives no qualifiers and keeps the resolution below.
        BeanDefinition provided = iocContext.getBeans().get(beanTypeMirror);
        if (provided != null && provided.getIocGenerator()
            .filter(IOCProviderTask.ProviderStatelessIOCGenerator.class::isInstance)
            .map(IOCProviderTask.ProviderStatelessIOCGenerator.class::cast)
            .filter(IOCProviderTask.ProviderStatelessIOCGenerator::receivesQualifiers)
            .isPresent()) {
          point.setImplementation(provided);
          definition.getDependencies().add(provided);
          continue;
        }

        // Case 2: qualified concrete type, qualifiers must match (CDI typesafe resolution)
        if (oracle.isQualifiedConcreteInjectionPoint(point)) {
          Set<BeanDefinition> candidates = oracle.resolveQualifiedConcrete(point);
          if (candidates.size() == 1) {
            BeanDefinition bean = candidates.iterator().next();
            point.setImplementation(bean);
            definition.getDependencies().add(bean);
          } else {
            TypeMirror erased = types.erasure(point.getVariableElement().asType());
            errors.add(reportResolutionError(point, erased, candidates));
          }
          continue;
        }

        // Case 3: parameterized type, beans must be assignable to it (CDI typesafe resolution)
        Optional<TypeMirror> parameterized = oracle.getParameterizedPointType(type, point);
        if (parameterized.isPresent()) {
          Set<BeanDefinition> candidates = oracle.resolveParameterized(parameterized.get());
          if (candidates.size() == 1) {
            BeanDefinition bean = candidates.iterator().next();
            point.setImplementation(bean);
            definition.getDependencies().add(bean);
          } else {
            errors.add(reportResolutionError(point, parameterized.get(), candidates));
          }
          continue;
        }

        // Case 4: qualified interface or abstract type, qualifiers must match (CDI typesafe
        // resolution)
        Optional<TypeMirror> qualified = oracle.getQualifiedAbstractPointType(type, point);
        if (qualified.isPresent()) {
          Set<BeanDefinition> candidates = oracle.resolveQualified(qualified.get(), point);
          if (candidates.size() == 1) {
            BeanDefinition bean = candidates.iterator().next();
            point.setImplementation(bean);
            definition.getDependencies().add(bean);
          } else {
            errors.add(reportResolutionError(point, qualified.get(), candidates));
          }
          continue;
        }

        BeanDefinition implementation = oracle.guess(type, point);
        if (implementation != null) {
          point.setImplementation(implementation);
          definition.getDependencies().add(implementation);
        }
      }
    });

    if (!errors.isEmpty()) {
      errors.forEach(error -> logger.log(TreeLogger.Type.ERROR, error));
      throw new GenerationException(String.join("\n", errors));
    }
  }

  private String reportResolutionError(InjectableVariableDefinition point, TypeMirror type,
      Set<BeanDefinition> candidates) {
    VariableElement element = point.getVariableElement();
    String qualifiers = element.getAnnotationMirrors().stream()
        .filter(a -> a.getAnnotationType().asElement()
            .getAnnotation(Qualifier.class) != null)
        .map(AnnotationMirror::toString).collect(Collectors.joining(" "));
    String target = qualifiers.isEmpty() ? type.toString()
        : String.format("%s with qualifiers %s", type, qualifiers);
    String message;
    if (candidates.isEmpty()) {
      message = String.format("Unsatisfied dependency for type %s", target);
    } else {
      message = String.format("Ambiguous dependency for type %s: %s", target,
          candidates.stream().map(bean -> bean.getType().toString()).sorted()
              .collect(Collectors.joining(", ")));
    }
    message = String.format("%s at injection point %s", message, location(element));
    iocContext.getGenerationContext().getProcessingEnvironment().getMessager()
        .printMessage(Diagnostic.Kind.ERROR, message, element);
    return message;
  }

  private String reportTypeVariableError(InjectableVariableDefinition point) {
    VariableElement element = point.getVariableElement();
    String message = String.format(
        "Injection point %s has the type variable %s as its type, which is not allowed",
        location(element), element.asType());
    iocContext.getGenerationContext().getProcessingEnvironment().getMessager()
        .printMessage(Diagnostic.Kind.ERROR, message, element);
    return message;
  }

  private static String location(VariableElement element) {
    Element enclosing = element.getEnclosingElement();
    return enclosing.getKind() == ElementKind.CONSTRUCTOR
        ? String.format("parameter %s of constructor %s", element.getSimpleName(),
            enclosing.getEnclosingElement())
        : String.format("%s.%s", enclosing, element.getSimpleName());
  }

  private Set<TypeElement> findClasspathAndRoundBeansAnnotatedWithScopeAnnotations() {
    return Stream.of(scoped.stream().map(sc -> {
      TypeElement annotation = elements.getTypeElement(sc);
      return roundEnvironment.getElementsAnnotatedWith(annotation);
    }).flatMap(Collection::stream).filter(elm -> elm.getKind().isClass()).map(MoreElements::asType),
        scoped.stream()
            .map(sc -> iocContext.getGenerationContext().getScanResult()
                .getClassesWithAnnotation(sc))
            .flatMap(Collection::stream).map(elm -> {
              TypeElement te = elements.getTypeElement(elm.getName());
              if (te == null) {
                logger.log(TreeLogger.Type.WARN,
                    "Cannot resolve TypeElement for classpath class: " + elm.getName());
              }
              return te;
            })
            .filter(elm -> elm != null && elm.getKind().isClass()))
        .flatMap(Function.identity()).collect(Collectors.toSet());
  }

  private void processInjectionPointsInUnscopedBeans() {
    String[] annotations = scoped.toArray(new String[scoped.size()]);

    Set<TypeMirror> unscoped = roundEnvironment.getElementsAnnotatedWith(Inject.class).stream()
        .map(p -> MoreElements.asType(p.getEnclosingElement()))
        .filter(type -> type.getAnnotation(Application.class) == null) // TODO
        .filter(
            type -> type.getKind().isClass() && !type.getModifiers().contains(Modifier.ABSTRACT))
        .filter(point -> !TypeUtils.containsAnnotation(point, annotations))
        .map(elm -> iocContext.getGenerationContext().getTypes().erasure(elm.asType()))
        .filter(type -> !iocContext.getBeans().containsKey(type)).collect(Collectors.toSet());

    IOCGenerator dependentGenerator = iocContext.getGenerator(Dependent.class.getCanonicalName(),
        MoreTypes.asTypeElement(objectTypeMirror), WiringElementType.BEAN).get();

    for (TypeMirror typeMirror : unscoped) {
      TypeElement typeElement = MoreTypes.asTypeElement(typeMirror);
      processBean(typeElement).ifPresent(bean -> bean.setIocGenerator(dependentGenerator));
    }
  }

  private Optional<BeanDefinition> processBean(TypeElement type) {
    TypeMirror key = types.erasure(type.asType());
    if (!iocContext.getBeans().containsKey(key)) {
      try {
        BeanDefinition bean = beanDefinitionFactory.of(key);
        setBeanDefinitionGenerator(bean);

        for (TypeMirror supr : types.directSupertypes(key)) {
          if (!types.isSameType(objectTypeMirror, supr)) {
            TypeMirror parent = types.erasure(supr);
            Optional<BeanDefinition> candidate = processBean(MoreTypes.asTypeElement(parent));
            candidate.ifPresent(can -> can.getSubclasses().add(bean));
          }
        }
        iocContext.getBeans().put(key, bean);
        return Optional.of(bean);
      } catch (UnableToCompleteException e) {
        throw new GenerationException(e);
      }
    } else {
      return Optional.of(iocContext.getBeans().get(key));
    }
  }

  private void setBeanDefinitionGenerator(BeanDefinition bean) {
    Set<String> intersection = bean.getAnnotationMirrors().stream()
        .map(anno -> anno.getAnnotationType().toString()).collect(Collectors.toSet());
    intersection.retainAll(scoped);

    if (!intersection.isEmpty()) {
      String annotation = scoped.stream().filter(intersection::contains).findFirst().get();
      Optional<IOCGenerator> generator = iocContext.getGenerator(annotation,
          MoreTypes.asTypeElement(objectTypeMirror), WiringElementType.BEAN);
      generator.ifPresent(bean::setIocGenerator);
    }
  }
}
