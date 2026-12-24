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
package io.crysknife.processor;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

import javax.lang.model.element.ExecutableElement;

import io.crysknife.util.TypeUtils;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Class literals of parameter types, for reflective lookups in generated code. Type-use
 * annotations (a constraint such as {@code @NotBlank}) are part of the type, and on JDK 21
 * {@code TypeMirror.toString()} writes them: {@code java.lang.@p.T String.class} does not compile.
 */
public class ClassLiteralTest {

  private static final String T = "package p;\n"
      + "import java.lang.annotation.*;\n"
      + "@Target({ElementType.TYPE_USE, ElementType.PARAMETER})\n"
      + "@Retention(RetentionPolicy.RUNTIME)\n"
      + "public @interface T {}\n";

  private static final String OUTER = "package p;\n"
      + "public class Outer {\n"
      + "  public static class Inner {}\n"
      + "  void m(@T Inner a, @T String b, @T int c, @T String @T [] d,\n"
      + "      java.util.List<@T String> e, int[][] f) {}\n"
      + "  <V extends @T Number> void g(@T V v) {}\n"
      + "}\n";

  private static List<String> literals(String method) throws IOException {
    AtomicReference<List<String>> result = new AtomicReference<>();
    ProcessorTestCompiler.Result compiled = ProcessorTestCompiler.compileWithProcessor(
        Map.of("p/T", T, "p/Outer", OUTER),
        new ModelProcessor(model -> result.set(
            ((ExecutableElement) model.member("p.Outer", method)).getParameters().stream()
                .map(p -> TypeUtils.classLiteral(model.env().getTypeUtils(), p.asType()))
                .collect(Collectors.toList()))));
    assertTrue(compiled.errors.toString(), compiled.success);
    return result.get();
  }

  @Test
  public void annotatedParameterTypes() throws IOException {
    assertEquals(List.of("p.Outer.Inner.class", "java.lang.String.class", "int.class",
        "java.lang.String[].class", "java.util.List.class", "int[][].class"), literals("m"));
  }

  @Test
  public void annotatedTypeVariableIsErased() throws IOException {
    assertEquals(List.of("java.lang.Number.class"), literals("g"));
  }
}
