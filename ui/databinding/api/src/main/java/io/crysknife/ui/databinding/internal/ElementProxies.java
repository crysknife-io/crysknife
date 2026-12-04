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

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.UnaryOperator;

/**
 * Element conversion for observable collections of {@code @Bindable} elements: elements are handed
 * out as their shared proxies and stored raw.
 *
 * @author Dmitrii Tikhomirov
 */
final class ElementProxies {

  private ElementProxies() {
  }

  /** The raw object of a proxy; other values unchanged. */
  static Object in(Object value) {
    return value instanceof BindableProxy ? ((BindableProxy<?>) value).unwrap() : value;
  }

  @SuppressWarnings("unchecked")
  static <E> Collection<E> inAll(Collection<?> values) {
    List<Object> raw = new ArrayList<>(values.size());
    for (Object value : values) {
      raw.add(in(value));
    }
    return (Collection<E>) raw;
  }

  @SuppressWarnings("unchecked")
  static <E> E out(UnaryOperator<Object> proxies, E element) {
    return proxies == null ? element : (E) proxies.apply(element);
  }

  static Object[] outAll(UnaryOperator<Object> proxies, Object[] elements) {
    if (proxies != null) {
      for (int i = 0; i < elements.length; i++) {
        elements[i] = proxies.apply(elements[i]);
      }
    }
    return elements;
  }
}
