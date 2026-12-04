/*
 * Copyright © 2023 Treblereel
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

package io.crysknife.ui.common.client.injectors;

import elemental2.core.Function;
import elemental2.core.JsArray;
import elemental2.core.Reflect;
import elemental2.dom.DomGlobal;
import elemental2.dom.HTMLDocument;
import elemental2.dom.HTMLElement;
import jsinterop.annotations.JsFunction;
import jsinterop.base.Js;
import jsinterop.base.JsConstructorFn;
import jsinterop.base.JsPropertyMap;

/**
 * Adds CSS to a document.
 *
 * <p>
 * {@link #fromString(String)} installs the CSS as a constructed stylesheet in
 * {@code document.adoptedStyleSheets} rather than as a {@code <style>} element, so a strict
 * {@code style-src} Content Security Policy (without {@code 'unsafe-inline'}) does not block it.
 * Adopted stylesheets come after the document's own stylesheets in the cascade, and browsers drop
 * {@code @import} rules in them. {@link #fromUrl(String)} still adds a {@code <link>} element.
 */
public class StyleInjector {

  public HTMLDocument document = DomGlobal.document;

  /** The CSS of {@link #fromString(String)}, or null for {@link #fromUrl(String)}. */
  private final String css;
  private final HTMLElement link;

  private StyleInjector(String css, HTMLElement link) {
    this.css = css;
    this.link = link;
  }

  public static StyleInjector fromString(String contents) {
    return new StyleInjector(contents, null);
  }

  public static StyleInjector fromUrl(String url) {
    return fromUrl(url, null, null);
  }

  public static StyleInjector fromUrl(String url, Callback onResolve) {
    return fromUrl(url, onResolve, null);
  }

  public static StyleInjector fromUrl(String url, Callback onResolve, Callback onReject) {
    HTMLElement link = (HTMLElement) DomGlobal.document.createElement("link");
    link.setAttribute("rel", "stylesheet");
    if (onResolve != null) {
      link.onload = (e) -> onResolve.accept(link);
    }
    if (onReject != null) {
      link.onerror =
          (e) -> {
            onReject.accept(link);
            return null;
          };
    }
    link.setAttribute("href", url);
    return new StyleInjector(null, link);
  }

  public StyleInjector setDocument(HTMLDocument document) {
    this.document = document;
    return this;
  }

  /** Adds the stylesheet after the ones added before. */
  public void inject() {
    if (css != null) {
      adopt(false);
    } else {
      document.head.appendChild(link);
    }
  }

  /** Adds the stylesheet before the ones added before (for CSS, first among the adopted sheets). */
  public void injectAtStart() {
    if (css != null) {
      adopt(true);
    } else {
      document.head.insertBefore(link, document.head.firstChild);
    }
  }

  private void adopt(boolean first) {
    // a constructed sheet can only be adopted by the document of the window that constructed it;
    // replaceSync and adoptedStyleSheets are accessed by name, as elemental2 has no binding for them
    JsConstructorFn<?> constructor =
        Js.uncheckedCast(Js.asPropertyMap(document.defaultView).get("CSSStyleSheet"));
    Object sheet = Reflect.construct(constructor, new Object[0]);
    Function replaceSync = Js.uncheckedCast(Js.asPropertyMap(sheet).get("replaceSync"));
    replaceSync.call(sheet, css);

    JsPropertyMap<Object> target = Js.asPropertyMap(document);
    JsArray<Object> adopted = Js.uncheckedCast(target.get("adoptedStyleSheets"));
    target.set("adoptedStyleSheets",
        first ? JsArray.of(sheet).concat(adopted) : adopted.concat(JsArray.of(sheet)));
  }

  @JsFunction
  @FunctionalInterface
  public interface Callback {
    void accept(HTMLElement element);
  }
}
