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
 * A bean with intercepted methods is created as a generated subclass that overrides them, so it
 * must be subclassable.
 */
public class InterceptedSubclassTest {

  private static final String APP = "package test.i;\n"
      + "import jakarta.inject.Inject;\n"
      + "import io.crysknife.annotation.Application;\n"
      + "@Application public class App { @Inject public Bean bean; }\n";

  private static final String BINDING = "package test.i;\n"
      + "import java.lang.annotation.*;\n"
      + "import jakarta.interceptor.InterceptorBinding;\n"
      + "@Inherited @InterceptorBinding @Retention(RetentionPolicy.RUNTIME)\n"
      + "@Target({ElementType.METHOD, ElementType.TYPE})\n"
      + "public @interface Traced {}\n";

  private static final String INTERCEPTOR = "package test.i;\n"
      + "import jakarta.interceptor.*;\n"
      + "@Interceptor @Traced public class TracingInterceptor {\n"
      + "  @AroundInvoke public Object trace(InvocationContext ctx) throws Exception {\n"
      + "    return ctx.proceed();\n"
      + "  }\n"
      + "}\n";

  @Test
  public void aFinalBeanWithInterceptedMethodsIsAnError() throws IOException {
    Result result = compile(Map.of("Bean", "package test.i;\n"
        + "@jakarta.enterprise.context.Dependent public final class Bean {\n"
        + "  @Traced public String call() { return \"call\"; }\n"
        + "}\n"));

    assertFalse(result.success);
    assertTrue(result.errors.toString(),
        result.hasError("Bean with intercepted methods must not be final"));
  }

  @Test
  public void aBeanWithoutANonPrivateConstructorIsAnError() throws IOException {
    Result result = compile(Map.of("Bean", "package test.i;\n"
        + "@jakarta.enterprise.context.Dependent public class Bean {\n"
        + "  private Bean() {}\n"
        + "  @Traced public String call() { return \"call\"; }\n"
        + "}\n"));

    assertFalse(result.success);
    assertTrue(result.errors.toString(),
        result.hasError("Bean with intercepted methods must have a non-private constructor"));
  }

  @Test
  public void anInheritedFinalMethodWithABindingIsAnError() throws IOException {
    Result result = compile(Map.of("Base", "package test.i;\n"
        + "public class Base {\n"
        + "  @Traced public final String call() { return \"call\"; }\n"
        + "}\n", "Bean", "package test.i;\n"
        + "@jakarta.enterprise.context.Dependent public class Bean extends Base {}\n"));

    assertFalse(result.success);
    assertTrue(result.errors.toString(),
        result.hasError("Method with the interceptor binding @Traced must not be final"));
  }

  @Test
  public void aBeanWithAnySignatureIsAccepted() throws IOException {
    Result result = compile(Map.of("Base", "package test.i;\n"
        + "public class Base<T> {\n"
        + "  public T echo(T value) { return value; }\n"
        + "  protected int count(int... values) { return values.length; }\n"
        + "  public final String fixed() { return \"fixed\"; }\n"
        + "}\n", "Dep", "package test.i;\n"
        + "@jakarta.enterprise.context.Dependent public class Dep {}\n", "Bean",
        "package test.i;\n"
        + "import java.io.*;\n"
        + "import java.util.List;\n"
        + "import jakarta.inject.Inject;\n"
        + "@Traced @jakarta.enterprise.context.Dependent public class Bean extends Base<String> {\n"
        + "  private final Dep dep;\n"
        + "  @Inject public Bean(Dep dep) { this.dep = dep; }\n"
        + "  public void none() {}\n"
        + "  public char letter(char c, long l, double d) { return c; }\n"
        + "  public String read(String name) throws IOException, FileNotFoundException {\n"
        + "    return name;\n"
        + "  }\n"
        + "  public Object any() throws Exception { return dep; }\n"
        + "  <E extends Comparable<E>> E max(List<? extends E> list) { return list.get(0); }\n"
        + "  public String[] array(String[][] matrix) { return matrix[0]; }\n"
        + "  public Object pure() { return \"pure\"; }\n"
        + "  public String inner() { return \"x\" + pure(); }\n"
        + "  private String hidden() { return \"hidden\"; }\n"
        + "  public static String util() { return \"util\"; }\n"
        + "}\n"));

    // the generated J2CL code does not resolve on this classpath (javaemul); the JRE tests
    // compile such a subclass
    assertTrue(result.errors.toString(),
        result.errors.stream().allMatch(e -> e.contains("javaemul.internal")));
  }

  private static Result compile(Map<String, String> beans) throws IOException {
    Map<String, String> sources = new HashMap<>(Map.of("App", APP, "Traced", BINDING,
        "TracingInterceptor", INTERCEPTOR));
    sources.putAll(beans);
    return ProcessorTestCompiler.compileAll(sources);
  }
}
