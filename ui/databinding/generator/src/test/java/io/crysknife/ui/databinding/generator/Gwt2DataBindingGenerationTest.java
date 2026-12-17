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

/** The data binding generators on GWT2: they run, and emit what they emit on J2CL. */
public class Gwt2DataBindingGenerationTest {

  private static final String APP = "package test.q;\n"
      + "import io.crysknife.annotation.Application;\n"
      + "@Application\n"
      + "public class App {}\n";

  private static final String MODEL = "package test.q;\n"
      + "import io.crysknife.ui.databinding.annotation.Bindable;\n"
      + "@Bindable @jakarta.enterprise.context.Dependent\n"
      + "public class Model {\n"
      + "  private String name;\n"
      + "  public String getName() { return name; }\n"
      + "  public void setName(String name) { this.name = name; }\n"
      + "}\n";

  private static final String FORM = "package test.q;\n"
      + "import jakarta.enterprise.context.Dependent;\n"
      + "import jakarta.inject.Inject;\n"
      + "import elemental2.dom.HTMLInputElement;\n"
      + "import io.crysknife.ui.databinding.annotation.Bound;\n"
      + "import io.crysknife.ui.databinding.api.DataBinder;\n"
      + "@Dependent\n"
      + "public class Form {\n"
      + "  @Inject DataBinder<Model> binder;\n"
      + "  @Inject @Bound HTMLInputElement name;\n"
      + "}\n";

  private static DataBindingTestCompiler.Result gwt2() {
    return DataBindingTestCompiler.processForPlatform(
        Map.of("App", APP, "Model", MODEL, "Form", FORM), "gwt2");
  }

  @Test
  public void gwt2IsSelected() {
    DataBindingTestCompiler.Result result = gwt2();
    assertTrue(result.notes.toString(), result.hasNote("GWT2 generation mode"));
  }

  @Test
  public void generatorsAreNotSkippedOnGwt2() {
    DataBindingTestCompiler.Result result = gwt2();
    assertFalse(result.notes.toString(), result.hasNote("BindableProxyGenerator does not support"));
    assertFalse(result.notes.toString(), result.hasNote("BoundDecorator does not support"));
    assertFalse(result.notes.toString(),
        result.hasNote("DataBinderDestroyDecorator does not support"));
  }

  @Test
  public void boundFieldIsBoundOnGwt2() {
    String generated = gwt2().generatedSources();
    assertTrue(generated, generated.contains("instance.binder.bind(instance.name, \"name\");"));
    assertTrue(generated, generated.contains("instance.binder.unbind();"));
    assertTrue(generated, generated.contains("BindableProxyRegistry.register(test.q.Model.class"));
  }
}
