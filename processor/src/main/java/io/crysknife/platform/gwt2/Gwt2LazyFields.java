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
package io.crysknife.platform.gwt2;

import java.util.List;
import java.util.stream.Collectors;

import io.crysknife.definition.BeanDefinition;
import io.crysknife.definition.InjectableVariableDefinition;
import io.crysknife.definition.ProducesBeanDefinition;
import io.crysknife.exception.GenerationException;
import io.crysknife.util.GenerationUtils;

/**
 * Lazy field injection on GWT2: the bean instance is wrapped in a JS {@code Proxy} whose get trap
 * injects a field on its first read. The trap is keyed by the name GWT gives the field, which
 * {@code Impl.getNameOf} knows; the field is read and written by its JSNI accessors. Those
 * accessors reference the field, so GWT keeps every injected field, read or not, and the key is
 * never {@code null} for generated code; the {@code null} check only guards a field GWT pruned
 * anyway.
 */
final class Gwt2LazyFields {

  private final Gwt2Accessors accessors;

  Gwt2LazyFields(Gwt2Accessors accessors) {
    this.accessors = accessors;
  }

  /** One statement per injected field, registering its trap. */
  List<String> fieldInterceptors(BeanDefinition beanDefinition) {
    return beanDefinition.getFields().stream().map(this::interceptor)
        .collect(Collectors.toList());
  }

  private String interceptor(InjectableVariableDefinition fieldPoint) {
    if (fieldPoint.getEnclosingBeanDefinition() instanceof ProducesBeanDefinition) {
      throw new GenerationException(fieldPoint.getVariableElement().getSimpleName().toString());
    }
    String varName = GenerationUtils.factoryFieldName(fieldPoint, "field");
    String key = "key_" + fieldPoint.getVariableElement().getSimpleName();
    String getter = accessors.getter(fieldPoint.getVariableElement());
    String setter = accessors.setter(fieldPoint.getVariableElement());
    return "{ String " + key + " = com.google.gwt.core.client.impl.Impl.getNameOf(\""
        + JsniNames.fieldRef(fieldPoint.getVariableElement()) + "\"); if (" + key
        + " != null) { interceptor.addGetPropertyInterceptor(" + key
        + ", new Gwt2OnFieldAccessed(this, instance, () -> this." + varName + ".get(), t -> "
        + getter + "(t), (t, v) -> " + setter + "(t, v))); } }";
  }
}
