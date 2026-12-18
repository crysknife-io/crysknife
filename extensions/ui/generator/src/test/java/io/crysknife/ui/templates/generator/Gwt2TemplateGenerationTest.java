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

package io.crysknife.ui.templates.generator;

import java.util.Map;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * The template generator on GWT2: data fields are read and written through the JSNI accessors of
 * the type that declares them, never through J2CL mangled names and {@code Reflect}.
 */
public class Gwt2TemplateGenerationTest {

  private static final String APP = "package test.q;\n"
      + "import jakarta.inject.Inject;\n"
      + "import io.crysknife.annotation.Application;\n"
      + "@Application public class App { @Inject public Page page; }\n";

  private static final String IMPORTS = "package test.q;\n"
      + "import jakarta.inject.Inject;\n"
      + "import jakarta.inject.Singleton;\n"
      + "import elemental2.dom.*;\n"
      + "import io.crysknife.client.IsElement;\n"
      + "import io.crysknife.ui.templates.client.annotation.*;\n";

  /** A page with an inline template and the IsElement default as its root. */
  private static String page(String html, String members) {
    return page("", html, members);
  }

  private static String page(String extendsClause, String html, String members) {
    return IMPORTS + "@Singleton @Templated(inline = \"" + html.replace("\"", "\\\"") + "\")\n"
        + "public class Page " + extendsClause + "implements IsElement<HTMLDivElement> {\n"
        + members + "\n}\n";
  }

  private static TemplateTestCompiler.Result gwt2(Map<String, String> sources) {
    return TemplateTestCompiler.processForPlatform(sources, "gwt2");
  }

  @Test
  public void dataFieldUsesJsniAccessors() {
    String generated = gwt2(Map.of("App", APP, "Page", page(
        "<div><span data-field='label'>x</span></div>",
        "@DataField private HTMLElement label;"))).generatedSources();
    assertTrue(generated, generated.contains("Page_JsniAccess.get_label(instance)"));
    assertTrue(generated, generated.contains("Page_JsniAccess.set_label(instance, _targets[0])"));
    assertFalse(generated, generated.contains("objectProperty"));
    assertFalse(generated, generated.contains("io.crysknife.client.Reflect"));
  }

  @Test
  public void eventHandlerOnDataFieldUsesJsniGetter() {
    String generated = gwt2(Map.of("App", APP, "Page", page(
        "<div><button data-field='button'>x</button></div>",
        "@DataField private HTMLButtonElement button;\n"
            + "@EventHandler(\"button\") private void click(@ForEvent(\"click\") MouseEvent e) {}")))
        .generatedSources();
    assertTrue(generated, generated.contains(
        "new EventHandlerHolder(\"click\", ((elemental2.dom.Element) test.q.Page_JsniAccess.get_button(instance))"));
    assertFalse(generated, generated.contains("objectProperty"));
  }

  @Test
  public void superclassDataFieldUsesDeclaringAccessor() {
    String base = IMPORTS + "public abstract class Base {\n"
        + "  @DataField protected HTMLElement inherited;\n}\n";
    String generated = gwt2(Map.of("App", APP, "Base", base, "Page", page("extends Base ",
        "<div><b data-field='inherited'>x</b></div>", ""))).generatedSources();
    assertTrue(generated, generated.contains("Base_JsniAccess.get_inherited(instance)"));
    assertFalse(generated, generated.contains("Page_JsniAccess.get_inherited"));
  }

  @Test
  public void templateGeneratorIsNotSkippedOnGwt2() {
    TemplateTestCompiler.Result result = gwt2(Map.of("App", APP, "Page", page(
        "<div><span data-field='label'>x</span></div>",
        "@DataField private HTMLElement label;")));
    assertFalse(result.notes.toString(), result.hasNote("TemplateGenerator does not support"));
    assertFalse(result.toString(), result.hasWarning("TemplateGenerator does not support"));
  }

  @Test
  public void j2clDataFieldSourceIsUnchanged() {
    String generated = TemplateTestCompiler.compile(Map.of("App", APP, "Page", page(
        "<div><span data-field='label'>x</span></div>",
        "@DataField private HTMLElement label;"))).generatedSources();
    assertTrue(generated, generated.contains(
        "Js.asPropertyMap(instance).set(Reflect.objectProperty(\"f_label__test_q_Page_\", instance), _targets[0]);"));
  }
}
