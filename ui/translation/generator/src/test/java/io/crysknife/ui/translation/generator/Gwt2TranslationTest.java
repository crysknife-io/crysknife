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

import java.io.IOException;
import java.io.StringReader;
import java.util.List;
import java.util.Map;
import java.util.Properties;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** On GWT2 a bundle is implemented on top of a generated GWT {@code Messages} interface. */
public class Gwt2TranslationTest {

  private static final List<String> GWT2 = List.of("-Acrysknife.platform=gwt2");

  private static final String APP = "package test.q;\n"
      + "@io.crysknife.annotation.Application public class App {\n"
      + "  @jakarta.inject.Inject public Msgs msgs;\n"
      + "}\n";

  private static final String MSGS = "package test.q;\n"
      + "import io.crysknife.ui.translation.client.annotation.*;\n"
      + "@TranslationBundle public interface Msgs {\n"
      + "  @TranslationKey(defaultValue = \"Hi {$userName}\") String hi(String userName);\n"
      + "  @TranslationKey(key = \"bye\", defaultValue = \"Bye\") String farewell();\n"
      + "}\n";

  private static TranslationTestCompiler.Result compile(String ru) {
    return TranslationTestCompiler.processWithOptions(Map.of("App", APP, "Msgs", MSGS),
        Map.of("test/q/Msgs_ru.properties", ru), GWT2);
  }

  private static TranslationTestCompiler.Result compile() {
    TranslationTestCompiler.Result result = compile("hi=Привет {$userName}\nbye=Пока\n");
    assertTrue(result.toString(), result.success);
    return result;
  }

  @Test
  public void gwt2ImplDelegatesToGwtMessages() {
    String impl = compile().generatedFile("test/q/MsgsImpl.java");
    assertNotNull(impl);
    assertTrue(impl, impl.contains("GWT.create(test.q.Msgs_GwtMessages.class)"));
    assertTrue(impl, impl.contains("return this.messages.hi(userName);"));
    assertTrue(impl, impl.contains("return this.messages.farewell();"));
  }

  @Test
  public void gwt2MessagesInterface() {
    String messages = compile().generatedFile("test/q/Msgs_GwtMessages.java");
    assertNotNull(messages);
    assertTrue(messages, messages.contains("extends com.google.gwt.i18n.client.Messages"));
    assertTrue(messages, messages.contains("@Key(\"hi\")"));
    assertTrue(messages, messages.contains("@DefaultMessage(\"Hi {0}\")"));
    assertTrue(messages, messages.contains("@Key(\"bye\")"));
    assertTrue(messages, messages.contains("String farewell();"));
  }

  @Test
  public void gwt2LocaleProperties() throws IOException {
    String file = compile().generatedFile("test/q/Msgs_GwtMessages_ru.properties");
    assertNotNull(file);
    Properties ru = new Properties();
    ru.load(new StringReader(file));
    assertEquals("Привет {0}", ru.getProperty("hi"));
    assertEquals("Пока", ru.getProperty("bye"));
  }

  /** A translation may leave out a placeholder; GWT rejects that unless the argument is optional. */
  @Test
  public void parametersAreOptional() {
    String messages = compile().generatedFile("test/q/Msgs_GwtMessages.java");
    assertTrue(messages, messages.contains("String hi(@Optional String userName);"));
  }

  /**
   * The implementation's field must not be hidden by a parameter of the same name. The test
   * compiler runs -proc:only, which does not attribute method bodies, so this checks the text.
   */
  @Test
  public void parameterNamedMessages() {
    String msgs = "package test.q;\n"
        + "import io.crysknife.ui.translation.client.annotation.*;\n"
        + "@TranslationBundle public interface Msgs {\n"
        + "  @TranslationKey(defaultValue = \"You have {$messages}\") String inbox(String messages);\n"
        + "}\n";
    TranslationTestCompiler.Result result = TranslationTestCompiler.processWithOptions(
        Map.of("App", APP, "Msgs", msgs), Map.of(), GWT2);
    assertTrue(result.toString(), result.success);
    String impl = result.generatedFile("test/q/MsgsImpl.java");
    assertTrue(impl, impl.contains("return this.messages.inbox(messages);"));
  }

  @Test
  public void regionLocale() throws IOException {
    TranslationTestCompiler.Result result = TranslationTestCompiler.processWithOptions(
        Map.of("App", APP, "Msgs", MSGS), Map.of("test/q/Msgs_ru_RU.properties", "bye=Пока\n"),
        GWT2);
    assertTrue(result.toString(), result.success);
    String file = result.generatedFile("test/q/Msgs_GwtMessages_ru_RU.properties");
    assertNotNull(result.generatedPaths().toString(), file);
    Properties ru = new Properties();
    ru.load(new StringReader(file));
    assertEquals("Пока", ru.getProperty("bye"));
  }

  @Test
  public void jsonTranslations() throws IOException {
    TranslationTestCompiler.Result result = TranslationTestCompiler.processWithOptions(
        Map.of("App", APP, "Msgs", MSGS),
        Map.of("test/q/Msgs_ru.json", "{\"hi\": \"Привет {$userName}\"}"), GWT2);
    assertTrue(result.toString(), result.success);
    Properties ru = new Properties();
    ru.load(new StringReader(result.generatedFile("test/q/Msgs_GwtMessages_ru.properties")));
    assertEquals("Привет {0}", ru.getProperty("hi"));
  }

  @Test
  public void nestedBundle() {
    String outer = "package test.q;\n"
        + "import io.crysknife.ui.translation.client.annotation.*;\n"
        + "public class Outer {\n"
        + "  @TranslationBundle public interface Msgs {\n"
        + "    @TranslationKey(defaultValue = \"Hi\") String hi();\n"
        + "  }\n"
        + "}\n";
    String app = "package test.q;\n"
        + "@io.crysknife.annotation.Application public class App {\n"
        + "  @jakarta.inject.Inject public Outer.Msgs msgs;\n"
        + "}\n";
    TranslationTestCompiler.Result result = TranslationTestCompiler.processWithOptions(
        Map.of("App", app, "Outer", outer), Map.of(), GWT2);
    assertTrue(result.toString(), result.success);
    assertNotNull(result.generatedPaths().toString(),
        result.generatedFile("test/q/Outer_MsgsImpl.java"));
    assertNotNull(result.generatedPaths().toString(),
        result.generatedFile("test/q/Outer_Msgs_GwtMessages.java"));
  }

  @Test
  public void unknownPlaceholderInTranslationFails() {
    TranslationTestCompiler.Result result = compile("hi=Привет {$nobody}\n");
    assertFalse(result.toString(), result.success);
    String all = result.toString();
    assertTrue(all, all.contains("Msgs_ru.properties"));
    assertTrue(all, all.contains("hi"));
    assertTrue(all, all.contains("{$nobody}"));
  }

  /** When .properties and .json are merged, the error names the file the message came from. */
  @Test
  public void unknownPlaceholderNamesJsonFile() {
    TranslationTestCompiler.Result result = TranslationTestCompiler.processWithOptions(
        Map.of("App", APP, "Msgs", MSGS), Map.of("test/q/Msgs_ru.properties", "bye=Пока\n",
            "test/q/Msgs_ru.json", "{\"hi\": \"Привет {$nobody}\"}"), GWT2);
    assertFalse(result.toString(), result.success);
    assertTrue(result.toString(), result.toString().contains("Msgs_ru.json, key hi"));
  }

  /** GWT locale names use '_': pt-BR is written as pt_BR, or GWT never selects it. */
  @Test
  public void hyphenatedLocale() {
    TranslationTestCompiler.Result result = TranslationTestCompiler.processWithOptions(
        Map.of("App", APP, "Msgs", MSGS), Map.of("test/q/Msgs_pt-BR.properties", "bye=Tchau\n"),
        GWT2);
    assertTrue(result.toString(), result.success);
    assertNotNull(result.generatedPaths().toString(),
        result.generatedFile("test/q/Msgs_GwtMessages_pt_BR.properties"));
  }

  @Test
  public void noNativeJsOrXtbOnGwt2() {
    List<String> paths = compile().generatedPaths();
    assertTrue(paths.toString(),
        paths.stream().noneMatch(p -> p.endsWith(".native.js") || p.endsWith(".xtb")));
  }
}
