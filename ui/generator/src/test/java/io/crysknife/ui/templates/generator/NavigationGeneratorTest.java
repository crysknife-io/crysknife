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

/** Compile-time checks of the {@code @Page} paths the navigation graph is built from. */
public class NavigationGeneratorTest {

  private static final String APP = "package test.q;\n"
      + "import jakarta.inject.Inject;\n"
      + "import io.crysknife.annotation.Application;\n"
      + "import io.crysknife.ui.navigation.client.Navigation;\n"
      + "@Application public class App { @Inject public Navigation navigation; }\n";

  private static String page(String name, String path) {
    return "package test.q;\n"
        + "import jakarta.inject.Inject;\n"
        + "import jakarta.inject.Singleton;\n"
        + "import elemental2.dom.HTMLDivElement;\n"
        + "import io.crysknife.client.IsElement;\n"
        + "import io.crysknife.ui.navigation.client.annotation.Page;\n"
        + "import io.crysknife.ui.templates.client.annotation.*;\n"
        + "@Singleton @Page(path = \"" + path + "\")\n"
        + "@Templated(inline = \"<div data-field='root'></div>\")\n"
        + "public class " + name + " implements IsElement<HTMLDivElement> {\n"
        + "  @Inject @DataField HTMLDivElement root;\n"
        + "  @Override public HTMLDivElement getElement() { return root; }\n"
        + "}\n";
  }

  private static TemplateTestCompiler.Result compile(String firstPath, String secondPath) {
    return TemplateTestCompiler.process(Map.of("App", APP, "First", page("First", firstPath),
        "Second", page("Second", secondPath)));
  }

  /** Two pages whose paths differ only in parameter names or a leading slash are reported. */
  @Test
  public void samePathIsReported() {
    TemplateTestCompiler.Result result = compile("items/{id}", "/items/{key}");
    assertFalse(result.toString(), result.success);
    assertTrue(result.toString(), result.failure.contains("same path")
        || result.hasError("same path"));
  }

  @Test
  public void differentPathsAreAccepted() {
    TemplateTestCompiler.Result result = compile("items/{id}", "items/new");
    assertTrue(result.toString(), result.success);
  }

  /** A page source with the given modifiers and members, in package test.q. */
  private static String page(String modifiers, String name, String path, String members) {
    return "package test.q;\n"
        + "import jakarta.inject.Inject;\n"
        + "import jakarta.inject.Singleton;\n"
        + "import elemental2.dom.HTMLDivElement;\n"
        + "import io.crysknife.client.IsElement;\n"
        + "import io.crysknife.ui.navigation.client.HistoryToken;\n"
        + "import io.crysknife.ui.navigation.client.annotation.*;\n"
        + "import io.crysknife.ui.navigation.client.internal.NavigationControl;\n"
        + "import io.crysknife.ui.templates.client.annotation.*;\n"
        + "@Singleton @Page(path = \"" + path + "\")\n"
        + "@Templated(inline = \"<div data-field='root'></div>\")\n"
        + modifiers + " class " + name + " implements IsElement<HTMLDivElement> {\n"
        + "  @Inject @DataField HTMLDivElement root;\n"
        + members
        + "  @Override public HTMLDivElement getElement() { return root; }\n"
        + "}\n";
  }

  /**
   * Lifecycle methods of any visibility and @PageState fields compile, and those that are not
   * private are used directly: the page node lives in the package of the page.
   */
  @Test
  public void lifecycleMethodsOfAnyVisibilityCompile() {
    TemplateTestCompiler.Result result = TemplateTestCompiler.compile(Map.of("App", APP,
        "First", page("public", "First", "first/{id}",
            "  @PageState int count;\n"
                + "  @PageState(\"q\") java.util.List<Integer> ids;\n"
                + "  @PageShowing void showing(NavigationControl c, HistoryToken t) { c.proceed(); }\n"
                + "  @PageShown protected void shown() {}\n"
                + "  @PageUpdate public void updated(HistoryToken t) {}\n"
                + "  @PageHiding private void hiding(NavigationControl c) { c.proceed(); }\n"
                + "  @PageHidden private void hidden() {}\n"),
        "Second", page("public", "Second", "second", "")));
    assertTrue(result.toString(), result.success);
    String generated = result.generatedSources();
    assertTrue(generated, generated.contains("instance.count = "));
    assertTrue(generated, generated.contains("instance.showing(control, state);"));
    assertFalse(generated, generated.contains("objectProperty(\"m_showing"));
  }

  /** A path is a Java string literal in the generated code, whatever characters it holds. */
  @Test
  public void pathWithQuoteAndBackslashCompiles() {
    TemplateTestCompiler.Result result = TemplateTestCompiler.compile(Map.of("App", APP,
        "First", page("public", "First", "a\\\"b\\\\c", ""),
        "Second", page("public", "Second", "second", "")));
    assertTrue(result.toString(), result.success);
  }
}
