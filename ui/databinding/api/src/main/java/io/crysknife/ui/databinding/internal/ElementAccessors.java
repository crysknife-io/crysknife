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

import elemental2.dom.HTMLElement;

/**
 * Selects the appropriate {@link ElementAccessor} for a given DOM element at runtime, based on its
 * tag name and attributes.
 *
 * @author Dmitrii Tikhomirov
 */
public final class ElementAccessors {

  private ElementAccessors() {
  }

  /**
   * Returns an accessor that updates the model on {@code change} (when the user commits the value,
   * e.g. on blur) instead of on every keystroke ({@code input}). Other event types are kept.
   */
  public static ElementAccessor updateOnChange(ElementAccessor accessor) {
    if (!"input".equals(accessor.getChangeEventType())) {
      return accessor;
    }
    return new ElementAccessor() {
      @Override
      public Object getValue(HTMLElement element) {
        return accessor.getValue(element);
      }

      @Override
      public void setValue(HTMLElement element, Object value) {
        accessor.setValue(element, value);
      }

      @Override
      public boolean hasValue(HTMLElement element) {
        return accessor.hasValue(element);
      }

      @Override
      public String getChangeEventType() {
        return "change";
      }
    };
  }

  public static ElementAccessor forElement(HTMLElement element) {
    String tagName = element.tagName == null ? "" : element.tagName.toUpperCase();
    switch (tagName) {
      case "INPUT":
        String type = element.getAttribute("type");
        if ("radio".equalsIgnoreCase(type) && element.hasAttribute("value")) {
          return RadioAccessor.INSTANCE;
        }
        if ("checkbox".equalsIgnoreCase(type) || "radio".equalsIgnoreCase(type)) {
          return CheckboxAccessor.INSTANCE;
        }
        return InputTextAccessor.INSTANCE;
      case "SELECT":
        return SelectAccessor.INSTANCE;
      case "TEXTAREA":
        return TextAreaAccessor.INSTANCE;
      default:
        return TextContentAccessor.INSTANCE;
    }
  }
}
