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

import io.crysknife.client.internal.weak.WeakMap;

/**
 * Static registry mapping model classes to their generated proxy factory functions. Populated at
 * bootstrap time by generated code.
 *
 * @author Dmitrii Tikhomirov
 */
public final class BindableProxyRegistry {

  private static final Map<Class<?>, Registration> factories = new HashMap<>();
  /** The one proxy of each raw model object; weak, so a proxy does not outlive its object. */
  private static final WeakMap<Object, BindableProxy<?>> proxies = new WeakMap<>();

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

  /** Whether {@code value} is a proxy or an instance of a class with a generated proxy. */
  public static boolean isBindable(Object value) {
    return value instanceof BindableProxy
        || (value != null && factories.containsKey(value.getClass()));
  }

  /** Creates a new model instance and returns its proxy. */
  public static BindableProxy<?> create(Class<?> modelType) {
    Registration registration = lookup(modelType);
    return proxyFor(registration.modelFactory.get(), modelType);
  }

  /** Returns the proxy of an existing model instance, without constructing another model. */
  public static BindableProxy<?> wrap(Object model) {
    return proxyFor(model);
  }

  /**
   * Returns <em>the</em> proxy of {@code rawOrProxy}: the same proxy for every caller, created on
   * first use. A proxy is returned as is. The object's own class must be {@code @Bindable}.
   *
   * @throws IllegalArgumentException if no proxy is generated for the object's class
   */
  public static <T> BindableProxy<T> proxyFor(T rawOrProxy) {
    if (!(rawOrProxy instanceof BindableProxy)) {
      // fail for a non-bindable class even if a superclass factory created its proxy earlier
      lookup(rawOrProxy.getClass());
    }
    return proxyFor(rawOrProxy, rawOrProxy.getClass());
  }

  /**
   * Like {@link #proxyFor(Object)}, but creates the proxy with the factory of
   * {@code bindableType}, which may be a {@code @Bindable} superclass of the object's class.
   */
  @SuppressWarnings("unchecked")
  public static <T> BindableProxy<T> proxyFor(T rawOrProxy, Class<?> bindableType) {
    if (rawOrProxy instanceof BindableProxy) {
      return (BindableProxy<T>) rawOrProxy;
    }
    BindableProxy<?> proxy = proxies.get(rawOrProxy);
    if (proxy == null) {
      proxy = lookup(mostSpecific(rawOrProxy.getClass(), bindableType)).proxyFactory
          .apply(rawOrProxy);
      proxies.set(rawOrProxy, proxy);
    }
    return (BindableProxy<T>) proxy;
  }

  /**
   * The object's nearest {@code @Bindable} class, which may be a subclass of {@code bindableType}:
   * an object has one proxy, and a proxy of the subclass also serves callers that ask for the
   * superclass, while a proxy of the superclass cannot be cast to the subclass.
   */
  private static Class<?> mostSpecific(Class<?> objectType, Class<?> bindableType) {
    for (Class<?> type = objectType; type != null && type != bindableType;
        type = type.getSuperclass()) {
      if (factories.containsKey(type)) {
        return type;
      }
    }
    return bindableType;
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
