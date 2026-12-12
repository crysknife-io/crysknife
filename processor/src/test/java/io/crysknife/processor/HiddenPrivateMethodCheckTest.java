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

import io.crysknife.processor.ProcessorTestCompiler.Result;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Turbine gives the processors the classes of dependencies as headers, which have no private
 * methods. An annotated private method that the class path scan finds and the compiler's model
 * lacks would be skipped without a word, so it is reported.
 */
public class HiddenPrivateMethodCheckTest {

  private static final String FIXTURES = "io/crysknife/testfixture/header/";

  private static final String APP = "package test.q;\n"
      + "import jakarta.inject.Inject;\n"
      + "import io.crysknife.annotation.Application;\n"
      + "@Application public class App { @Inject public Bean bean; }\n";

  private static String bean(String superclass) {
    return "package test.q;\n"
        + "import jakarta.enterprise.context.ApplicationScoped;\n"
        + "@ApplicationScoped public class Bean extends io.crysknife.testfixture.header."
        + superclass + " {}\n";
  }

  private static Map<String, String> header(String name, String members) {
    return Map.of(FIXTURES + name,
        "package io.crysknife.testfixture.header;\n"
            + "public class " + name + " {" + members + "}\n");
  }

  @Test
  public void privatePostConstructMissingFromTheHeaderIsReported() throws IOException {
    Result result = ProcessorTestCompiler.compileWithHeaders(
        Map.of("App", APP, "Bean", bean("InitBase")), header("InitBase", ""));
    assertFalse(result.success);
    assertTrue(result.errors.toString(), result.hasError(
        "@PostConstruct method init of io.crysknife.testfixture.header.InitBase is private"));
    assertTrue(result.errors.toString(), result.hasError("IGNORE_MAVEN"));
  }

  @Test
  public void privateObserverMissingFromTheHeaderIsReported() throws IOException {
    Result result = ProcessorTestCompiler.compileWithHeaders(
        Map.of("App", APP, "Bean", bean("ObserverBase")), header("ObserverBase", ""));
    assertFalse(result.success);
    assertTrue(result.errors.toString(), result.hasError(
        "@Observes method onEvent of io.crysknife.testfixture.header.ObserverBase is private"));
  }

  @Test
  public void privateMethodOfTheFullClassIsAccepted() throws IOException {
    Result result =
        ProcessorTestCompiler.compile(Map.of("App", APP, "Bean", bean("InitBase")));
    assertTrue(result.errors + result.failure, result.success);
  }

  @Test
  public void methodKeptInTheHeaderIsAccepted() throws IOException {
    Result result = ProcessorTestCompiler.compileWithHeaders(
        Map.of("App", APP, "Bean", bean("VisibleInitBase")), header("VisibleInitBase",
            " @jakarta.annotation.PostConstruct protected void init() {} "));
    assertTrue(result.errors + result.failure, result.success);
  }
}
