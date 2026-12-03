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

import io.crysknife.ui.databinding.api.HasValue;

/**
 * A plain {@link HasValue} component for JRE tests: {@link #type} simulates user input.
 */
public class TextComponent implements HasValue<String> {

  private final List<Consumer<String>> listeners = new ArrayList<>();
  private String value;

  @Override
  public String getValue() {
    return value;
  }

  @Override
  public void setValue(String value) {
    this.value = value;
  }

  @Override
  public Registration addValueChangeListener(Consumer<String> listener) {
    listeners.add(listener);
    return () -> listeners.remove(listener);
  }

  public int listenerCount() {
    return listeners.size();
  }

  public void type(String text) {
    value = text;
    for (Consumer<String> listener : new ArrayList<>(listeners)) {
      listener.accept(text);
    }
  }
}
