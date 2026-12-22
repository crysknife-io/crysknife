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
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.google.j2cl.junit.apt.J2clTestInput;
import elemental2.dom.DomGlobal;
import elemental2.dom.Element;
import elemental2.dom.HTMLElement;
import jsinterop.base.Js;
import org.junit.Before;
import org.junit.Test;

@J2clTestInput(TemplatedComponentTest.class)
public class TemplatedComponentTest {

  @Before
  public void setup() {
    App app = new App();
    new AppBootstrap(app).initialize();
  }

  @Test
  public void testTemplatedComponentRendered() {
    HTMLElement element = (HTMLElement) DomGlobal.document.querySelector("[data-field='content']");
    assertNotNull(element);
  }

  @Test
  public void testStyledComponentRendered() {
    HTMLElement element = (HTMLElement) DomGlobal.document.querySelector(".styled-component");
    assertNotNull(element);
  }

  @Test
  public void testStyleInjected() {
    String css = StyleInjectorTest.adoptedCss(DomGlobal.document);
    assertTrue("template CSS must be an adopted stylesheet: " + css,
        css.contains(".styled-component"));
  }

  /** Template CSS is installed in the crysknife.components cascade layer. */
  @Test
  public void testStyleIsInComponentsLayer() {
    String css = StyleInjectorTest.adoptedCss(DomGlobal.document);
    assertTrue(css, css.contains("@layer crysknife.components"));
  }

  /**
   * The {@code @namespace} rule of the template CSS still applies to the rules in the layer: inside
   * the layer block the browser would drop it, and the {@code svg|a} rule with it.
   */
  @Test
  public void testNamespacedRuleApplies() {
    Element rect = DomGlobal.document.querySelector(".namespaced-link");
    assertNotNull(rect);
    Window window = Js.uncheckedCast(DomGlobal.window);
    assertEquals("rgb(0, 128, 0)", window.getComputedStyle(rect).getPropertyValue("fill"));
  }

  /**
   * A page rule outside layers overrides the component's rule of the same specificity, although
   * adopted stylesheets come after the page's own in the cascade.
   */
  @Test
  public void testPageCssOverridesComponentCss() {
    HTMLElement element = (HTMLElement) DomGlobal.document.querySelector(".styled-component");
    Window window = Js.uncheckedCast(DomGlobal.window);
    assertEquals("4px", window.getComputedStyle(element).borderTopLeftRadius);

    Element style = DomGlobal.document.createElement("style");
    style.textContent = ".styled-component { border-radius: 9px; }";
    DomGlobal.document.head.appendChild(style);
    try {
      assertEquals("9px", window.getComputedStyle(element).borderTopLeftRadius);
    } finally {
      style.remove();
    }
  }
}
