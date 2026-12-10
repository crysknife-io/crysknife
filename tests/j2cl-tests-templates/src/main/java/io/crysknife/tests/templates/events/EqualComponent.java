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

package io.crysknife.tests.templates.events;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;

import elemental2.dom.HTMLButtonElement;
import elemental2.dom.HTMLDivElement;
import elemental2.dom.MouseEvent;
import io.crysknife.client.IsElement;
import io.crysknife.tests.templates.TestLogger;
import io.crysknife.ui.templates.client.annotation.DataField;
import io.crysknife.ui.templates.client.annotation.EventHandler;
import io.crysknife.ui.templates.client.annotation.ForEvent;
import io.crysknife.ui.templates.client.annotation.Templated;

/** All instances are equal(): handler bookkeeping must not mix them up. */
@Dependent
@Templated
public class EqualComponent implements IsElement<HTMLDivElement> {

  @Inject
  @DataField
  HTMLDivElement root;

  @Inject
  @DataField
  HTMLButtonElement btn;

  String name;

  @Override
  public HTMLDivElement getElement() {
    return root;
  }

  @EventHandler("btn")
  void onClick(@ForEvent("click") MouseEvent e) {
    TestLogger.log("[EqualComponent] click:" + name);
  }

  @Override
  public boolean equals(Object o) {
    return o instanceof EqualComponent;
  }

  @Override
  public int hashCode() {
    return 1;
  }
}
