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
 * The navigation generator on GWT2: it is not skipped, and a private lifecycle method of a page
 * is called through the page's JSNI accessor.
 */
public class Gwt2NavigationGenerationTest {

  private static final String APP = "package test.q;\n"
      + "import jakarta.inject.Inject;\n"
      + "import io.crysknife.annotation.Application;\n"
      + "import io.crysknife.ui.navigation.client.Navigation;\n"
      + "@Application public class App { @Inject public Navigation navigation; }\n";

  private static final String ITEM = "package test.q;\n"
      + "import jakarta.inject.Inject;\n"
      + "import jakarta.inject.Singleton;\n"
      + "import elemental2.dom.HTMLDivElement;\n"
      + "import io.crysknife.client.IsElement;\n"
      + "import io.crysknife.ui.navigation.client.annotation.*;\n"
      + "import io.crysknife.ui.navigation.client.internal.NavigationControl;\n"
      + "import io.crysknife.ui.templates.client.annotation.*;\n"
      + "@Singleton @Page(path = \"items/{id}\")\n"
      + "@Templated(inline = \"<div data-field='root'></div>\")\n"
      + "public class Item implements IsElement<HTMLDivElement> {\n"
      + "  @Inject @DataField HTMLDivElement root;\n"
      + "  @PageState String id;\n"
      + "  @PageShowing private void showing() {}\n"
      + "  @PageHiding private void hiding(NavigationControl c) { c.proceed(); }\n"
      + "  @Override public HTMLDivElement getElement() { return root; }\n"
      + "}\n";

  private static TemplateTestCompiler.Result gwt2() {
    return TemplateTestCompiler.processForPlatform(Map.of("App", APP, "Item", ITEM), "gwt2");
  }

  @Test
  public void gwt2IsSelected() {
    TemplateTestCompiler.Result result = gwt2();
    assertTrue(result.notes.toString(), result.hasNote("GWT2 generation mode"));
  }

  @Test
  public void navigationGeneratorIsNotSkipped() {
    TemplateTestCompiler.Result result = gwt2();
    assertFalse(result.notes.toString(), result.hasNote("NavigationGenerator does not support"));
  }

  @Test
  public void graphIsGenerated() {
    String generated = gwt2().generatedSources();
    assertTrue(generated, generated.contains("class GeneratedNavigationGraph"));
    assertTrue(generated, generated.contains("\"Item\""));
  }

  @Test
  public void privateLifecycleMethodUsesJsniAccessor() {
    TemplateTestCompiler.Result result = gwt2();
    String generated = result.generatedSources();
    assertTrue(result.toString(), result.success);
    assertTrue(generated, generated.contains("Item_JsniAccess.call_showing_"));
    assertFalse(generated, generated.contains("instance.showing("));
    // the accessor is declared, with the JSNI reference to the private method
    assertTrue(generated, generated.contains("@test.q.Item::showing()()"));
  }

  @Test
  public void privateLifecycleMethodWithArgumentsUsesJsniAccessor() {
    String generated = gwt2().generatedSources();
    assertTrue(generated, generated.contains("Item_JsniAccess.call_hiding_"));
    assertFalse(generated, generated.contains("instance.hiding("));
    assertTrue(generated, generated.contains(
        "@test.q.Item::hiding(Lio/crysknife/ui/navigation/client/internal/NavigationControl;)(p0)"));
  }
}
