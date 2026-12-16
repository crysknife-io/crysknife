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
package io.crysknife.ui.databinding.generator;

import java.util.Map;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class BoundDecoratorTest {

  private static final String APP = "package test.q;\n"
      + "import io.crysknife.annotation.Application;\n"
      + "@Application\n"
      + "public class App {}\n";

  private static String model(String body) {
    return "package test.q;\n"
        + "import io.crysknife.ui.databinding.annotation.Bindable;\n"
        + "@Bindable @jakarta.enterprise.context.Dependent\n"
        + "public class Model {\n"
        + "  private String name;\n"
        + "  public String getName() { return name; }\n"
        + "  public void setName(String name) { this.name = name; }\n"
        + body
        + "}\n";
  }

  private static String form(String fields) {
    return "package test.q;\n"
        + "import jakarta.enterprise.context.Dependent;\n"
        + "import jakarta.inject.Inject;\n"
        + "import elemental2.dom.HTMLInputElement;\n"
        + "import io.crysknife.ui.databinding.annotation.Bound;\n"
        + "import io.crysknife.ui.databinding.api.DataBinder;\n"
        + "@Dependent\n"
        + "public class Form {\n"
        + fields
        + "}\n";
  }

  private static DataBindingTestCompiler.Result process(String model, String form) {
    return DataBindingTestCompiler.process(Map.of("App", APP, "Model", model, "Form", form));
  }

  @Test
  public void testBoundPropertyOfTheProxyIsAccepted() {
    DataBindingTestCompiler.Result result = process(model(""), form(
        "  @Inject DataBinder<Model> binder;\n"
            + "  @Inject @Bound HTMLInputElement name;\n"));
    assertTrue(result.toString(), result.success);
  }

  /** A model needs no scope: it becomes a @Dependent bean, like an unscoped class with @Inject. */
  @Test
  public void testModelWithoutScopeIsAccepted() {
    DataBindingTestCompiler.Result result = process(
        model("").replace("@Bindable @jakarta.enterprise.context.Dependent", "@Bindable"), form(
        "  @Inject DataBinder<Model> binder;\n"
            + "  @Inject @Bound HTMLInputElement name;\n"));
    assertTrue(result.toString(), result.success);
  }

  /** A setter without a getter is not a property of the proxy. */
  @Test
  public void testWriteOnlyPropertyIsReported() {
    DataBindingTestCompiler.Result result = process(model(
        "  public void setNote(String note) {}\n"), form(
        "  @Inject DataBinder<Model> binder;\n"
            + "  @Inject @Bound HTMLInputElement note;\n"));
    assertFalse(result.toString(), result.success);
    assertTrue(result.toString(), result.hasError("'note'"));
  }

  /** getURL()/setURL() is the property "uRL", as the proxy names it, not "URL". */
  @Test
  public void testPropertyNamedOtherwiseThanByTheProxyIsReported() {
    String model = model("  private String url;\n"
        + "  public String getURL() { return url; }\n"
        + "  public void setURL(String url) { this.url = url; }\n");
    DataBindingTestCompiler.Result wrong = process(model, form(
        "  @Inject DataBinder<Model> binder;\n"
            + "  @Inject @Bound(property = \"URL\") HTMLInputElement url;\n"));
    assertFalse(wrong.toString(), wrong.success);
    assertTrue(wrong.toString(), wrong.hasError("'URL'"));

    DataBindingTestCompiler.Result right = process(model, form(
        "  @Inject DataBinder<Model> binder;\n"
            + "  @Inject @Bound(property = \"uRL\") HTMLInputElement url;\n"));
    assertTrue(right.toString(), right.success);
  }

  /** With two binders, which one a @Bound field belongs to is not known. */
  @Test
  public void testTwoDataBindersAreReported() {
    DataBindingTestCompiler.Result result = process(model(""), form(
        "  @Inject DataBinder<Model> binder;\n"
            + "  @Inject DataBinder<Model> other;\n"
            + "  @Inject @Bound HTMLInputElement name;\n"));
    assertFalse(result.toString(), result.success);
    assertTrue(result.toString(), result.hasError("binder, other"));
  }

  /** A private setter cannot be overridden by the proxy, so the model is rejected. */
  @Test
  public void testPrivateSetterOfBindableIsReported() {
    String message =
        "@Bindable class has private setter which cannot be overridden: test.q.Model.setAge";
    DataBindingTestCompiler.Result result = process(
        model("  private int age;\n"
            + "  public int getAge() { return age; }\n"
            + "  private void setAge(int age) { this.age = age; }\n"),
        form("  @Inject DataBinder<Model> binder;\n"
            + "  @Inject @Bound HTMLInputElement name;\n"));
    assertFalse(result.toString(), result.success);
    assertTrue(result.toString(), (result.failure + result.errors).contains(message));
  }

  /** A private setter of a superclass is not inherited, but is a setter of the model as well. */
  @Test
  public void testPrivateSetterOfBindableSuperclassIsReported() {
    DataBindingTestCompiler.Result result = DataBindingTestCompiler.process(Map.of("App", APP,
        "Base", "package test.q;\npublic class Base {\n"
            + "  private int age;\n"
            + "  public int getAge() { return age; }\n"
            + "  private void setAge(int age) { this.age = age; }\n}\n",
        "Model", model("").replace("public class Model", "public class Model extends Base"),
        "Form", form("  @Inject DataBinder<Model> binder;\n"
            + "  @Inject @Bound HTMLInputElement name;\n")));
    assertFalse(result.toString(), result.success);
    assertTrue(result.toString(), (result.failure + result.errors).contains(
        "@Bindable class has private setter which cannot be overridden: test.q.Base.setAge"));
  }

  /** Static and private methods that are no setters do not matter to the proxy. */
  @Test
  public void testPrivateHelperOfBindableIsAccepted() {
    DataBindingTestCompiler.Result result = process(
        model("  private void reset() { name = null; }\n"
            + "  private static void setDefaults(Model model) {}\n"
            + "  private void set(String value) {}\n"),
        form("  @Inject DataBinder<Model> binder;\n"
            + "  @Inject @Bound HTMLInputElement name;\n"));
    assertTrue(result.toString(), result.success);
  }

  /** A package-private @Bound field of a bean from a jar dependency is bound too. */
  @Test
  public void testBoundFieldOfLibraryBeanIsBound() {
    DataBindingTestCompiler.Result result = DataBindingTestCompiler.process(Map.of("App", APP),
        Map.of("Model", model(""), "Form", form(
            "  @Inject DataBinder<Model> binder;\n"
                + "  @Inject @Bound HTMLInputElement name;\n")));
    assertTrue(result.toString(), result.success);
    assertTrue(result.toString(), result.generatedSources().contains("bind(instance.name, \"name\")"));
  }
}
