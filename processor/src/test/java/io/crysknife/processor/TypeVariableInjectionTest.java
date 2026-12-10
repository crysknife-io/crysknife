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
import java.util.HashMap;
import java.util.Map;

import io.crysknife.processor.ProcessorTestCompiler.Result;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Jakarta CDI: an injection point whose type is a type variable is a definition error. The build
 * must fail with an error at the injection point instead of crashing the processor.
 */
public class TypeVariableInjectionTest {

  private static final String APP = "package test.q;\n"
      + "import jakarta.inject.Inject;\n"
      + "import io.crysknife.annotation.Application;\n"
      + "@Application public class App { @Inject public Page page; }\n";

  private static final String PAGE = "package test.q;\n"
      + "import jakarta.enterprise.context.Dependent;\n"
      + "@Dependent public class Page extends Base<Box> {}\n";

  private static final String BOX = "package test.q;\n"
      + "import jakarta.enterprise.context.Dependent;\n"
      + "@Dependent public class Box {}\n";

  private static Map<String, String> sources(String base) {
    Map<String, String> sources = new HashMap<>();
    sources.put("App", APP);
    sources.put("Box", BOX);
    sources.put("Page", PAGE);
    sources.put("Base", "package test.q;\n"
        + "import jakarta.inject.Inject;\n"
        + "import jakarta.enterprise.inject.Instance;\n"
        + "import jakarta.inject.Provider;\n" + base);
    return sources;
  }

  @Test
  public void fieldOfTypeVariableFailsTheBuild() throws IOException {
    Result result = ProcessorTestCompiler.compile(
        sources("public abstract class Base<T> { @Inject protected T box; }\n"));

    assertFailsAt(result, "test.q.Base.box", "T");
  }

  @Test
  public void boundedTypeVariableFailsTheBuild() throws IOException {
    Result result = ProcessorTestCompiler.compile(
        sources("public abstract class Base<T extends Box> { @Inject protected T box; }\n"));

    assertFailsAt(result, "test.q.Base.box", "T");
  }

  @Test
  public void constructorParameterOfTypeVariableFailsTheBuild() throws IOException {
    Map<String, String> sources = sources("public abstract class Base<T> {}\n");
    sources.put("Page", "package test.q;\n"
        + "import jakarta.enterprise.context.Dependent;\n"
        + "import jakarta.inject.Inject;\n"
        + "@Dependent public class Page<T> extends Base<T> { @Inject public Page(T box) {} }\n");
    sources.put("App", "package test.q;\n"
        + "import jakarta.inject.Inject;\n"
        + "import io.crysknife.annotation.Application;\n"
        + "@Application public class App { @Inject public Page<Box> page; }\n");
    Result result = ProcessorTestCompiler.compile(sources);

    assertFailsAt(result, "parameter box of constructor", "T");
  }

  @Test
  public void instanceOfTypeVariableDoesNotCrash() throws IOException {
    Result result = ProcessorTestCompiler.compile(
        sources("public abstract class Base<T> { @Inject protected Instance<T> box; }\n"));

    assertNoCrash(result);
  }

  @Test
  public void providerOfTypeVariableDoesNotCrash() throws IOException {
    Result result = ProcessorTestCompiler.compile(
        sources("public abstract class Base<T> { @Inject protected Provider<T> box; }\n"));

    assertNoCrash(result);
  }

  private static void assertFailsAt(Result result, String location, String variable) {
    assertFalse("build must fail", result.success);
    assertTrue(result.errors + " " + result.failure,
        result.hasError("type variable " + variable));
    assertTrue(result.errors + " " + result.failure, result.hasError(location));
    assertEquals(result.errors.toString(), 1,
        result.errors.stream().filter(e -> e.contains("type variable")).count());
  }

  private static void assertNoCrash(Result result) {
    assertFalse(result.failure, result.failure.contains("IllegalArgumentException"));
    assertFalse(result.failure, result.failure.contains("NullPointerException"));
  }
}
