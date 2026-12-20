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

package io.crysknife.tests.library.lib;

import java.util.List;

import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.inject.Singleton;

import elemental2.dom.DomGlobal;
import elemental2.dom.HTMLButtonElement;
import elemental2.dom.HTMLDivElement;
import elemental2.dom.HTMLInputElement;
import elemental2.dom.HTMLUListElement;
import elemental2.dom.MouseEvent;
import io.crysknife.client.IsElement;
import io.crysknife.tests.library.shared.Greeting;
import io.crysknife.tests.library.shared.GreetingApi;
import io.crysknife.ui.navigation.client.DefaultPage;
import io.crysknife.ui.navigation.client.annotation.Page;
import io.crysknife.ui.navigation.client.annotation.PageShown;
import io.crysknife.ui.templates.client.annotation.DataField;
import io.crysknife.ui.templates.client.annotation.EventHandler;
import io.crysknife.ui.templates.client.annotation.ForEvent;
import io.crysknife.ui.templates.client.annotation.Templated;
import org.treblereel.gwt.rest.client.Caller;
import org.treblereel.gwt.rest.client.ResponseCallback;
import org.treblereel.gwt.rest.client.RestResponse;

/**
 * A page of the library; the application only names the package. Its
 * caller is an injection point like any other: the application's pass writes
 * {@code GreetingApi_RestCaller} and gives it the library's {@code RestConfig}.
 */
@Singleton
@Page(role = DefaultPage.class)
@Templated("GreetingsPage.html")
public class GreetingsPage implements IsElement<HTMLDivElement> {

  @Inject
  @DataField
  HTMLDivElement root;

  @Inject
  @DataField
  HTMLUListElement list;

  @Inject
  @DataField
  HTMLInputElement text;

  @Inject
  @DataField
  HTMLButtonElement add;

  @Inject
  @DataField
  HTMLDivElement status;

  @Inject
  Greeter greeter;

  @Inject
  @Named(GreetingsRest.NAME)
  Caller<GreetingApi> greetings;

  @PageShown
  void load() {
    greetings.onError(this::fail).call((ResponseCallback<List<Greeting>>) this::render).list();
  }

  @EventHandler("add")
  void onAdd(@ForEvent("click") MouseEvent event) {
    greetings.onError(this::fail).call((ResponseCallback<Greeting>) added -> {
      text.value = "";
      load();
    }).add(new Greeting(text.value, "library"));
  }

  private void render(List<Greeting> greetings) {
    list.textContent = "";
    for (Greeting greeting : greetings) {
      elemental2.dom.Element item = DomGlobal.document.createElement("li");
      item.textContent = greeter.format(greeting);
      list.appendChild(item);
    }
    status.textContent = greetings.size() + " greetings";
  }

  private void fail(RestResponse response, Throwable error) {
    status.textContent = "Request failed: "
        + (error != null ? error.getMessage() : "HTTP " + response.getStatusCode());
  }

  @Override
  public HTMLDivElement getElement() {
    return root;
  }
}
