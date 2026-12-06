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

import jakarta.inject.Inject;
import jakarta.inject.Singleton;

import elemental2.dom.Element;
import elemental2.dom.Event;
import elemental2.dom.HTMLDivElement;
import io.crysknife.client.IsElement;
import io.crysknife.ui.navigation.client.annotation.Page;
import io.crysknife.ui.security.IfRole;
import io.crysknife.ui.templates.client.annotation.DataField;
import io.crysknife.ui.templates.client.annotation.EventHandler;
import io.crysknife.ui.templates.client.annotation.ForEvent;
import io.crysknife.ui.templates.client.annotation.Templated;

/** Event handlers and @IfRole on data fields that are SVG elements, not HTML elements. */
@Singleton
@Page(path = "SvgEvents")
@Templated
public class SvgEventsPage implements IsElement<HTMLDivElement> {

  @Inject
  @DataField
  HTMLDivElement root;

  @DataField
  Element icon;

  @DataField
  Element dot;

  @DataField
  @IfRole("admin")
  Element badge;

  @EventHandler("dot")
  void onDot(@ForEvent("click") Event e) {
    count("data-dot-clicks");
  }

  @EventHandler("icon")
  void onIcon(@ForEvent({"click", "mouseover"}) Event e) {
    count("data-icon-" + e.type);
  }

  private void count(String attribute) {
    String current = root.getAttribute(attribute);
    root.setAttribute(attribute, String.valueOf(current == null ? 1 : Integer.parseInt(current) + 1));
  }

  @Override
  public HTMLDivElement getElement() {
    return root;
  }
}
