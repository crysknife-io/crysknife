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

/**
 * The proxy of a {@code @Bindable} model repeats its method signatures without the type-use
 * annotations of their types, such as constraints: on JDK 21 {@code TypeMirror.toString()} writes
 * two of them with a comma between, which does not compile.
 */
public class BindableProxyTypeUseTest {

  private static final String APP = "package test.q;\n"
      + "import io.crysknife.annotation.Application;\n"
      + "@Application\n"
      + "public class App {}\n";

  private static final String A = "package test.q;\n"
      + "import java.lang.annotation.*;\n"
      + "@Target(ElementType.TYPE_USE) @Retention(RetentionPolicy.RUNTIME)\n"
      + "public @interface A {}\n";

  private static final String B = "package test.q;\n"
      + "import java.lang.annotation.*;\n"
      + "@Target(ElementType.TYPE_USE) @Retention(RetentionPolicy.RUNTIME)\n"
      + "public @interface B { int min() default 0; }\n";

  private static final String MODEL = "package test.q;\n"
      + "import java.util.List;\n"
      + "import io.crysknife.ui.databinding.annotation.Bindable;\n"
      + "@Bindable @jakarta.enterprise.context.Dependent\n"
      + "public class Model {\n"
      + "  private String name;\n"
      + "  public @A @B String getName() { return name; }\n"
      + "  public void setName(@A @B(min = 1) String name) { this.name = name; }\n"
      + "  public @A @B int count(@A @B int @A [] values, List<@A @B String> names) {\n"
      + "    return 0;\n"
      + "  }\n"
      + "  public <E extends @A @B Comparable<@A E>> @A E max(List<? super @A @B E> list) {\n"
      + "    return null;\n"
      + "  }\n"
      + "}\n";

  @Test
  public void signaturesOfTheProxyHaveNoTypeUseAnnotations() {
    DataBindingTestCompiler.Result result = DataBindingTestCompiler.process(
        Map.of("App", APP, "A", A, "B", B, "Model", MODEL));
    String generated = result.generatedSources();

    assertTrue(generated, generated.contains("java.lang.String getName()"));
    assertTrue(generated, generated.contains("void setName(java.lang.String value)"));
    assertTrue(generated,
        generated.contains("int count(int[] values, java.util.List<java.lang.String> names)"));
    assertTrue(generated, generated.contains(
        "<E extends java.lang.Comparable<E>> E max(java.util.List<? super E> list)"));
    assertFalse(generated, generated.contains("@test.q.A"));
    assertFalse(generated, generated.contains("@test.q.B"));
  }
}
