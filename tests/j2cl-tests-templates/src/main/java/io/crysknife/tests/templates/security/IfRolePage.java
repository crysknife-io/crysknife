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

import elemental2.dom.DomGlobal;
import elemental2.dom.HTMLDivElement;
import io.crysknife.client.IsElement;
import io.crysknife.ui.navigation.client.annotation.Page;
import io.crysknife.ui.security.IfRole;
import io.crysknife.ui.security.SecurityContext;
import io.crysknife.ui.security.UserImpl;
import io.crysknife.ui.templates.client.annotation.DataField;
import io.crysknife.ui.templates.client.annotation.Templated;
import jsinterop.annotations.JsFunction;
import jsinterop.base.Js;

@Singleton
@Page(path = "IfRolePage")
@Templated
public class IfRolePage implements IsElement<HTMLDivElement> {

  @Inject
  @DataField
  HTMLDivElement root;

  /** @IfRole on a component (IsElement) data field, not an HTMLElement. */
  @Inject
  @DataField
  @IfRole("admin")
  GuardedChild guardedChild;

  /** Has an inline display of its own, which showing it again must restore. */
  @DataField
  @IfRole("admin")
  HTMLDivElement flexBox;

  @Inject
  SecurityContext securityContext;

  @PostConstruct
  void init() {
    Js.asPropertyMap(DomGlobal.window).set("__ifRoleToggle", (Action) () -> securityContext
        .setUser(securityContext.isUserInRole("admin") ? null : new UserImpl("alice", "admin")));
  }

  @JsFunction
  interface Action {
    void run();
  }

  @Override
  public HTMLDivElement getElement() {
    return root;
  }
}
