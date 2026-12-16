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

/** Compile-time checks of the field an {@code @OnAttach}/{@code @OnDetach} method observes. */
public class MutationObserverGeneratorTest {

  private static final String APP = "package test.q;\n"
      + "import jakarta.inject.Inject;\n"
      + "import io.crysknife.annotation.Application;\n"
      + "@Application public class App { @Inject public Watcher watcher; }\n";

  private static String watcher(String fieldType) {
    return "package test.q;\n"
        + "import jakarta.inject.Singleton;\n"
        + "import elemental2.dom.MutationRecord;\n"
        + "import io.crysknife.ui.mutationobserver.client.OnAttach;\n"
        + "import io.crysknife.ui.mutationobserver.client.OnDetach;\n"
        + "@Singleton public class Watcher {\n"
        + "  " + fieldType + " element;\n"
        + "  @OnAttach(\"element\") public void attached(MutationRecord record) {}\n"
        + "  @OnDetach(\"element\") public void detached(MutationRecord record) {}\n"
        + "}\n";
  }

  private static TemplateTestCompiler.Result compile(String fieldType) {
    return TemplateTestCompiler.compile(Map.of("App", APP, "Watcher", watcher(fieldType)));
  }

  @Test
  public void htmlElementFieldIsAccepted() {
    TemplateTestCompiler.Result result = compile("elemental2.dom.HTMLElement");
    assertTrue(result.toString(), result.success);
  }

  @Test
  public void htmlElementSubtypeFieldIsAccepted() {
    TemplateTestCompiler.Result result = compile("elemental2.dom.HTMLDivElement");
    assertTrue(result.toString(), result.success);
  }

  @Test
  public void fieldOfAnotherTypeIsReported() {
    TemplateTestCompiler.Result result = compile("String");
    assertFalse(result.toString(), result.success);
    assertTrue(result.toString(), result.failure.contains("subtype of HTMLElement")
        || result.hasError("subtype of HTMLElement"));
  }

  /** Protected @OnAttach/@OnDetach methods of a bean from a jar dependency are wired too. */
  @Test
  public void observersOfLibraryBeanAreWired() {
    String watcher = watcher("elemental2.dom.HTMLElement")
        .replace("@OnAttach(\"element\") public", "@OnAttach(\"element\") protected")
        .replace("@OnDetach(\"element\") public", "@OnDetach(\"element\") protected");
    TemplateTestCompiler.Result result = TemplateTestCompiler.compileWithLibrary(
        Map.of("App", APP), Map.of("Watcher", watcher));
    assertTrue(result.toString(), result.success);
    assertTrue(result.toString(), result.generatedSources().contains("addOnAttachListener"));
    assertTrue(result.toString(), result.generatedSources().contains("addOnDetachListener"));
  }
}
