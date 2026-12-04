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
import java.util.List;
import java.util.function.Consumer;

import elemental2.dom.HTMLDivElement;
import io.crysknife.client.IsElement;
import io.crysknife.ui.databinding.api.HasValue;

/**
 * A typed {@link HasValue} component that is also an {@link IsElement}, for JRE tests.
 */
public class CounterComponent implements HasValue<Integer>, IsElement<HTMLDivElement> {

  private final HTMLDivElement root = new HTMLDivElement();
  private final List<Consumer<Integer>> listeners = new ArrayList<>();
  private Integer value;

  @Override
  public Integer getValue() {
    return value;
  }

  @Override
  public void setValue(Integer value) {
    this.value = value;
  }

  @Override
  public Registration addValueChangeListener(Consumer<Integer> listener) {
    listeners.add(listener);
    return () -> listeners.remove(listener);
  }

  public void change(Integer newValue) {
    value = newValue;
    for (Consumer<Integer> listener : new ArrayList<>(listeners)) {
      listener.accept(newValue);
    }
  }

  @Override
  public HTMLDivElement getElement() {
    return root;
  }
}
