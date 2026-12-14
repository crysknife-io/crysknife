/*
 * Copyright (C) 2021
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
package io.crysknife.client.internal.gwt2;

import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;

import io.crysknife.client.InstanceFactory;
import io.crysknife.client.internal.BeanFactory;

/**
 * The get trap of a lazily injected field on GWT2. GWT renames fields, so unlike J2CL's
 * {@code OnFieldAccessed} it does not use the property name: it reads and writes the field
 * through the JSNI accessors the processor generates. Writing through JSNI also keeps the GWT
 * compiler from treating a field that Java code never writes as always {@code null}.
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public final class Gwt2OnFieldAccessed implements BiFunction<Object, String, Object> {

  private final BeanFactory beanFactory;
  // JS Proxy handlers receive the target, but dependencies belong to the returned proxy.
  private final Object owner;
  private final Supplier<InstanceFactory> supplier;
  private final Function<Object, Object> getter;
  private final BiConsumer<Object, Object> setter;

  public Gwt2OnFieldAccessed(BeanFactory beanFactory, Object owner,
      Supplier<InstanceFactory> supplier, Function<Object, Object> getter,
      BiConsumer<Object, Object> setter) {
    this.beanFactory = beanFactory;
    this.owner = owner;
    this.supplier = supplier;
    this.getter = getter;
    this.setter = setter;
  }

  @Override
  public Object apply(Object target, String propertyKey) {
    if (getter.apply(target) == null) {
      setter.accept(target,
          beanFactory.addDependencyField(owner == null ? target : owner, supplier.get()));
    }
    return getter.apply(target);
  }
}
