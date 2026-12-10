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
import elemental2.dom.HTMLInputElement;
import jsinterop.base.Js;

/**
 * Accessor for an {@code <input type="radio">} with a {@code value} attribute. Each radio button of
 * a group is bound to the same property: a button is checked when the property's widget value
 * equals its {@code value}, and checking it sets the property to that value.
 *
 * @author Dmitrii Tikhomirov
 */
public class RadioAccessor implements ElementAccessor {

  public static final RadioAccessor INSTANCE = new RadioAccessor();

  /**
   * Returns the button's value if it is checked. A radio button fires {@code change} only when it
   * becomes checked, so an unchecked button is never read after user input; it returns
   * {@code null} for other callers.
   */
  @Override
  public Object getValue(HTMLElement element) {
    HTMLInputElement input = Js.uncheckedCast(element);
    return input.checked ? input.value : null;
  }

  @Override
  public void setValue(HTMLElement element, Object value) {
    HTMLInputElement input = Js.uncheckedCast(element);
    input.checked = value != null && String.valueOf(value).equals(input.value);
  }

  @Override
  public boolean hasValue(HTMLElement element) {
    return Js.<HTMLInputElement>uncheckedCast(element).checked;
  }

  @Override
  public String getChangeEventType() {
    return "change";
  }
}
