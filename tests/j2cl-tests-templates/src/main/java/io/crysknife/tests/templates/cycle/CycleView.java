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
package io.crysknife.tests.templates.cycle;

import jakarta.annotation.PostConstruct;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;

import elemental2.dom.Event;
import elemental2.dom.HTMLButtonElement;
import elemental2.dom.HTMLDivElement;
import elemental2.dom.HTMLSpanElement;
import io.crysknife.annotation.CircularDependency;
import io.crysknife.client.IsElement;
import io.crysknife.ui.templates.client.annotation.DataField;
import io.crysknife.ui.templates.client.annotation.EventHandler;
import io.crysknife.ui.templates.client.annotation.ForEvent;
import io.crysknife.ui.templates.client.annotation.Templated;

/** A templated bean in a cycle with {@link CycleViewPresenter}, using the default getElement(). */
@Singleton
@CircularDependency
@Templated(inline = """
    <div id="cycle-view"><span data-field="label" id="cycle-view-label"></span>\
    <button data-field="save" id="cycle-view-save">save</button></div>
    """)
public class CycleView implements IsElement<HTMLDivElement> {

  private final CycleViewPresenter presenter;

  @Inject
  @DataField
  HTMLSpanElement label;

  @Inject
  @DataField
  HTMLButtonElement save;

  @Inject
  public CycleView(CycleViewPresenter presenter) {
    this.presenter = presenter;
  }

  @PostConstruct
  void init() {
    label.textContent = "init";
  }

  public CycleViewPresenter presenter() {
    return presenter;
  }

  public String labelText() {
    return label.textContent;
  }

  public void setLabel(String text) {
    label.textContent = text;
  }

  @EventHandler("save")
  public void onSave(@ForEvent("click") Event e) {
    label.textContent = presenter.save();
  }
}
