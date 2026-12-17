/*
 * Copyright © 2021 Treblereel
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

package io.crysknife.client;

/**
 * @author Dmitrii Tikhomirov Created by treblereel 8/4/21
 */
import elemental2.dom.HTMLElement;
import jsinterop.base.Js;

/** Interface for custom components returning a single element. */
public interface IsElement<E extends HTMLElement> {

  /**
   * @return the element of the custom component: unless the component implements this method, the
   *         root element the crysknife-ui template engine stored in its {@code __root_element__}
   *         property
   */
  default E getElement() {
    Object root = Js.asPropertyMap(this).get("__root_element__");
    if (!Js.isTruthy(root)) {
      throw new Error("Method must be implemented manually or by crysknife-ui template engine");
    }
    return Js.uncheckedCast(root);
  }
}
