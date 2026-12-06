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
}
