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

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Code a generator puts around a bean method through an {@code InvocationHook}; the hook here is
 * {@code io.crysknife.testfixture.MarkerHookGenerator}, applied to methods annotated
 * {@code test.hook.Hooked}.
 */
public class InvocationHookTest {

  private static final String APP = "package test.h;\n"
      + "import jakarta.inject.Inject;\n"
      + "import io.crysknife.annotation.Application;\n"
      + "@Application public class App { @Inject public Bean bean; }\n";

  private static final String HOOKED = "package test.hook;\n"
      + "import java.lang.annotation.*;\n"
      + "@Retention(RetentionPolicy.RUNTIME) @Target(ElementType.METHOD)\n"
      + "public @interface Hooked {}\n";

  private static final String LOG = "package test.hook;\n"
      + "public class Log { public static void add(String line) {} }\n";

  private static final String BINDING = "package test.h;\n"
      + "import java.lang.annotation.*;\n"
      + "import jakarta.interceptor.InterceptorBinding;\n"
      + "@Inherited @InterceptorBinding @Retention(RetentionPolicy.RUNTIME)\n"
      + "@Target({ElementType.METHOD, ElementType.TYPE})\n"
      + "public @interface Traced {}\n";

  private static final String INTERCEPTOR = "package test.h;\n"
      + "import jakarta.interceptor.*;\n"
      + "@Interceptor @Traced public class TracingInterceptor {\n"
      + "  @AroundInvoke public Object trace(InvocationContext ctx) throws Exception {\n"
      + "    return ctx.proceed();\n"
      + "  }\n"
      + "}\n";

  @Test
  public void aHookedMethodGetsBeforeAndAfter() throws IOException {
    Result result = compile(Map.of("test/h/Bean", "package test.h;\n"
        + "@jakarta.enterprise.context.Dependent public class Bean {\n"
        + "  @test.hook.Hooked public String call(String a) { return a; }\n"
        + "}\n"));

    assertGenerated(result);
    String factory = result.generated("test/h/Bean_Factory.java");
    assertTrue(factory, factory.contains("extends test.h.Bean"));
    assertTrue(factory, factory.contains("test.hook.Log.add(\"before \" + p0);"));
    assertTrue(factory, factory.contains("test.hook.Log.add(\"after\");"));
  }

  @Test
  public void aHookedAndInterceptedMethodRunsHooksInTheTerminalCall() throws IOException {
    Result result = compile(Map.of("test/h/Bean", "package test.h;\n"
        + "@jakarta.enterprise.context.Dependent public class Bean {\n"
        + "  @Traced @test.hook.Hooked public String call(String a) { return a; }\n"
        + "}\n"));

    assertGenerated(result);
    String factory = result.generated("test/h/Bean_Factory.java");
    int terminal = factory.indexOf("ctx -> {");
    assertTrue(factory, terminal > 0);
    assertTrue(factory, factory.indexOf("call$invoke0(", terminal) > terminal);
  }

  @Test
  public void aFinalBeanWithHookedMethodsIsAnError() throws IOException {
    Result result = compile(Map.of("test/h/Bean", "package test.h;\n"
        + "@jakarta.enterprise.context.Dependent public final class Bean {\n"
        + "  @test.hook.Hooked public String call(String a) { return a; }\n"
        + "}\n"));

    assertFalse(result.success);
    assertTrue(result.errors.toString(),
        result.hasError("Bean with intercepted methods must not be final"));
  }

  @Test
  public void aFinalHookedMethodIsAnError() throws IOException {
    Result result = compile(Map.of("test/h/Bean", "package test.h;\n"
        + "@jakarta.enterprise.context.Dependent public class Bean {\n"
        + "  @test.hook.Hooked public final String call(String a) { return a; }\n"
        + "}\n"));

    assertFalse(result.success);
    assertTrue(result.errors.toString(),
        result.hasError("Method call of test.h.Bean is hooked by marker hook and must not be final"));
  }

  @Test
  public void aProducedBeanWithHookedMethodsIsAWarning() throws IOException {
    Result result = compile(Map.of("test/h/Bean", "package test.h;\n"
        + "@jakarta.enterprise.context.Dependent public class Bean {\n"
        + "  @jakarta.inject.Inject public Made made;\n"
        + "}\n", "test/h/Made", "package test.h;\n"
        + "public class Made {\n"
        + "  @test.hook.Hooked public String call(String a) { return a; }\n"
        + "}\n", "test/h/Maker", "package test.h;\n"
        + "@jakarta.enterprise.context.ApplicationScoped public class Maker {\n"
        + "  @jakarta.enterprise.inject.Produces @jakarta.enterprise.context.Dependent\n"
        + "  public Made make() { return new Made(); }\n"
        + "}\n"));

    assertGenerated(result);
    assertTrue(result.warnings.toString(),
        result.hasWarning("marker hook is not applied to produced bean test.h.Made"));
  }

  @Test
  public void aProducedInterfaceWithHookedMethodsIsAWarning() throws IOException {
    Result result = compile(Map.of("test/h/Bean", "package test.h;\n"
        + "@jakarta.enterprise.context.Dependent public class Bean {\n"
        + "  @jakarta.inject.Inject public Api api;\n"
        + "}\n", "test/h/Api", "package test.h;\n"
        + "public interface Api {\n"
        + "  @test.hook.Hooked String call(String a);\n"
        + "}\n", "test/h/Maker", "package test.h;\n"
        + "@jakarta.enterprise.context.ApplicationScoped public class Maker {\n"
        + "  @jakarta.enterprise.inject.Produces @jakarta.enterprise.context.Dependent\n"
        + "  public Api make() { return a -> a; }\n"
        + "}\n"));

    assertGenerated(result);
    assertTrue(result.warnings.toString(),
        result.hasWarning("marker hook is not applied to produced bean test.h.Api"));
  }

  @Test
  public void noHooksNoSubclass() throws IOException {
    Result result = compile(Map.of("test/h/Bean", "package test.h;\n"
        + "@jakarta.enterprise.context.Dependent public class Bean {\n"
        + "  public String call(String a) { return a; }\n"
        + "}\n"));

    assertGenerated(result);
    String factory = result.generated("test/h/Bean_Factory.java");
    assertFalse(factory, factory.contains("Intercepted"));
  }

  /**
   * The generated J2CL code does not resolve on this classpath (javaemul): only those errors are
   * allowed, the generated source is what counts.
   */
  private static void assertGenerated(Result result) {
    assertTrue(result.errors.toString(),
        result.errors.stream().allMatch(e -> e.contains("javaemul.internal")));
  }

  private static Result compile(Map<String, String> beans) throws IOException {
    Map<String, String> sources = new HashMap<>(Map.of("test/h/App", APP, "test/hook/Hooked",
        HOOKED, "test/hook/Log", LOG, "test/h/Traced", BINDING, "test/h/TracingInterceptor",
        INTERCEPTOR));
    sources.putAll(beans);
    return ProcessorTestCompiler.compileAll(sources);
  }
}
