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

import elemental2.dom.HTMLElement;
import io.crysknife.ui.databinding.api.ListComponent;

/**
 * ListComponent for JRE tests: records rendered items instead of creating DOM nodes.
 */
public class RecordingListComponent extends ListComponent<String> {

  public List<String> items;
  public int renders;

  public RecordingListComponent() {
    super(new HTMLElement(), "li", (item, el) -> {
    });
  }

  @Override
  public void setItems(List<String> items) {
    this.items = items == null ? null : new ArrayList<>(items);
    renders++;
  }
}
