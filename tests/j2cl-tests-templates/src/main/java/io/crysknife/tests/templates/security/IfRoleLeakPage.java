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

package io.crysknife.tests.templates.security;

import jakarta.annotation.PostConstruct;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;

import elemental2.dom.HTMLButtonElement;
import elemental2.dom.HTMLDivElement;
import io.crysknife.client.BeanManager;
import io.crysknife.client.IsElement;
import io.crysknife.ui.navigation.client.annotation.Page;
import io.crysknife.ui.security.SecurityContext;
import io.crysknife.ui.security.UserImpl;
import io.crysknife.ui.templates.client.annotation.DataField;
import io.crysknife.ui.templates.client.annotation.Templated;

/** A destroyed row with an @IfRole field must stop following role changes. */
@Singleton
@Page(path = "IfRoleLeak")
@Templated
public class IfRoleLeakPage implements IsElement<HTMLDivElement> {

  @Inject
  @DataField
  HTMLDivElement root;

  @Inject
  BeanManager beanManager;

  @Inject
  SecurityContext securityContext;

  @PostConstruct
  void init() {
    GuardedRow row = beanManager.lookupBean(GuardedRow.class).getInstance();
    HTMLButtonElement button = row.adminBtn;
    String before = button.style.display;
    beanManager.destroyBean(row);
    securityContext.setUser(new UserImpl("alice", "admin"));
    root.setAttribute("data-before", before);
    root.setAttribute("data-after-destroy", button.style.display);
    securityContext.setUser(null);
  }

  @Override
  public HTMLDivElement getElement() {
    return root;
  }
}
