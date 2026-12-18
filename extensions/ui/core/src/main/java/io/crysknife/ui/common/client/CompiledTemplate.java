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

package io.crysknife.ui.common.client;

import elemental2.dom.DomGlobal;
import elemental2.dom.Element;
import elemental2.dom.HTMLTemplateElement;

/**
 * The parsed HTML of a {@code @Templated} bean.
 *
 * <p>
 * <b>Internal API, called only by generated template factories.</b> The HTML passed to
 * {@link #compile(String)} must be a compile-time constant taken from the bean's template: it is
 * the only string the crysknife Trusted Types policy blesses. Never pass runtime data to it.
 *
 * <p>
 * The HTML is parsed once into a {@code <template>} element; each bean instance gets a copy of
 * its content, so the HTML sink is used once per template rather than once per instance.
 */
public final class CompiledTemplate {

  private final HTMLTemplateElement template;

  private CompiledTemplate(HTMLTemplateElement template) {
    this.template = template;
  }

  public static CompiledTemplate compile(String html) {
    HTMLTemplateElement template =
        (HTMLTemplateElement) DomGlobal.document.createElement("template");
    SafeHtmlUtils.setTemplateInnerHTML(template, html);
    return new CompiledTemplate(template);
  }

  /** Replaces the children of {@code target} with a fresh copy of the template content. */
  public void renderInto(Element target) {
    // same result as the former innerHTML assignment: existing children are dropped
    target.textContent = "";
    // importNode creates the copy in the page's document, so custom elements are upgraded as usual
    target.appendChild(DomGlobal.document.importNode(template.content, true));
  }
}
