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

import java.util.List;

/**
 * A component that shows the items of a bound list property ({@code ListComponent},
 * {@code ComponentList}). The binding agent calls {@link #setItems} with the current list after
 * every change; {@code null} while the property or a bean on its path is {@code null}.
 *
 * @author Dmitrii Tikhomirov
 */
public interface ListTarget<M> {

  void setItems(List<M> items);

  /** Called when the list property is unbound; the target releases what it holds for the items. */
  default void unbound() {
  }
}
