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

/**
 * Interface implemented by generated proxy subclasses of {@code @Bindable} model classes. The proxy
 * delegates all getter/setter calls to an internal target and notifies the {@link BindingAgent} on
 * property changes.
 *
 * @param <T> the model type
 * @author Dmitrii Tikhomirov
 */
public interface BindableProxy<T> {

  void setTarget(T target);

  T unwrap();

  /** Adds a listener notified of every property change this proxy publishes. */
  void addPropertyListener(PropertyListener listener);

  void removePropertyListener(PropertyListener listener);

  /** The number of listeners currently added; used to check that bindings leave none behind. */
  int propertyListenerCount();

  Object getPropertyValue(String propertyName);

  void setPropertyValue(String propertyName, Object value);

  /**
   * Returns the declared type of a property (primitive types as their primitive class literal),
   * resolving dot-notation paths through nested {@code @Bindable} types, or {@code null} if unknown.
   */
  default Class<?> getPropertyType(String propertyPath) {
    return null;
  }

  /**
   * Returns a default converter that needs compile-time knowledge of the property type (enums),
   * resolving dot-notation paths, or {@code null}. Other default converters are chosen from
   * {@link #getPropertyType(String)}.
   */
  default io.crysknife.ui.databinding.api.Converter<?, ?> getDefaultConverter(
      String propertyPath) {
    return null;
  }
}
