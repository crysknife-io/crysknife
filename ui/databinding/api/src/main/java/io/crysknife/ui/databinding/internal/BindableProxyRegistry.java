/*
 * Copyright © 2025 Treblereel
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
package io.crysknife.ui.databinding.internal;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Static registry mapping model classes to their generated proxy factory functions. Populated at
 * bootstrap time by generated code.
 *
 * @author Dmitrii Tikhomirov
 */
public final class BindableProxyRegistry {

  private static final Map<Class<?>, Registration> factories = new HashMap<>();

  private BindableProxyRegistry() {
  }

  /**
   * @param modelFactory creates a new model instance (for {@code DataBinder.forType})
   * @param proxyFactory wraps an existing model instance in a new proxy
   */
  public static void register(Class<?> modelType, Supplier<?> modelFactory,
      Function<Object, BindableProxy<?>> proxyFactory) {
    factories.put(modelType, new Registration(modelFactory, proxyFactory));
  }

  /** Creates a proxy around a new model instance. */
  public static BindableProxy<?> create(Class<?> modelType) {
    Registration registration = lookup(modelType);
    return registration.proxyFactory.apply(registration.modelFactory.get());
  }

  /** Creates a proxy around an existing model instance, without constructing another model. */
  public static BindableProxy<?> wrap(Object model) {
    return lookup(model.getClass()).proxyFactory.apply(model);
  }

  private static Registration lookup(Class<?> modelType) {
    Registration factory = factories.get(modelType);
    if (factory == null) {
      for (Class<?> parent = modelType.getSuperclass(); parent != null;
          parent = parent.getSuperclass()) {
        if (factories.containsKey(parent)) {
          throw new IllegalArgumentException("No @Bindable proxy registered for "
              + modelType.getName() + ". Annotate it with @Bindable, or bind its @Bindable"
              + " superclass: DataBinder.forType(" + parent.getName()
              + ".class).setModel(model).");
        }
      }
      throw new IllegalArgumentException(
          "No @Bindable proxy registered for " + modelType.getName()
              + ". Annotate the class with @Bindable and make it a bean (e.g. @Dependent).");
    }
    return factory;
  }

  private static final class Registration {
    final Supplier<?> modelFactory;
    final Function<Object, BindableProxy<?>> proxyFactory;

    Registration(Supplier<?> modelFactory, Function<Object, BindableProxy<?>> proxyFactory) {
      this.modelFactory = modelFactory;
      this.proxyFactory = proxyFactory;
    }
  }
}
