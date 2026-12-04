/*
 * Copyright © 2026 Treblereel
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
package org.treblereel.databinding;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import elemental2.dom.EventListener;
import elemental2.dom.HTMLElement;
import io.crysknife.ui.databinding.internal.ElementAccessor;

/**
 * Stands in for a {@code <select multiple>} in JRE tests: the element's value is a list of strings,
 * as {@code SelectAccessor} reads it in the browser.
 */
public class FakeMultiValueAccessor implements ElementAccessor {

  private final Map<HTMLElement, List<String>> values = new HashMap<>();
  private final Map<HTMLElement, List<EventListener>> listeners = new HashMap<>();

  @Override
  public Object getValue(HTMLElement element) {
    return new ArrayList<>(values.getOrDefault(element, new ArrayList<>()));
  }

  @Override
  public void setValue(HTMLElement element, Object value) {
    List<String> selected = new ArrayList<>();
    if (value instanceof Collection) {
      for (Object item : (Collection<?>) value) {
        selected.add(String.valueOf(item));
      }
    }
    values.put(element, selected);
  }

  @Override
  public String getChangeEventType() {
    return "change";
  }

  @Override
  public void addChangeListener(HTMLElement element, EventListener listener) {
    listeners.computeIfAbsent(element, k -> new ArrayList<>()).add(listener);
  }

  @Override
  public void removeChangeListener(HTMLElement element, EventListener listener) {
    List<EventListener> list = listeners.get(element);
    if (list != null) {
      list.remove(listener);
    }
  }

  public List<String> selected(HTMLElement element) {
    return values.getOrDefault(element, new ArrayList<>());
  }

  public void select(HTMLElement element, String... selected) {
    values.put(element, new ArrayList<>(java.util.Arrays.asList(selected)));
    for (EventListener listener : new ArrayList<>(listeners.getOrDefault(element, new ArrayList<>()))) {
      listener.handleEvent(null);
    }
  }
}
