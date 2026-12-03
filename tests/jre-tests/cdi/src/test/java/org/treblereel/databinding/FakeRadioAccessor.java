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
import io.crysknife.ui.databinding.internal.RadioAccessor;

/**
 * Radio accessor for JRE tests: keeps listeners in memory and lets a test check a button of a group
 * the way a browser does (the others of the group are unchecked, only the checked one fires).
 */
public class FakeRadioAccessor extends RadioAccessor {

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

  public void check(HTMLInputElement button, HTMLInputElement... group) {
    for (HTMLInputElement other : group) {
      other.checked = false;
    }
    button.checked = true;
    for (EventListener listener : new ArrayList<>(listeners.getOrDefault(button, new ArrayList<>()))) {
      listener.handleEvent(null);
    }
  }
}
