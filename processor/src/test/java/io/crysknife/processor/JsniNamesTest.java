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
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;

import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.VariableElement;

import io.crysknife.platform.gwt2.JsniNames;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class JsniNamesTest {

  private static final String OUTER = "package p;\n"
      + "public class Outer {\n"
      + "  public static class Inner { int v; }\n"
      + "  void m(long a, int[] b, Inner c, String d) {}\n"
      + "  <T extends Number> void g(T t, java.util.List<String> l) {}\n"
      + "}\n";

  private static final String BEAN = "package p;\n"
      + "public class Bean { private void init() {} }\n";

  private static String run(Function<ModelProcessor, String> test) throws IOException {
    AtomicReference<String> result = new AtomicReference<>();
    ProcessorTestCompiler.Result compiled = ProcessorTestCompiler.compileWithProcessor(
        Map.of("p/Outer", OUTER, "p/Bean", BEAN),
        new ModelProcessor(model -> result.set(test.apply(model))));
    assertTrue(compiled.errors.toString(), compiled.success);
    return result.get();
  }

  @Test
  public void descriptorOfPrimitivesArraysAndNestedTypes() throws IOException {
    assertEquals("(J[ILp/Outer$Inner;Ljava/lang/String;)",
        run(m -> JsniNames.descriptor(m.env().getTypeUtils(),
            (ExecutableElement) m.member("p.Outer", "m"))));
  }

  @Test
  public void descriptorErasesTypeVariables() throws IOException {
    assertEquals("(Ljava/lang/Number;Ljava/util/List;)",
        run(m -> JsniNames.descriptor(m.env().getTypeUtils(),
            (ExecutableElement) m.member("p.Outer", "g"))));
  }

  @Test
  public void fieldRefOfNestedType() throws IOException {
    assertEquals("@p.Outer.Inner::v",
        run(m -> JsniNames.fieldRef((VariableElement) m.member("p.Outer.Inner", "v"))));
  }

  @Test
  public void methodRefOfNoArgMethod() throws IOException {
    assertEquals("@p.Bean::init()",
        run(m -> JsniNames.methodRef(m.env().getTypeUtils(),
            (ExecutableElement) m.member("p.Bean", "init"))));
  }
}
