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
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import elemental2.dom.HTMLElement;
import elemental2.dom.HTMLOptionElement;
import elemental2.dom.HTMLSelectElement;
import jsinterop.base.Js;

/**
 * Accessor for {@link HTMLSelectElement}. A single-choice select has the value of the selected
 * option. A {@code <select multiple>} has the values of all selected options as a {@code List} of
 * strings, and selects the options whose value is one of the elements of a collection.
 *
 * @author Dmitrii Tikhomirov
 */
public class SelectAccessor implements ElementAccessor {

  public static final SelectAccessor INSTANCE = new SelectAccessor();

  @Override
  public Object getValue(HTMLElement element) {
    HTMLSelectElement select = Js.uncheckedCast(element);
    if (!select.multiple) {
      return select.value;
    }
    List<String> values = new ArrayList<>();
    for (int i = 0; i < select.options.length; i++) {
      HTMLOptionElement option = select.options.item(i);
      if (option.selected) {
        values.add(option.value);
      }
    }
    return values;
  }

  @Override
  public void setValue(HTMLElement element, Object value) {
    HTMLSelectElement select = Js.uncheckedCast(element);
    if (!select.multiple) {
      select.value = value == null ? "" : value.toString();
      return;
    }
    Set<String> selected = new HashSet<>();
    if (value instanceof Collection) {
      for (Object item : (Collection<?>) value) {
        selected.add(String.valueOf(item));
      }
    } else if (value != null) {
      selected.add(value.toString());
    }
    for (int i = 0; i < select.options.length; i++) {
      HTMLOptionElement option = select.options.item(i);
      option.selected = selected.contains(option.value);
    }
  }

  @Override
  public String getChangeEventType() {
    return "change";
  }
}
