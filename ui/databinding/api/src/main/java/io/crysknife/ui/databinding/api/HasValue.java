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
package io.crysknife.ui.databinding.api;

import java.util.function.Consumer;

/**
 * A UI component holding a value of type {@code T} that can be bound to a model property with
 * {@code @Bound} or {@link DataBinder#bind(HasValue, String)}, like a DOM input element.
 *
 * <p>The component reports user changes through the listeners added with
 * {@link #addValueChangeListener}; {@link #setValue} must not notify them, so that model updates do
 * not loop back. If the component also implements {@code IsElement}, it can be used as a
 * {@code @DataField} as well. Bound components get no default converter: the component's value
 * type should match the property type, or a {@link Converter} must be given.
 *
 * @param <T> the type of the value
 * @author Dmitrii Tikhomirov
 */
public interface HasValue<T> extends TakesValue<T> {

  /**
   * Shows {@code value} in the component, without notifying the value change listeners.
   */
  @Override
  void setValue(T value);

  /**
   * Adds a listener the component calls with the new value when the user changes it.
   *
   * @return a handle that removes the listener
   */
  Registration addValueChangeListener(Consumer<T> listener);

  /**
   * Removes a listener added with {@link #addValueChangeListener}.
   */
  @FunctionalInterface
  interface Registration {

    void remove();
  }
}
