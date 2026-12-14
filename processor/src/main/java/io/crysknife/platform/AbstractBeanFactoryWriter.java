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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import io.crysknife.definition.BeanDefinition;
import io.crysknife.generator.InterceptedSubclassGenerator;
import io.crysknife.generator.ManagedBeanGenerator;
import io.crysknife.generator.ManagedBeanGenerator.Dep;
import io.crysknife.generator.api.ClassMetaInfo;
import io.crysknife.generator.context.IOCContext;
import io.crysknife.util.TypeUtils;

/** Renders the {@code <Bean>_Factory} of a managed bean with the platform's template. */
public abstract class AbstractBeanFactoryWriter extends AbstractFactoryWriter {

  private final InterceptedSubclassGenerator interceptedSubclassGenerator;

  protected AbstractBeanFactoryWriter(IOCContext iocContext) {
    super(iocContext);
    this.interceptedSubclassGenerator = new InterceptedSubclassGenerator(iocContext);
  }

  /** The source of the factory of {@code beanDefinition}. */
  public final String write(ManagedBeanGenerator owner, ClassMetaInfo classMetaInfo,
      BeanDefinition beanDefinition) {
    Map<String, Object> root = new HashMap<>();
    List<Dep> fields = new ArrayList<>();

    root.put("package", beanDefinition.getPackageName());
    root.put("clazz", beanDefinition.getSimpleClassName().replaceAll("\\.", "_"));
    root.put("bean", beanDefinition.getSimpleClassName());
    root.put("isDependent", TypeUtils.isDependent(beanDefinition));
    root.put("imports", classMetaInfo.getImports());
    root.put("deps", fields);
    root.put("isProxy", beanDefinition.isProxy());

    constructor(beanDefinition, root, fields, owner);
    newInstance(beanDefinition, classMetaInfo, root);
    deps(beanDefinition, fields, owner);

    platformData(beanDefinition, classMetaInfo, root);
    fieldDecorators(beanDefinition, classMetaInfo);
    methodDecorators(beanDefinition, classMetaInfo);
    classDecorators(beanDefinition, classMetaInfo);
    postConstruct(beanDefinition, root);
    preDestroy(classMetaInfo, beanDefinition);

    root.put("fields", classMetaInfo.getBodyStatements());
    root.put("preDestroy", classMetaInfo.getOnDestroy());
    root.put("doInitInstance", classMetaInfo.getDoInitInstance());
    root.put("doCreateInstance", classMetaInfo.getDoCreateInstance());
    root.put("factoryConstructor", classMetaInfo.getFactoryConstructor());

    return template("managedbean.ftlh").toSource(root);
  }

  /** Adds what only this platform's template needs. */
  protected abstract void platformData(BeanDefinition beanDefinition, ClassMetaInfo classMetaInfo,
      Map<String, Object> root);

  /**
   * The expression that creates the bean instance. A bean with intercepted methods is created
   * as its generated subclass, with the interceptor instances of the instance first: they are
   * {@code @Dependent} objects of the instance, created with it, destroyed with it.
   */
  protected void newInstance(BeanDefinition beanDefinition, ClassMetaInfo classMetaInfo,
      Map<String, Object> root) {
    String constructorParams = (String) root.get("constructorParams");
    List<String> arguments = new ArrayList<>();
    String type = beanDefinition.getSimpleClassName();
    if (!beanDefinition.getInterceptedMethods().isEmpty()) {
      InterceptedSubclassGenerator.Subclass subclass =
          interceptedSubclassGenerator.generate(beanDefinition, (String) root.get("clazz"));
      classMetaInfo.addToBody(subclass::getSource);
      subclass.getInterceptors().forEach(fqdn -> arguments.add(String.format(
          "addDependencyConstructor(beanManager.lookupBean(%s.class), deps)", fqdn)));
      type = subclass.getName();
    }
    if (constructorParams != null) {
      arguments.add(constructorParams);
    }
    root.put("newInstance", "new " + type + "(" + String.join(", ", arguments) + ")");
  }
}
