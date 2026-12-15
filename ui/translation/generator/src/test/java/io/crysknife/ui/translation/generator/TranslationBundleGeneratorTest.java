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

package io.crysknife.ui.translation.generator;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** Code, messages and XTB files generated for {@code @TranslationBundle} interfaces. */
public class TranslationBundleGeneratorTest {

  private static String app(String... bundles) {
    StringBuilder fields = new StringBuilder();
    for (int i = 0; i < bundles.length; i++) {
      fields.append("  @Inject public ").append(bundles[i]).append(" b").append(i).append(";\n");
    }
    return "package test.q;\n"
        + "import jakarta.inject.Inject;\n"
        + "import io.crysknife.annotation.Application;\n"
        + "@Application public class App {\n" + fields + "}\n";
  }

  private static String bundle(String pkg, String name, String methods) {
    return "package " + pkg + ";\n"
        + "import io.crysknife.ui.translation.client.annotation.*;\n"
        + "@TranslationBundle public interface " + name + " {\n" + methods + "}\n";
  }

  private static final String XTB_RU =
      "io/crysknife/ui/translation/gwt3_message_bundle_ru.xtb";

  /** A placeholder named in camel case maps to the parameter of that name. */
  @Test
  public void camelCasePlaceholder() {
    TranslationTestCompiler.Result result = TranslationTestCompiler.processWithFiles(
        Map.of("App", app("Msgs"), "Msgs", bundle("test.q", "Msgs",
            "  @TranslationKey(defaultValue = \"Hi {$userName}\") String hi(String userName);\n")),
        Map.of("test/q/Msgs_ru.properties", "hi=Привет {$userName}\n"));
    assertTrue(result.toString(), result.success);
    String js = result.generatedFile("test/q/MsgsImpl.native.js");
    assertNotNull(js);
    assertTrue(js, js.contains("{ userName: _userName }"));
    String xtb = result.generatedFile(XTB_RU);
    assertTrue(xtb, xtb.contains("Привет <ph name=\"USER_NAME\" />"));
  }

  /** A key that is no JavaScript identifier still gives a valid message variable. */
  @Test
  public void keyWithHyphen() {
    TranslationTestCompiler.Result result = TranslationTestCompiler.processWithFiles(
        Map.of("App", app("Msgs"), "Msgs", bundle("test.q", "Msgs",
            "  @TranslationKey(defaultValue = \"Delete\", key = \"btn-delete\") String del();\n")),
        Map.of("test/q/Msgs_ru.properties", "btn-delete=Удалить\n"));
    assertTrue(result.toString(), result.success);
    String js = result.generatedFile("test/q/MsgsImpl.native.js");
    Matcher var = Pattern.compile("var (MSG_\\S+) =").matcher(js);
    assertTrue(js, var.find());
    assertTrue(js, var.group(1).matches("[A-Za-z_$][A-Za-z0-9_$]*"));
    assertTrue(js, js.contains("return " + var.group(1) + ";"));
    String xtb = result.generatedFile(XTB_RU);
    assertTrue(xtb, xtb.contains(">Удалить</translation>"));
  }

  /** Two keys of one bundle that would give one message variable are reported. */
  @Test
  public void keysGivingOneVariableAreReported() {
    TranslationTestCompiler.Result result = TranslationTestCompiler.processWithFiles(
        Map.of("App", app("Msgs"), "Msgs", bundle("test.q", "Msgs",
            "  @TranslationKey(defaultValue = \"A\", key = \"btn-delete\") String a();\n"
                + "  @TranslationKey(defaultValue = \"B\", key = \"btn_delete\") String b();\n")),
        Map.of("test/q/Msgs_ru.properties", "btn_delete=Б\n"));
    assertFalse(result.toString(), result.success);
    assertTrue(result.toString(), result.failure.contains("btn-delete")
        || result.hasError("btn-delete"));
  }

  /** Bundles of one name in two packages keep their own translations. */
  @Test
  public void sameBundleNameInTwoPackages() {
    Map<String, String> files = new HashMap<>();
    files.put("test/q/Msgs_ru.properties", "hi=Привет из q\n");
    files.put("test/r/Msgs_ru.properties", "hi=Привет из r\n");
    TranslationTestCompiler.Result result = TranslationTestCompiler.processWithFiles(
        Map.of("App", app("Msgs", "test.r.Msgs"),
            "Msgs", bundle("test.q", "Msgs",
                "  @TranslationKey(defaultValue = \"Hi\") String hi();\n"),
            "test/r/Msgs", bundle("test.r", "Msgs",
                "  @TranslationKey(defaultValue = \"Hi\") String hi();\n")),
        files);
    assertTrue(result.toString(), result.success);
    String xtb = result.generatedFile(XTB_RU);
    assertTrue(xtb, xtb.contains(">Привет из q</translation>"));
    assertTrue(xtb, xtb.contains(">Привет из r</translation>"));
    String q = result.generatedFile("test/q/MsgsImpl.native.js");
    String r = result.generatedFile("test/r/MsgsImpl.native.js");
    assertFalse(q + r, msgVar(q).equals(msgVar(r)));
  }

  /** MessagesAdmin_ru.properties belongs to MessagesAdmin, not to Messages as locale Admin_ru. */
  @Test
  public void bundleWhoseNameStartsWithAnother() {
    Map<String, String> files = new HashMap<>();
    files.put("test/q/Messages_ru.properties", "hi=Привет\n");
    files.put("test/q/MessagesAdmin_ru.properties", "hi=Привет, админ\n");
    TranslationTestCompiler.Result result = TranslationTestCompiler.processWithFiles(
        Map.of("App", app("Messages", "MessagesAdmin"),
            "Messages", bundle("test.q", "Messages",
                "  @TranslationKey(defaultValue = \"Hi\") String hi();\n"),
            "MessagesAdmin", bundle("test.q", "MessagesAdmin",
                "  @TranslationKey(defaultValue = \"Hi admin\") String hi();\n")),
        files);
    assertTrue(result.toString(), result.success);
    assertNull(result.generatedFile(
        "io/crysknife/ui/translation/gwt3_message_bundle_Admin_ru.xtb"));
    String xtb = result.generatedFile(XTB_RU);
    assertEquals(xtb, 2, xtb.split("<translation ").length - 1);
  }

  private static String msgVar(String js) {
    Matcher var = Pattern.compile("var (MSG_\\S+) =").matcher(js);
    assertTrue(js, var.find());
    return var.group(1);
  }
}
