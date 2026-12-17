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
package io.crysknife.platform;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import com.github.javaparser.ast.type.ClassOrInterfaceType;
import io.crysknife.client.InstanceFactory;
import io.crysknife.definition.BeanDefinition;
import io.crysknife.definition.InjectableVariableDefinition;
import io.crysknife.exception.GenerationException;
import io.crysknife.generator.ManagedBeanGenerator.Dep;
import io.crysknife.generator.api.ClassMetaInfo;
import io.crysknife.generator.api.GeneratorOrder;
import io.crysknife.generator.api.IOCGenerator;
import io.crysknife.generator.context.IOCContext;
import io.crysknife.generator.helpers.FreemarkerTemplateGenerator;
import io.crysknife.generator.helpers.PostConstructAnnotationGenerator;
import io.crysknife.generator.helpers.PreDestroyAnnotationGenerator;
import io.crysknife.util.GenerationUtils;

/**
 * What the factories of all platforms share: the dependencies of a bean, its constructor
 * arguments and the expression that creates it, its lifecycle callbacks and its decorators. The
 * platform writers add what differs and render their own templates.
 */
public abstract class AbstractFactoryWriter {

  protected final IOCContext iocContext;
  protected final GenerationUtils generationUtils;
  private final PostConstructAnnotationGenerator postConstructAnnotation;
  private final PreDestroyAnnotationGenerator preDestroyAnnotation;

  protected AbstractFactoryWriter(IOCContext iocContext) {
    this.iocContext = iocContext;
    this.generationUtils = new GenerationUtils(iocContext);
    this.postConstructAnnotation = new PostConstructAnnotationGenerator(iocContext);
    this.preDestroyAnnotation = new PreDestroyAnnotationGenerator(iocContext);
  }

  /** The template {@code name} of the current platform. */
  protected FreemarkerTemplateGenerator template(String name) {
    return new FreemarkerTemplateGenerator(
        iocContext.getGenerationContext().getPlatform().templateDir() + "/" + name);
  }

  protected void deps(BeanDefinition beanDefinition, List<Dep> fields, IOCGenerator<?> owner) {
    beanDefinition.getFields().stream().map(field -> processField(field, "field", owner))
        .forEach(fields::add);
  }

  protected void constructor(BeanDefinition beanDefinition, Map<String, Object> root,
      List<Dep> fields, IOCGenerator<?> owner) {
    String params = null;
    if (!beanDefinition.getConstructorParams().isEmpty()) {
      params = beanDefinition.getConstructorParams().stream()
          .map(p -> "_constructor_" + p.getVariableElement().getSimpleName().toString())
          .map(f -> "addDependencyConstructor(this." + f + ".get(), deps)")
          .collect(Collectors.joining(","));

      beanDefinition.getConstructorParams().stream()
          .map(field -> processField(field, "constructor", owner)).forEach(fields::add);
    }
    root.put("constructorParams", params);
  }

  protected Dep processField(InjectableVariableDefinition fieldPoint, String kind,
      IOCGenerator<?> owner) {
    Dep dependency = new Dep();
    dependency.fieldName = GenerationUtils.factoryFieldName(fieldPoint, kind);
    dependency.call = generateFactoryFieldDeclaration(fieldPoint, owner);
    dependency.fqdn = generationUtils.getActualQualifiedBeanName(fieldPoint);
    return dependency;
  }

  protected String generateFactoryFieldDeclaration(InjectableVariableDefinition fieldPoint,
      IOCGenerator<?> owner) {
    String typeQualifiedName = generationUtils.getActualQualifiedBeanName(fieldPoint);
    ClassOrInterfaceType supplier =
        new ClassOrInterfaceType().setName(Supplier.class.getSimpleName());

    ClassOrInterfaceType type = new ClassOrInterfaceType();
    type.setName(InstanceFactory.class.getSimpleName());
    type.setTypeArguments(new ClassOrInterfaceType().setName(typeQualifiedName));
    supplier.setTypeArguments(type);

    String beanCall;
    if (fieldPoint.getImplementation().isPresent()
        && fieldPoint.getImplementation().get().getIocGenerator().isPresent()) {
      beanCall = fieldPoint.getImplementation().get().getIocGenerator().get()
          .generateBeanLookupCall(fieldPoint);
    } else if (fieldPoint.getGenerator().isPresent()) {
      beanCall = fieldPoint.getGenerator().get().generateBeanLookupCall(fieldPoint);
    } else {
      beanCall = owner.generateBeanLookupCall(fieldPoint);
    }
    if (beanCall == null) {
      throw new GenerationException(
          "No bean call for " + fieldPoint.getVariableElement().asType());
    }
    return String.format("() -> %s", beanCall);
  }

  protected void postConstruct(BeanDefinition beanDefinition, Map<String, Object> root) {
    List<String> postConstruct = new ArrayList<>();
    postConstructAnnotation.execute(postConstruct, beanDefinition);
    root.put("postConstruct", postConstruct);
  }

  protected void preDestroy(ClassMetaInfo classMetaInfo, BeanDefinition beanDefinition) {
    Optional<String> preDestroy = preDestroyAnnotation.generate(beanDefinition);
    preDestroy.ifPresent(preDestroyCall -> classMetaInfo.addToOnDestroy(() -> preDestroyCall));
  }

  protected void classDecorators(BeanDefinition beanDefinition, ClassMetaInfo classMetaInfo) {
    beanDefinition.getDecorators().stream().sorted(GeneratorOrder.COMPARATOR)
        .forEach(g -> g.generate(classMetaInfo, beanDefinition));
  }

  protected void methodDecorators(BeanDefinition beanDefinition, ClassMetaInfo classMetaInfo) {
    beanDefinition.getMethods().forEach(method -> method.getDecorators().stream()
        .sorted(GeneratorOrder.COMPARATOR)
        .forEach(decorator -> decorator.generate(classMetaInfo, method)));
  }

  protected void fieldDecorators(BeanDefinition beanDefinition, ClassMetaInfo classMetaInfo) {
    beanDefinition.getFields().forEach(field -> field.getDecorators().stream()
        .sorted(GeneratorOrder.COMPARATOR).forEach(g -> g.generate(classMetaInfo, field)));
    beanDefinition.getDecoratedFields().forEach(field -> field.getDecorators().stream()
        .sorted(GeneratorOrder.COMPARATOR).forEach(g -> g.generate(classMetaInfo, field)));
  }
}
