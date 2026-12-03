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

package io.crysknife.tests.templates.trustedtypes;

import jakarta.annotation.PostConstruct;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.inject.Singleton;

import elemental2.dom.DomGlobal;
import elemental2.dom.HTMLDivElement;
import elemental2.dom.HTMLElement;
import elemental2.dom.HTMLScriptElement;
import elemental2.dom.TrustedTypePolicyFactory;
import elemental2.dom.TrustedTypePolicyOptions;
import io.crysknife.client.IsElement;
import io.crysknife.ui.common.client.SafeHtmlUtils;
import io.crysknife.ui.common.client.injectors.ScriptInjector;
import io.crysknife.ui.navigation.client.annotation.Page;
import io.crysknife.ui.templates.client.annotation.DataField;
import io.crysknife.ui.templates.client.annotation.Templated;
import jsinterop.base.Js;

/**
 * Served with {@code require-trusted-types-for 'script'; trusted-types crysknife}: the page itself
 * renders through the crysknife policy, while every attempt to push an arbitrary string into a
 * sink is recorded as a {@code data-*} attribute of the root ("blocked" or "allowed").
 */
@Singleton
@Page(path = "TrustedTypesPage")
@Templated
public class TrustedTypesPage implements IsElement<HTMLDivElement> {

  @Inject
  @DataField
  HTMLDivElement root;

  @Inject
  @DataField
  @Named("span")
  HTMLElement label;

  @PostConstruct
  void probe() {
    record("raw-inner-html", () -> {
      HTMLDivElement div = (HTMLDivElement) DomGlobal.document.createElement("div");
      div.innerHTML = "<img src=x onerror=alert(1)>";
    });
    record("second-policy", () -> {
      TrustedTypePolicyFactory factory =
          Js.uncheckedCast(Js.asPropertyMap(DomGlobal.window).get("trustedTypes"));
      TrustedTypePolicyOptions opts = TrustedTypePolicyOptions.create();
      opts.setCreateHTML((input, args) -> input);
      factory.createPolicy("crysknife", opts);
    });
    record("script-text", () -> ScriptInjector.fromString("window.__pwned = true;"));
    record("script-url-foreign", () -> SafeHtmlUtils.setScriptSrc(script(),
        "https://evil.example/x.js"));
    record("script-url-data", () -> SafeHtmlUtils.setScriptSrc(script(),
        "data:text/javascript,window.__pwned=true"));
    record("script-url-same-origin", () -> SafeHtmlUtils.setScriptSrc(script(), "/lib.js"));
  }

  private static HTMLScriptElement script() {
    return (HTMLScriptElement) DomGlobal.document.createElement("script");
  }

  private void record(String probe, Runnable action) {
    String result;
    try {
      action.run();
      result = "allowed";
    } catch (Throwable e) {
      result = "blocked";
    }
    root.setAttribute("data-" + probe, result);
  }

  @Override
  public HTMLDivElement getElement() {
    return root;
  }
}
