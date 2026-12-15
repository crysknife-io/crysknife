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
package io.crysknife.tests.gwt2.client.binding;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import elemental2.dom.DomGlobal;
import elemental2.dom.HTMLButtonElement;
import elemental2.dom.HTMLDivElement;
import elemental2.dom.HTMLElement;
import io.crysknife.client.IsElement;
import io.crysknife.ui.databinding.api.HasValue;
import jsinterop.base.Js;

/**
 * A typed {@link HasValue} component: a "+" button increments the value, a span shows it.
 */
public class StepperComponent implements HasValue<Integer>, IsElement<HTMLDivElement> {

  private final HTMLDivElement root = Js.uncheckedCast(DomGlobal.document.createElement("div"));
  private final HTMLElement label = Js.uncheckedCast(DomGlobal.document.createElement("span"));
  private final List<Consumer<Integer>> listeners = new ArrayList<>();
  private int value;

  public StepperComponent() {
    HTMLButtonElement increment = Js.uncheckedCast(DomGlobal.document.createElement("button"));
    increment.id = "stepper-inc";
    increment.textContent = "+";
    increment.addEventListener("click", e -> {
      value++;
      render();
      for (Consumer<Integer> listener : new ArrayList<>(listeners)) {
        listener.accept(value);
      }
    });
    label.id = "stepper-value";
    root.appendChild(increment);
    root.appendChild(label);
    render();
  }

  @Override
  public Integer getValue() {
    return value;
  }

  @Override
  public void setValue(Integer value) {
    this.value = value == null ? 0 : value;
    render();
  }

  @Override
  public Registration addValueChangeListener(Consumer<Integer> listener) {
    listeners.add(listener);
    return () -> listeners.remove(listener);
  }

  private void render() {
    label.textContent = String.valueOf(value);
  }

  @Override
  public HTMLDivElement getElement() {
    return root;
  }
}
