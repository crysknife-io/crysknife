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
package io.crysknife.tests.navigation;

import jakarta.annotation.PostConstruct;
import jakarta.inject.Inject;

import elemental2.dom.DomGlobal;
import elemental2.dom.HTMLElement;
import io.crysknife.annotation.Application;
import io.crysknife.client.internal.collections.Multimap;
import io.crysknife.ui.navigation.client.Navigation;
import io.crysknife.ui.navigation.client.TransitionTo;
import io.crysknife.ui.security.SecurityContext;
import io.crysknife.ui.security.UserImpl;
import jsinterop.annotations.JsFunction;
import jsinterop.base.Js;
import org.treblereel.j2cl.processors.annotations.GWT3EntryPoint;

@Application
public class App {

  @Inject
  private Navigation navigation;

  @Inject
  private SecurityContext securityContext;

  @Inject
  private TransitionTo<PageB> toPageB;

  @Inject
  private NavigationEventLogger navigationEventLogger;

  @JsFunction
  interface SignIn {
    void as(String role);
  }

  @JsFunction
  interface Command {
    void run(String argument);
  }

  @JsFunction
  interface GoToItem {
    void go(String id, String note);
  }

  @GWT3EntryPoint
  public void onModuleLoad() {
    new AppBootstrap(this).initialize();
  }

  @PostConstruct
  public void init() {
    HTMLElement container =
        (HTMLElement) DomGlobal.document.getElementById("navigation-container");
    navigation.setNavigationContainer(container);

    HTMLElement reinitBtn = (HTMLElement) DomGlobal.document.getElementById("reinit-nav-btn");
    if (reinitBtn != null) {
      reinitBtn.addEventListener("click", evt -> navigation.setNavigationContainer(container));
    }
    // lets a test sign in with a role, or sign out with null
    Js.asPropertyMap(DomGlobal.window).set("__signIn", (SignIn) role -> securityContext
        .setUser(role == null ? null : new UserImpl("alice", role)));
    // sets what FirstFilter does with the Filtered page
    Js.asPropertyMap(DomGlobal.window).set("__filterMode", (Command) mode -> FirstFilter.mode = mode);
    // goes to the page with the given name
    Js.asPropertyMap(DomGlobal.window).set("__goTo", (Command) name -> navigation.goTo(name));
    // opens PageB in place of the current history entry
    Js.asPropertyMap(DomGlobal.window).set("__replaceWithB", (Command) ignored -> toPageB.replace());
    // lets a test open the item page with a path parameter and, if not null, a query parameter
    Js.asPropertyMap(DomGlobal.window).set("__goToItem", (GoToItem) (id, note) -> {
      Multimap<String, String> state = new Multimap<>();
      state.put("id", id);
      if (note != null) {
        state.put("note", note);
      }
      navigation.goTo(ItemDetailPage.class, state);
    });
  }
}
