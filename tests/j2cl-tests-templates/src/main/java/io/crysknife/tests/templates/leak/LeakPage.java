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

package io.crysknife.tests.templates.leak;

import jakarta.annotation.PostConstruct;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;

import elemental2.core.JsArray;
import elemental2.dom.DomGlobal;
import elemental2.dom.HTMLDivElement;
import io.crysknife.client.BeanManager;
import io.crysknife.client.IsElement;
import io.crysknife.ui.navigation.client.annotation.Page;
import io.crysknife.ui.security.SecurityContext;
import io.crysknife.ui.security.UserImpl;
import io.crysknife.ui.templates.client.annotation.DataField;
import io.crysknife.ui.templates.client.annotation.Templated;
import jsinterop.annotations.JsFunction;
import jsinterop.annotations.JsPackage;
import jsinterop.annotations.JsType;
import jsinterop.base.Js;

/**
 * Creates templated @Dependent beans and never destroys them. The page keeps only JavaScript
 * WeakRefs to them (window.__leakRefs) and to their guarded buttons (window.__leakButtons), so a
 * test can check that both are collected.
 */
@Singleton
@Page(path = "Leak")
@Templated
public class LeakPage implements IsElement<HTMLDivElement> {

  static final int ROWS = 20;

  @Inject
  @DataField
  HTMLDivElement root;

  @Inject
  BeanManager beanManager;

  @Inject
  SecurityContext securityContext;

  @PostConstruct
  void init() {
    JsArray<WeakRef> refs = new JsArray<>();
    JsArray<WeakRef> buttons = new JsArray<>();
    for (int i = 0; i < ROWS; i++) {
      LeakRow row = beanManager.lookupBean(LeakRow.class).getInstance();
      refs.push(new WeakRef(row));
      buttons.push(new WeakRef(row.adminBtn));
    }
    Js.asPropertyMap(DomGlobal.window).set("__leakRefs", refs);
    Js.asPropertyMap(DomGlobal.window).set("__leakButtons", buttons);
    // one row stays in the page: its guard must still follow role changes
    root.appendChild(beanManager.lookupBean(LeakRow.class).getInstance().getElement());
    // lets a test change roles after collection: guards of collected rows must not fail
    Js.asPropertyMap(DomGlobal.window).set("__leakToggleRole", (Action) this::toggleRole);
  }

  private void toggleRole() {
    securityContext.setUser(securityContext.isUserInRole("admin") ? null
        : new UserImpl("alice", "admin"));
  }

  @JsType(isNative = true, name = "WeakRef", namespace = JsPackage.GLOBAL)
  static class WeakRef {
    WeakRef(Object target) {}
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
