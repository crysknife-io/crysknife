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

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** Generated code for nested classes and for fields hidden by a subclass compiles. */
public class NestedAndInheritedTest {

  private static String app(String fields) {
    return "package test.q;\n"
        + "import jakarta.inject.Inject;\n"
        + "import io.crysknife.annotation.Application;\n"
        + "@Application public class App {\n" + fields + "}\n";
  }

  @Test
  public void nestedTranslationBundle() {
    TemplateTestCompiler.Result result = TemplateTestCompiler.compile(Map.of(
        "App", app("  @Inject public Outer.Msgs msgs;\n"),
        "Outer", "package test.q;\n"
            + "import io.crysknife.ui.translation.client.annotation.*;\n"
            + "public class Outer {\n"
            + "  @TranslationBundle public interface Msgs {\n"
            + "    @TranslationKey(defaultValue = \"Hi {$name}\") String hi(String name);\n"
            + "  }\n"
            + "}\n"));
    assertTrue(result.toString(), result.success);
    String js = result.generatedFile("test/q/Outer_MsgsImpl.native.js");
    assertNotNull(js);
    assertTrue(js, js.contains("Outer__MsgsImpl.prototype."));
  }

  @Test
  public void nestedPageWithState() {
    TemplateTestCompiler.Result result = TemplateTestCompiler.compile(Map.of(
        "App", "package test.q;\n"
            + "import jakarta.inject.Inject;\n"
            + "import io.crysknife.annotation.Application;\n"
            + "import io.crysknife.ui.navigation.client.Navigation;\n"
            + "@Application public class App { @Inject public Navigation navigation; }\n",
        "Outer", "package test.q;\n"
            + "import jakarta.inject.Inject;\n"
            + "import jakarta.inject.Singleton;\n"
            + "import elemental2.dom.HTMLDivElement;\n"
            + "import io.crysknife.client.IsElement;\n"
            + "import io.crysknife.ui.navigation.client.annotation.*;\n"
            + "import io.crysknife.ui.templates.client.annotation.*;\n"
            + "public class Outer {\n"
            + "  @Singleton @Page(path = \"inner/{id}\")\n"
            + "  @Templated(inline = \"<div data-field='root'></div>\")\n"
            + "  public static class Inner implements IsElement<HTMLDivElement> {\n"
            + "    @Inject @DataField HTMLDivElement root;\n"
            + "    @PageState String id;\n"
            + "    @Override public HTMLDivElement getElement() { return root; }\n"
            + "  }\n"
            + "}\n"));
    assertTrue(result.toString(), result.success);
  }

  /** A subclass that declares a private field of the same name as its superclass. */
  @Test
  public void hiddenInjectedField() {
    TemplateTestCompiler.Result result = TemplateTestCompiler.compile(Map.of(
        "App", app("  @Inject public Child child;\n"),
        "Thing", "package test.q;\n"
            + "@jakarta.enterprise.context.Dependent public class Thing {}\n",
        "Parent", "package test.q;\n"
            + "import jakarta.inject.Inject;\n"
            + "public class Parent { @Inject private Thing thing; }\n",
        "Child", "package test.q;\n"
            + "import jakarta.inject.Inject;\n"
            + "@jakarta.enterprise.context.ApplicationScoped\n"
            + "public class Child extends Parent { @Inject private Thing thing; }\n"));
    assertTrue(result.toString(), result.success);
  }
}
