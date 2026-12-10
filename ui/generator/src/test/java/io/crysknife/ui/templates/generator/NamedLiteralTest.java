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

import static org.junit.Assert.assertTrue;

/** A {@code @Named} value is a Java string literal in the generated code, whatever it holds. */
public class NamedLiteralTest {

  /** Source text of a name with a quote and a backslash: a"b\c. */
  private static final String QUOTED = "\"a\\\"b\\\\c\"";
  /** Source text of a name with a backslash followed by n: CORP\nadmins, no line break. */
  private static final String BACKSLASH_N = "\"CORP\\\\nadmins\"";

  private static final String APP = "package test.q;\n"
      + "import jakarta.inject.Inject;\n"
      + "import io.crysknife.annotation.Application;\n"
      + "@Application public class App { @Inject public Holder holder; }\n";

  private static final String THING = "package test.q;\n"
      + "public interface Thing {}\n";

  private static final String NAMED_THING = "package test.q;\n"
      + "import jakarta.enterprise.context.Dependent;\n"
      + "import jakarta.inject.Named;\n"
      + "@Dependent @Named(" + QUOTED + ") public class NamedThing implements Thing {}\n";

  private static final String OTHER_THING = "package test.q;\n"
      + "import jakarta.enterprise.context.Dependent;\n"
      + "import jakarta.inject.Named;\n"
      + "@Dependent @Named(" + BACKSLASH_N + ") public class OtherThing implements Thing {}\n";

  private static final String PING = "package test.q;\n"
      + "public class Ping {}\n";

  private static final String HOLDER = "package test.q;\n"
      + "import jakarta.enterprise.context.ApplicationScoped;\n"
      + "import jakarta.enterprise.event.Observes;\n"
      + "import jakarta.inject.Inject;\n"
      + "import jakarta.inject.Named;\n"
      + "@ApplicationScoped public class Holder {\n"
      + "  @Inject @Named(" + QUOTED + ") Thing field;\n"
      + "  @Inject @Named(" + BACKSLASH_N + ") Thing other;\n"
      + "  @Inject @Named(\"di\\\"v\") elemental2.dom.HTMLElement element;\n"
      + "  Thing fromConstructor;\n"
      + "  @Inject public Holder(@Named(" + QUOTED + ") Thing thing) { fromConstructor = thing; }\n"
      + "  public void on(@Observes @Named(" + QUOTED + ") Ping ping) {}\n"
      + "  public void onOther(@Observes @Named(" + BACKSLASH_N + ") Ping ping) {}\n"
      + "}\n";

  @Test
  public void namesWithQuotesAndBackslashesCompile() {
    TemplateTestCompiler.Result result = TemplateTestCompiler.compile(Map.of("App", APP,
        "Thing", THING, "NamedThing", NAMED_THING, "OtherThing", OTHER_THING, "Ping", PING,
        "Holder", HOLDER));
    assertTrue(result.toString(), result.success);
    String generated = result.generatedSources();
    // a backslash followed by n stays two characters, not a line break
    assertTrue(generated, generated.contains("CORP\\\\nadmins"));
    assertTrue(generated, !generated.contains("CORP\\nadmins\""));
  }
}
