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

package io.crysknife.tests.commons;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.google.j2cl.junit.apt.J2clTestInput;
import elemental2.dom.DomGlobal;
import elemental2.core.JsArray;
import elemental2.dom.CSSStyleSheet;
import elemental2.dom.Document;
import elemental2.dom.HTMLDivElement;
import elemental2.dom.HTMLDocument;
import elemental2.dom.HTMLElement;
import elemental2.dom.HTMLIFrameElement;
import jsinterop.base.Js;
import org.junit.Test;
import io.crysknife.ui.common.client.injectors.StyleInjector;

@J2clTestInput(StyleInjectorTest.class)
public class StyleInjectorTest {

  @Test
  public void testStyleInjection() {
    String css = ".ck-test-text { font-weight: bold; }";

    StyleInjector.fromString(css).inject();

    HTMLDivElement testElement = (HTMLDivElement) DomGlobal.document.createElement("div");
    testElement.id = "ckTestElement";
    testElement.className = "ck-test-text";
    testElement.textContent = "Hello, world!";
    DomGlobal.document.body.append(testElement);

    HTMLDivElement tested = (HTMLDivElement) DomGlobal.document.getElementById("ckTestElement");
    assertEquals("ck-test-text", tested.className);

    Window window = Js.uncheckedCast(DomGlobal.window);
    assertEquals("700", window.getComputedStyle(tested).fontWeight);
  }

  @Test
  public void testStyleInjectionAtStart() {
    String css = ".ck-test-bg { background-color: yellow; }";

    StyleInjector.fromString(css).injectAtStart();

    HTMLDivElement testElement = (HTMLDivElement) DomGlobal.document.createElement("div");
    testElement.id = "ckTestBgElement";
    testElement.className = "ck-test-bg";
    testElement.textContent = "Background test";
    DomGlobal.document.body.append(testElement);

    HTMLDivElement tested = (HTMLDivElement) DomGlobal.document.getElementById("ckTestBgElement");

    Window window = Js.uncheckedCast(DomGlobal.window);
    assertEquals("rgb(255, 255, 0)", window.getComputedStyle(tested).backgroundColor);
  }

  @Test
  public void testStyleInjectionFromUrl() {
    StyleInjector.fromUrl("test-style.css").inject();

    boolean found = false;
    for (int i = 0; i < DomGlobal.document.head.childNodes.length; i++) {
      if ("LINK".equals(DomGlobal.document.head.childNodes.getAt(i).nodeName)) {
        HTMLElement link = (HTMLElement) DomGlobal.document.head.childNodes.getAt(i);
        if ("test-style.css".equals(link.getAttribute("href"))) {
          assertEquals("stylesheet", link.getAttribute("rel"));
          found = true;
          break;
        }
      }
    }
    assertTrue(found);
  }

  /** The CSS of the adopted (constructed) stylesheets of a document, in order. */
  static String adoptedCss(Document document) {
    JsArray<CSSStyleSheet> sheets =
        Js.uncheckedCast(Js.asPropertyMap(document).get("adoptedStyleSheets"));
    StringBuilder css = new StringBuilder();
    for (int i = 0; i < sheets.length; i++) {
      CSSStyleSheet sheet = sheets.getAt(i);
      for (int j = 0; j < sheet.cssRules.length; j++) {
        css.append(sheet.cssRules.item(j).cssText).append('\n');
      }
    }
    return css.toString();
  }

  private static boolean headHasStyleWith(Document document, String text) {
    for (int i = 0; i < document.head.childNodes.length; i++) {
      if ("STYLE".equals(document.head.childNodes.getAt(i).nodeName)) {
        String content = document.head.childNodes.getAt(i).textContent;
        if (content != null && content.contains(text)) {
          return true;
        }
      }
    }
    return false;
  }

  /**
   * fromString installs a constructed stylesheet, which a strict style-src CSP does not block,
   * instead of a {@code <style>} element.
   */
  @Test
  public void testFromStringAdoptsStylesheet() {
    StyleInjector.fromString(".ck-adopted { font-weight: bold; }").inject();

    assertTrue(adoptedCss(DomGlobal.document), adoptedCss(DomGlobal.document).contains(".ck-adopted"));
    assertFalse("no <style> element", headHasStyleWith(DomGlobal.document, ".ck-adopted"));
  }

  /** injectAtStart puts the sheet first among the adopted sheets, inject appends it. */
  @Test
  public void testInjectAtStartGoesFirst() {
    StyleInjector.fromString(".ck-order-last { color: red; }").inject();
    StyleInjector.fromString(".ck-order-first { color: blue; }").injectAtStart();

    String css = adoptedCss(DomGlobal.document);
    assertTrue(css, css.indexOf(".ck-order-first") < css.indexOf(".ck-order-last"));
    assertTrue(css, css.startsWith(".ck-order-first"));
  }

  /** A constructed stylesheet belongs to one document; setDocument must build it in the target. */
  @Test
  public void testInjectIntoAnotherDocument() {
    HTMLIFrameElement frame = (HTMLIFrameElement) DomGlobal.document.createElement("iframe");
    DomGlobal.document.body.appendChild(frame);
    try {
      HTMLDocument frameDocument = Js.uncheckedCast(frame.contentDocument);
      StyleInjector.fromString(".ck-frame { font-weight: bold; }").setDocument(frameDocument)
          .inject();

      // an element of another window fails a checked cast to this window's HTMLDivElement
      HTMLDivElement div = Js.uncheckedCast(frameDocument.createElement("div"));
      div.className = "ck-frame";
      frameDocument.body.appendChild(div);
      Window frameWindow = Js.uncheckedCast(frame.contentWindow);
      assertEquals("700", frameWindow.getComputedStyle(div).fontWeight);
      assertFalse(adoptedCss(DomGlobal.document).contains(".ck-frame"));
    } finally {
      frame.remove();
    }
  }
}
