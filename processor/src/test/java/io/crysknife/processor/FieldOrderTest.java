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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import io.crysknife.processor.ProcessorTestCompiler.Result;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

/** The generated factory handles the injected fields of a bean in the order they are declared. */
public class FieldOrderTest {

  private static final List<String> DECLARED = List.of("zulu", "alpha", "mike", "bravo", "yankee",
      "charlie", "xray", "delta", "whiskey", "echo");

  private static final String APP = "package test.q;\n"
      + "import jakarta.inject.Inject;\n"
      + "import io.crysknife.annotation.Application;\n"
      + "@Application public class App { @Inject public Holder holder; }\n";

  private static final String PART = "package test.q;\n"
      + "import jakarta.enterprise.context.Dependent;\n"
      + "@Dependent public class Part {}\n";

  private static String holder() {
    StringBuilder fields = new StringBuilder();
    for (String name : DECLARED) {
      fields.append("  @Inject Part ").append(name).append(";\n");
    }
    return "package test.q;\n"
        + "import jakarta.enterprise.context.ApplicationScoped;\n"
        + "import jakarta.inject.Inject;\n"
        + "@ApplicationScoped public class Holder {\n" + fields + "}\n";
  }

  @Test
  public void injectedFieldsAreGeneratedInDeclarationOrder() throws IOException {
    Result result = ProcessorTestCompiler.compileAll(
        Map.of("App", APP, "Part", PART, "Holder", holder()));
    String factory = result.generated("test/q/Holder_Factory.java");
    List<String> order = new ArrayList<>(DECLARED);
    order.sort((a, b) -> Integer.compare(factory.indexOf("_field_" + a),
        factory.indexOf("_field_" + b)));
    assertEquals(factory, DECLARED, order);
  }
}
