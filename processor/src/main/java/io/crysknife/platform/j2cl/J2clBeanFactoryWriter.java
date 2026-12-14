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
package io.crysknife.platform.j2cl;

import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import javax.lang.model.element.Modifier;
import javax.lang.model.util.ElementFilter;

import com.google.auto.common.MoreTypes;
import elemental2.core.Function;
import io.crysknife.definition.BeanDefinition;
import io.crysknife.generator.api.ClassMetaInfo;
import io.crysknife.generator.context.IOCContext;
import io.crysknife.platform.AbstractBeanFactoryWriter;
import jsinterop.annotations.JsProperty;
import jsinterop.annotations.JsType;
import org.treblereel.j2cl.processors.utils.J2CLUtils;

/**
 * A J2CL factory wraps the bean in a JS {@code Proxy} for lazy field injection and declares a
 * native {@code <Bean>Proxy} type that exposes the bean's private methods by their J2CL names.
 */
public class J2clBeanFactoryWriter extends AbstractBeanFactoryWriter {

  private final J2CLUtils j2CLUtils;
  private final J2clLazyFields lazyFields;

  public J2clBeanFactoryWriter(IOCContext iocContext) {
    super(iocContext);
    this.j2CLUtils =
        new J2CLUtils(iocContext.getGenerationContext().getProcessingEnvironment());
    this.lazyFields = new J2clLazyFields(iocContext);
  }

  @Override
  protected void platformData(BeanDefinition beanDefinition, ClassMetaInfo classMetaInfo,
      Map<String, Object> root) {
    Set<String> methods = ElementFilter
        .methodsIn(MoreTypes.asTypeElement(beanDefinition.getType()).getEnclosedElements())
        .stream().filter(method -> method.getModifiers().contains(Modifier.PRIVATE))
        .filter(method -> !method.getModifiers().contains(Modifier.NATIVE))
        .map(j2CLUtils::getMethodMangledName).collect(Collectors.toSet());
    if (!methods.isEmpty()) {
      classMetaInfo.addImport(JsType.class);
      classMetaInfo.addImport(JsProperty.class);
      classMetaInfo.addImport(Function.class);
      root.put("privateMethods", methods);
    }
    root.put("fieldInterceptors", lazyFields.fieldInterceptors(beanDefinition));
  }
}
