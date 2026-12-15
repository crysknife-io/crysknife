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
import jakarta.inject.Inject;
import jakarta.inject.Singleton;

import elemental2.dom.DomGlobal;
import elemental2.dom.HTMLDivElement;
import io.crysknife.client.IsElement;
import io.crysknife.client.internal.collections.Multimap;
import io.crysknife.ui.navigation.client.HistoryToken;
import io.crysknife.ui.navigation.client.Navigation;
import io.crysknife.ui.navigation.client.annotation.Page;
import io.crysknife.ui.navigation.client.annotation.PageHiding;
import io.crysknife.ui.navigation.client.annotation.PageShowing;
import io.crysknife.ui.navigation.client.annotation.PageShown;
import io.crysknife.ui.navigation.client.annotation.PageState;
import io.crysknife.ui.navigation.client.annotation.PageUpdate;
import io.crysknife.ui.navigation.client.internal.NavigationControl;
import io.crysknife.ui.templates.client.annotation.DataField;
import io.crysknife.ui.templates.client.annotation.Templated;
import jsinterop.annotations.JsFunction;
import jsinterop.base.Js;

/** Lifecycle methods with the optional HistoryToken and NavigationControl parameters. */
@Singleton
@Page(path = "Lifecycle")
@Templated("LifecyclePage.html")
public class LifecyclePage implements IsElement<HTMLDivElement> {

  @Inject
  @DataField
  HTMLDivElement root;

  @Inject
  Navigation navigation;

  private NavigationControl held;

  private boolean holdHiding;

  /** Raised to at least 1 by @PageShowing; @PageShown must see the raised value. */
  @PageState("n")
  int n;

  @PostConstruct
  void init() {
    Js.asPropertyMap(DomGlobal.window).set("__updateState", (Update) x -> {
      Multimap<String, String> state = new Multimap<>();
      state.put("x", x);
      navigation.updateState(state);
    });
    Js.asPropertyMap(DomGlobal.window).set("__proceed", (Proceed) () -> held.proceed());
    // the next @PageHiding waits for __proceed()
    Js.asPropertyMap(DomGlobal.window).set("__holdHiding", (Proceed) () -> holdHiding = true);
    // the held @PageHiding redirects to PageA instead
    Js.asPropertyMap(DomGlobal.window).set("__redirectHeld", (Proceed) () -> held.redirect(PageA.class));
  }

  /**
   * With x=hold the page is shown only once a test calls __proceed(). Private: the graph calls it
   * through the platform's private method access (JSNI accessor on GWT2).
   */
  @PageShowing
  private void showing(NavigationControl control, HistoryToken token) {
    NavigationTestLogger.log("[Lifecycle] showing " + token.getState().get("x"));
    if (n < 1) {
      n = 1;
    }
    if (token.getState().get("x").contains("hold")) {
      held = control;
    } else {
      control.proceed();
    }
  }

  @PageShown
  void shown(HistoryToken token) {
    NavigationTestLogger.log("[Lifecycle] shown " + token.getState().get("x") + " n=" + n);
  }

  @PageUpdate
  void updated(HistoryToken token) {
    NavigationTestLogger.log("[Lifecycle] updated " + token.getState().get("x"));
  }

  @PageHiding
  void hiding(NavigationControl control) {
    NavigationTestLogger.log("[Lifecycle] hiding");
    if (holdHiding) {
      holdHiding = false;
      held = control;
    } else {
      control.proceed();
    }
  }

  @JsFunction
  interface Update {
    void to(String x);
  }

  @JsFunction
  interface Proceed {
    void run();
  }

  @Override
  public HTMLDivElement getElement() {
    return root;
  }
}
