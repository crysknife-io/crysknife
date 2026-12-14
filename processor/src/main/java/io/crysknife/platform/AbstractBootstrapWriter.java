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
import java.util.Set;
import java.util.stream.Collectors;

import jakarta.ejb.Startup;

import io.crysknife.definition.BeanDefinition;
import io.crysknife.exception.GenerationException;
import io.crysknife.generator.BootstrapperGenerator;
import io.crysknife.generator.ManagedBeanGenerator.Dep;
import io.crysknife.generator.api.ClassMetaInfo;
import io.crysknife.generator.context.IOCContext;

import static io.crysknife.util.TypeUtils.isDependent;

/** Renders the {@code <App>Bootstrap} of the application with the platform's template. */
public abstract class AbstractBootstrapWriter extends AbstractFactoryWriter {

  protected AbstractBootstrapWriter(IOCContext iocContext) {
    super(iocContext);
  }

  /** The source of the bootstrap of the {@code @Application} bean. */
  public final String write(BootstrapperGenerator owner, ClassMetaInfo classMetaInfo,
      BeanDefinition beanDefinition) {
    Map<String, Object> root = new HashMap<>();
    List<Dep> fields = new ArrayList<>();

    root.put("package", beanDefinition.getPackageName());
    root.put("bean", beanDefinition.getSimpleClassName());
    root.put("imports", classMetaInfo.getImports());
    root.put("deps", fields);

    deps(beanDefinition, fields, owner);
    fieldDecorators(beanDefinition, classMetaInfo);
    platformData(beanDefinition, classMetaInfo, root);
    methodDecorators(beanDefinition, classMetaInfo);
    postConstruct(beanDefinition, root);
    runOnStartup(root);

    root.put("fields", classMetaInfo.getBodyStatements());
    root.put("preDestroy", classMetaInfo.getOnDestroy());
    root.put("doInitInstance", classMetaInfo.getDoInitInstance());

    return template("bootstrap.ftlh").toSource(root);
  }

  /** Adds what only this platform's template needs. */
  protected abstract void platformData(BeanDefinition beanDefinition, ClassMetaInfo classMetaInfo,
      Map<String, Object> root);

  private void runOnStartup(Map<String, Object> root) {
    Set<String> onStartup = iocContext.getTypeElementsByAnnotation(Startup.class.getCanonicalName())
        .stream().map(type -> {
          if (isDependent(iocContext.getBean(type.asType()))) {
            throw new GenerationException(
                "Bean, annotated with @Startup, must be @Singleton or @ApplicationScoped : "
                    + type);
          }
          return type.asType().toString();
        }).collect(Collectors.toSet());
    root.put("onStartup", onStartup);
  }
}
