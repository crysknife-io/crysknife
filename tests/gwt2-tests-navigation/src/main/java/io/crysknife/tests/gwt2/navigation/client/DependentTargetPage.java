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
package io.crysknife.tests.gwt2.navigation.client;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;

import elemental2.dom.HTMLDivElement;
import io.crysknife.client.IsElement;
import io.crysknife.ui.navigation.client.annotation.Page;
import io.crysknife.ui.navigation.client.annotation.PageShown;
import io.crysknife.ui.templates.client.annotation.DataField;
import io.crysknife.ui.templates.client.annotation.Templated;

/** A @Dependent page that logs each instance it creates, shows and destroys. */
@Dependent
@Page(path = "DependentTarget")
@Templated(inline = "<div data-field=\"root\" id=\"dependent-target-page\">Dependent target</div>")
public class DependentTargetPage implements IsElement<HTMLDivElement> {

  private static int instances;

  @Inject
  @DataField
  HTMLDivElement root;

  private int id;

  @PostConstruct
  void init() {
    id = ++instances;
    NavigationTestLogger.log("[DependentTarget] created #" + id);
  }

  @PageShown
  void shown() {
    NavigationTestLogger.log("[DependentTarget] shown #" + id);
  }

  @PreDestroy
  void destroy() {
    NavigationTestLogger.log("[DependentTarget] destroyed #" + id);
  }

  @Override
  public HTMLDivElement getElement() {
    return root;
  }
}
