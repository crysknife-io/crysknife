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

package io.crysknife.tests.library.app;

import java.util.List;

import jakarta.annotation.PostConstruct;
import jakarta.inject.Inject;

import elemental2.dom.DomGlobal;
import elemental2.dom.HTMLElement;
import io.crysknife.annotation.Application;
import io.crysknife.tests.library.shared.Greeting;
import io.crysknife.tests.library.shared.GreetingApi;
import io.crysknife.ui.navigation.client.Navigation;
import org.treblereel.gwt.rest.client.Caller;
import org.treblereel.gwt.rest.client.ResponseCallback;
import org.treblereel.j2cl.processors.annotations.GWT3EntryPoint;

/**
 * The application: it names the package of the library, whose page, beans and REST callers its pass
 * wires. Its own {@code Caller<GreetingApi>} shares the generated caller with the library's page,
 * but has the default {@code RestConfig}, without the library's header: the server refuses its
 * {@code POST}.
 */
@Application(packages = {"io.crysknife.tests.library"})
public class App {

  @Inject
  private Navigation navigation;

  @Inject
  private Caller<GreetingApi> greetings;

  @GWT3EntryPoint
  public void onModuleLoad() {
    new AppBootstrap(this).initialize();
  }

  @PostConstruct
  public void init() {
    navigation.setNavigationContainer((HTMLElement) DomGlobal.document.getElementById("content"));

    HTMLElement count = (HTMLElement) DomGlobal.document.getElementById("app-count");
    DomGlobal.document.getElementById("app-list").addEventListener("click", event -> greetings
        .call((ResponseCallback<List<Greeting>>) loaded -> count.textContent =
            String.valueOf(loaded.size()))
        .list());

    HTMLElement added = (HTMLElement) DomGlobal.document.getElementById("app-added");
    DomGlobal.document.getElementById("app-add").addEventListener("click", event -> greetings
        .onError((response, error) -> added.textContent =
            "refused:" + (response != null ? response.getStatusCode() : -1))
        .call((ResponseCallback<Greeting>) greeting -> added.textContent = "added")
        .add(new Greeting("from the application", "app")));
  }
}
