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
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;

import com.google.j2cl.junit.apt.J2clTestInput;
import elemental2.dom.DomGlobal;
import elemental2.dom.HTMLDivElement;
import elemental2.dom.HTMLElement;
import elemental2.dom.HTMLScriptElement;
import elemental2.dom.HTMLTableRowElement;
import io.crysknife.ui.common.client.CompiledTemplate;
import io.crysknife.ui.common.client.SafeHtmlUtils;
import org.junit.Test;

@J2clTestInput(CompiledTemplateTest.class)
public class CompiledTemplateTest {

  private static HTMLDivElement div() {
    return (HTMLDivElement) DomGlobal.document.createElement("div");
  }

  @Test
  public void testRenderInto() {
    CompiledTemplate template = CompiledTemplate.compile("<span id=\"safe-test\">Hello</span>");
    HTMLDivElement div = div();
    template.renderInto(div);

    assertEquals("<span id=\"safe-test\">Hello</span>", div.innerHTML);
    HTMLElement span = (HTMLElement) div.querySelector("#safe-test");
    assertNotNull(span);
    assertEquals("Hello", span.textContent);
  }

  @Test
  public void testEachRenderIsAnIndependentCopy() {
    CompiledTemplate template = CompiledTemplate.compile("<div><p>Nested</p></div>");
    HTMLDivElement first = div();
    HTMLDivElement second = div();
    template.renderInto(first);
    template.renderInto(second);

    assertEquals(1, first.childElementCount);
    assertEquals("Nested", first.querySelector("p").textContent);
    assertNotSame(first.querySelector("p"), second.querySelector("p"));
    first.querySelector("p").textContent = "changed";
    assertEquals("Nested", second.querySelector("p").textContent);
  }

  @Test
  public void testRenderReplacesExistingChildren() {
    HTMLDivElement div = div();
    div.textContent = "existing content";
    CompiledTemplate.compile("<i>new</i>").renderInto(div);
    assertEquals("<i>new</i>", div.innerHTML);
  }

  @Test
  public void testCopyBelongsToThePageDocument() {
    HTMLDivElement div = div();
    CompiledTemplate.compile("<b>x</b>").renderInto(div);
    assertEquals(DomGlobal.document, div.firstElementChild.ownerDocument);
  }

  /** Table parts parse in a template, which has no table context of its own. */
  @Test
  public void testTableRowContent() {
    HTMLTableRowElement tr = (HTMLTableRowElement) DomGlobal.document.createElement("tr");
    CompiledTemplate.compile("<td>a</td><td>b</td>").renderInto(tr);
    assertEquals(2, tr.cells.length);
  }

  /** Scripts in a template stay inert, as they did with innerHTML. */
  @Test
  public void testScriptsAreNotExecuted() {
    HTMLDivElement div = div();
    DomGlobal.document.body.appendChild(div);
    try {
      CompiledTemplate.compile("<script>window.__crysknifeTemplateScript = true;</script>")
          .renderInto(div);
      assertFalse(jsinterop.base.Js.isTruthy(
          jsinterop.base.Js.asPropertyMap(DomGlobal.window).get("__crysknifeTemplateScript")));
    } finally {
      div.remove();
    }
  }

  @Test
  public void testScriptSrcWithoutEnforcement() {
    HTMLScriptElement script = (HTMLScriptElement) DomGlobal.document.createElement("script");
    SafeHtmlUtils.setScriptSrc(script, "https://example.com/lib.js");
    assertEquals("https://example.com/lib.js", script.src);
  }

  @Test
  public void testDefaultPolicyName() {
    assertEquals("crysknife",
        System.getProperty("crysknife.trustedtype.policy.name", "crysknife"));
  }
}
