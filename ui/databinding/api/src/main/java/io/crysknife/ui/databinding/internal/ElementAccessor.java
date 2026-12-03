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

import elemental2.dom.EventListener;
import elemental2.dom.HTMLElement;

/**
 * Strategy for reading and writing values to elemental2 DOM elements. Implementations are selected
 * at compile time based on the element field type.
 *
 * @author Dmitrii Tikhomirov
 */
public interface ElementAccessor {

  Object getValue(HTMLElement element);

  void setValue(HTMLElement element, Object value);

  /**
   * Returns the DOM event type to listen for value changes (e.g. {@code "input"}, {@code "change"}),
   * or {@code null} for one-way (model → UI) binding only.
   */
  String getChangeEventType();

  /**
   * Whether the element reports user input, i.e. the binding is two-way. One-way elements (labels)
   * are never read into the model.
   */
  default boolean readsUserInput() {
    return getChangeEventType() != null;
  }

  /**
   * Whether the element currently holds a value for its property. An unchecked radio button does
   * not: it is skipped when the UI is copied into the model.
   */
  default boolean hasValue(HTMLElement element) {
    return true;
  }

  /**
   * Subscribes {@code listener} to the element's value-change event. Does nothing for one-way
   * accessors.
   */
  default void addChangeListener(HTMLElement element, EventListener listener) {
    String eventType = getChangeEventType();
    if (eventType != null) {
      element.addEventListener(eventType, listener);
    }
  }

  /**
   * Removes a listener previously added with {@link #addChangeListener}.
   */
  default void removeChangeListener(HTMLElement element, EventListener listener) {
    String eventType = getChangeEventType();
    if (eventType != null) {
      element.removeEventListener(eventType, listener);
    }
  }
}
