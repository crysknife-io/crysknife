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
import java.util.List;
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

  /**
   * Type-use annotations, such as constraints, are part of the types of the signature. On JDK 21
   * {@code TypeMirror.toString()} writes two of them with a comma between, which is no Java. The
   * intercepted subclass of {@code Bean} and the proxy of {@code Scoped}, a
   * {@code @CircularDependency}, repeat the signatures.
   */
  private static final Map<String, String> TYPE_USE = Map.of("A", "package test.q;\n"
      + "import java.lang.annotation.*;\n"
      + "@Target(ElementType.TYPE_USE) @Retention(RetentionPolicy.RUNTIME)\n"
      + "public @interface A {}\n", "B", "package test.q;\n"
      + "import java.lang.annotation.*;\n"
      + "@Target(ElementType.TYPE_USE) @Retention(RetentionPolicy.RUNTIME)\n"
      + "public @interface B { int min() default 0; }\n", "Bean", "package test.q;\n"
      + "import java.io.IOException;\n"
      + "import java.util.List;\n"
      + "import java.util.Map;\n"
      + "@test.i.Traced @jakarta.enterprise.context.Dependent public class Bean {\n"
      + "  public static class Inner {}\n"
      + "  public @A @B(min = 2) String text(@A @B(min = 1) String name) { return name; }\n"
      + "  public @A @B int count(@A @B int min, @A @B Integer max) { return min; }\n"
      + "  public Bean.@A @B Inner nested(Bean.@A @B Inner inner) { return inner; }\n"
      + "  public List<@A @B String> list(Map<@A @B String, ? extends @A @B Number> map) {\n"
      + "    return null;\n"
      + "  }\n"
      + "  public @A @B String @A @B [] array(@A @B int @A [] @B [] matrix) { return null; }\n"
      + "  public <E extends @A @B Comparable<@A E>> @A E max(List<? super @A @B E> list) {\n"
      + "    return null;\n"
      + "  }\n"
      + "  public void fail() throws @A @B IOException {}\n"
      + "  @jakarta.inject.Inject public Scoped scoped;\n"
      + "}\n", "Scoped", "package test.q;\n"
      + "import java.util.List;\n"
      + "@io.crysknife.annotation.CircularDependency\n"
      + "@jakarta.enterprise.context.ApplicationScoped public class Scoped {\n"
      + "  public @A @B String text(@A @B(min = 1) String name, @A @B int @A [] counts) {\n"
      + "    return name;\n"
      + "  }\n"
      + "  public <E extends @A @B Comparable<@A E>> @A E max(List<? super @A @B E> list) {\n"
      + "    return null;\n"
      + "  }\n"
      + "  public boolean equals(@A @B Object other) { return this == other; }\n"
      + "  public int hashCode() { return 1; }\n"
      + "}\n");

  @Test
  public void typeUseAnnotationsInSignaturesOnJ2cl() throws IOException {
    assertCompiles(compileOn("j2cl", TYPE_USE));
  }

  @Test
  public void typeUseAnnotationsInSignaturesOnJre() throws IOException {
    assertCompiles(compileOn("jre", TYPE_USE));
  }

  @Test
  public void typeUseAnnotationsInSignaturesOnGwt2() throws IOException {
    assertCompiles(compileOn("gwt2", TYPE_USE));
  }

  /**
   * Errors other than unresolved platform classes, which this class path lacks: javaemul (J2CL),
   * GWT and AspectJ (the JRE platform's aspects).
   */
  private static void assertCompiles(Result result) {
    List<String> errors = result.errors.stream()
        .filter(e -> !e.contains("javaemul.internal") && !e.contains("com.google.gwt")
            && !e.contains("io.crysknife.client.internal.gwt2") && !e.contains("org.aspectj")
            && !e.matches("(?s)cannot find symbol\\s+symbol: +class (Aspect|Before|JoinPoint)\\b.*"))
        .collect(java.util.stream.Collectors.toList());
    assertTrue(errors.toString(), errors.isEmpty());
  }

  private static Result compileOn(String platform, Map<String, String> beans)
      throws IOException {
    Map<String, String> sources = new HashMap<>(Map.of("test/i/App", APP.replace(
        "@Inject public Bean bean;", "@Inject public test.q.Bean bean;"), "test/i/Traced", BINDING,
        "test/i/TracingInterceptor", INTERCEPTOR));
    sources.putAll(beans);
    return ProcessorTestCompiler.compileAllWithOptions(sources,
        List.of("-Acrysknife.platform=" + platform));
  }

  private static Result compile(Map<String, String> beans) throws IOException {
    Map<String, String> sources = new HashMap<>(Map.of("App", APP, "Traced", BINDING,
        "TracingInterceptor", INTERCEPTOR));
    sources.putAll(beans);
    return ProcessorTestCompiler.compileAll(sources);
  }
}
