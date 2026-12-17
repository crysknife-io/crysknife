/*
 * Copyright © 2020 Treblereel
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
package io.crysknife.tests.gwt2.client;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import elemental2.dom.HTMLButtonElement;
import elemental2.dom.HTMLDivElement;
import elemental2.dom.HTMLElement;
import elemental2.dom.HTMLInputElement;
import elemental2.dom.MouseEvent;
import io.crysknife.client.IsElement;
import io.crysknife.tests.gwt2.client.Beans.Counted;
import io.crysknife.ui.security.IfRole;
import io.crysknife.ui.templates.client.annotation.DataField;
import io.crysknife.ui.templates.client.annotation.EventHandler;
import io.crysknife.ui.templates.client.annotation.ForEvent;
import io.crysknife.ui.templates.client.annotation.Templated;

/** {@code @Templated} beans of the template scenarios, ported from j2cl-tests-templates. */
public class TemplateBeans {

  /** A template file with a stylesheet; the root comes from the IsElement default. */
  @Dependent
  @Templated(value = "FileTemplate.html", stylesheet = "FileTemplate.css")
  public static class FromFile implements IsElement<HTMLElement> {
    @DataField
    HTMLElement text;
  }

  @Dependent
  @Templated(inline = "<div><input data-field='input'><i data-field='unused'>u</i></div>")
  public static class PrivateFields implements IsElement<HTMLDivElement> {
    @DataField
    private HTMLInputElement input;

    /** Never read from Java; the role guard reads it through its accessor. */
    @IfRole("admin")
    @DataField
    private HTMLElement unused;

    HTMLInputElement input() {
      return input;
    }
  }

  @Dependent
  @Templated(inline = "<div><div data-field='label'>template</div></div>")
  public static class InjectedField implements IsElement<HTMLDivElement> {
    @Inject
    @Named("span")
    @DataField
    HTMLElement label;
  }

  /** Declares a data field and a private handler that a templated subclass gets. */
  public abstract static class TemplateBase implements IsElement<HTMLDivElement> {
    @DataField
    protected HTMLElement title;

    @DataField
    protected HTMLButtonElement baseButton;

    int baseClicks;

    @EventHandler("baseButton")
    private void onBaseClick(@ForEvent("click") MouseEvent e) {
      baseClicks++;
    }
  }

  @Dependent
  @Templated(inline = "<div><h1 data-field='title'>t</h1><button data-field='baseButton'>b</button>"
      + "<button data-field='button'>x</button></div>")
  public static class Handlers extends TemplateBase {
    @DataField
    private HTMLButtonElement button;

    int clicks;
    int rootClicks;

    HTMLButtonElement button() {
      return button;
    }

    @EventHandler("button")
    private void onClick(@ForEvent("click") MouseEvent e) {
      clicks++;
    }

    @EventHandler
    private void onRootClick(@ForEvent("click") MouseEvent e) {
      rootClicks++;
    }
  }

  @Dependent
  @Templated(inline = "<span>child</span>")
  public static class Child implements IsElement<HTMLElement> {
  }

  @Dependent
  @Templated(inline = "<div><div data-field='child'>placeholder</div></div>")
  public static class Parent implements IsElement<HTMLDivElement> {
    @Inject
    @DataField
    Child child;

    int childClicks;

    @EventHandler("child")
    void onChildClick(@ForEvent("click") MouseEvent e) {
      childClicks++;
    }
  }

  /** Has a lazily injected field, so on GWT2 it is reached through a JS Proxy. */
  @ApplicationScoped
  @Templated(inline = "<div><b data-field='bold'>b</b></div>")
  public static class Proxied implements IsElement<HTMLDivElement> {
    @Inject
    private Counted counted;

    @DataField
    private HTMLElement bold;

    HTMLElement bold() {
      return bold;
    }

    Counted counted() {
      return counted;
    }
  }

  @Dependent
  @Templated(inline = "<div><span data-field='hello' data-i18n-key='TestMessages.templateHello'>"
      + "x</span></div>")
  public static class Translated implements IsElement<HTMLDivElement> {
    @DataField
    HTMLElement hello;
  }

  /** An elemento component, not a crysknife IsElement. */
  @Dependent
  public static class ElementoLabel implements org.jboss.elemento.IsElement<HTMLElement> {
    private final HTMLElement bold =
        (HTMLElement) elemental2.dom.DomGlobal.document.createElement("b");

    @Override
    public HTMLElement element() {
      return bold;
    }
  }

  @Dependent
  @Templated(inline = "<div><i data-field='label'>placeholder</i></div>")
  public static class WithElemento implements IsElement<HTMLDivElement> {
    @Inject
    @DataField
    ElementoLabel label;
  }

  @Dependent
  @Templated(inline = "<div><p data-field='admin'>admin only</p></div>")
  public static class Guarded implements IsElement<HTMLDivElement> {
    @IfRole("admin")
    @DataField
    HTMLElement admin;
  }
}
