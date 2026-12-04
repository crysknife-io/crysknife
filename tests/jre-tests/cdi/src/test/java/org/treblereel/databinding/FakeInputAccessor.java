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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import elemental2.dom.EventListener;
import elemental2.dom.HTMLElement;
import elemental2.dom.HTMLInputElement;
import io.crysknife.ui.databinding.internal.InputTextAccessor;

/**
 * Input accessor for JRE tests: keeps DOM listeners in memory instead of calling the native
 * {@code addEventListener}, and lets a test simulate user input.
 */
public class FakeInputAccessor extends InputTextAccessor {

  private final Map<HTMLElement, List<EventListener>> listeners = new HashMap<>();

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

  public int listenerCount(HTMLElement element) {
    List<EventListener> list = listeners.get(element);
    return list == null ? 0 : list.size();
  }

  public void type(HTMLInputElement element, String text) {
    element.value = text;
    List<EventListener> list = listeners.get(element);
    if (list != null) {
      for (EventListener listener : new ArrayList<>(list)) {
        listener.handleEvent(null);
      }
    }
  }
}
