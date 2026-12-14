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
import io.crysknife.ui.navigation.client.annotation.Page;
import io.crysknife.ui.templates.client.annotation.DataField;
import io.crysknife.ui.templates.client.annotation.EventHandler;
import io.crysknife.ui.templates.client.annotation.ForEvent;
import io.crysknife.ui.templates.client.annotation.Templated;

/** A page that is itself a circular dependency, with an explicit root field. */
@Singleton
@CircularDependency
@Page(path = "CycleRootPage")
@Templated(inline = """
    <div data-field="root" id="cycle-root-page"><span data-field="label" id="cycle-root-label">\
    </span><button data-field="save" id="cycle-root-save">save</button></div>
    """)
public class CycleRootPage implements IsElement<HTMLDivElement> {

  private final CycleRootService service;

  @Inject
  @DataField
  HTMLDivElement root;

  @Inject
  @DataField
  HTMLSpanElement label;

  @Inject
  @DataField
  HTMLButtonElement save;

  @Inject
  public CycleRootPage(CycleRootService service) {
    this.service = service;
  }

  @Override
  public HTMLDivElement getElement() {
    return root;
  }

  @PostConstruct
  void init() {
    label.textContent = "init " + service.page().equals(this);
  }

  @EventHandler("save")
  public void onSave(@ForEvent("click") Event e) {
    label.textContent = service.save();
  }
}
