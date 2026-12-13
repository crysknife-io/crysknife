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
package io.crysknife.client.internal.proxy;

import java.util.HashMap;
import java.util.Map;

import io.crysknife.client.BeanManager;
import io.crysknife.client.internal.weak.WeakMap;

/**
 * The interceptor instances bound to the instances they intercept (CDI 4.0, 9.2), for the JRE: the
 * AspectJ advice of a bean is shared by all its instances. The bean's factory binds the interceptors
 * when it creates an instance, as {@code @Dependent} dependencies destroyed with it.
 */
public final class InterceptorInstances {

  private static final WeakMap<Object, Map<Class<?>, Object>> BOUND = new WeakMap<>();

  private InterceptorInstances() {}

  public static <I> I bind(Object target, Class<I> type, I interceptor) {
    Map<Class<?>, Object> bound = BOUND.get(target);
    if (bound == null) {
      bound = new HashMap<>();
      BOUND.set(target, bound);
    }
    bound.put(type, interceptor);
    return interceptor;
  }

  /**
   * The interceptor of {@code type} bound to {@code target}. An object no factory created, such as
   * one the application constructs itself, gets one bound on its first intercepted call.
   */
  @SuppressWarnings("unchecked")
  public static <I> I of(Object target, Class<I> type, BeanManager beanManager) {
    Map<Class<?>, Object> bound = BOUND.get(target);
    I interceptor = bound == null ? null : (I) bound.get(type);
    if (interceptor == null) {
      interceptor = bind(target, type, beanManager.lookupBean(type).getInstance());
    }
    return interceptor;
  }
}
