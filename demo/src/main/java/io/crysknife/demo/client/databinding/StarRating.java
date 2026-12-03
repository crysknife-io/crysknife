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
package io.crysknife.demo.client.databinding;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import elemental2.dom.DomGlobal;
import elemental2.dom.HTMLElement;
import io.crysknife.client.IsElement;
import io.crysknife.ui.databinding.api.HasValue;
import jsinterop.base.Js;

/**
 * A custom component bound like an input: it implements {@link HasValue}, so it can be a
 * {@code @Bound} field. Clicking a star sets the rating and notifies the binder.
 */
public class StarRating implements HasValue<Integer>, IsElement<HTMLElement> {

  private static final int MAX = 5;

  private final HTMLElement root = Js.uncheckedCast(DomGlobal.document.createElement("span"));
  private final List<HTMLElement> stars = new ArrayList<>();
  private final List<Consumer<Integer>> listeners = new ArrayList<>();
  private int value;

  public StarRating() {
    root.className = "demo-stars";
    for (int i = 1; i <= MAX; i++) {
      int rating = i;
      HTMLElement star = Js.uncheckedCast(DomGlobal.document.createElement("span"));
      star.style.setProperty("cursor", "pointer");
      star.style.setProperty("font-size", "1.5em");
      star.title = rating + " / " + MAX;
      star.addEventListener("click", e -> onUserInput(rating == value ? 0 : rating));
      stars.add(star);
      root.appendChild(star);
    }
    render();
  }

  private void onUserInput(int rating) {
    value = rating;
    render();
    for (Consumer<Integer> listener : new ArrayList<>(listeners)) {
      listener.accept(value);
    }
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
    for (int i = 0; i < stars.size(); i++) {
      stars.get(i).textContent = i < value ? "★" : "☆";
    }
  }

  @Override
  public HTMLElement getElement() {
    return root;
  }
}
