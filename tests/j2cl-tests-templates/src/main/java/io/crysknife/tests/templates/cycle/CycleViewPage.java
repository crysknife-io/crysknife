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

import elemental2.dom.HTMLDivElement;
import elemental2.dom.HTMLPreElement;
import io.crysknife.client.IsElement;
import io.crysknife.ui.navigation.client.annotation.Page;
import io.crysknife.ui.templates.client.annotation.DataField;
import io.crysknife.ui.templates.client.annotation.Templated;

/**
 * Hosts {@link CycleView}, a templated bean that is a circular dependency. The checks are written
 * as "name=value" lines; the view itself is attached to the page.
 */
@Singleton
@Page(path = "CycleViewPage")
@Templated(inline = """
    <div data-field="root" id="cycle-view-page"><div data-field="host" id="cycle-view-host"></div>\
    <pre data-field="result" id="cycle-view-result"></pre></div>
    """)
public class CycleViewPage implements IsElement<HTMLDivElement> {

  @Inject
  @DataField
  HTMLDivElement root;

  @Inject
  @DataField
  HTMLDivElement host;

  @Inject
  @DataField
  HTMLPreElement result;

  @Inject
  CycleViewPresenter presenter;

  @Inject
  CycleView view;

  private final StringBuilder lines = new StringBuilder();

  @Override
  public HTMLDivElement getElement() {
    return root;
  }

  @PostConstruct
  void init() {
    HTMLDivElement element = presenter.view().getElement();
    put("element", element == null ? "null" : element.id);
    put("sameElement", element == view.getElement());
    put("label", view.labelText());
    // the proxy's fields are the bean's fields
    put("labelField", view.label == null ? "null" : view.label.textContent);
    put("injectedField", presenter.beanManager != null);
    presenter.note = "written";
    put("writtenField", presenter.note());
    put("cycle", view.presenter() == presenter && presenter.view() == view);
    put("fieldInjected", presenter.fieldInjected());
    if (element != null) {
      host.appendChild(element);
    }
    result.textContent = lines.toString();
  }

  private void put(String name, Object value) {
    lines.append(name).append('=').append(value).append('\n');
  }
}
