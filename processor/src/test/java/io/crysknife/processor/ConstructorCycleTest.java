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
 * A cycle of beans that need each other to be constructed is a definition error, unless every bean
 * of the cycle is a {@code @CircularDependency}. Field injection and {@code Instance<T>} are lazy,
 * so they do not close a cycle.
 */
public class ConstructorCycleTest {

  private static final String SCOPED = "@jakarta.enterprise.context.ApplicationScoped ";
  private static final String CIRCULAR = "@io.crysknife.annotation.CircularDependency ";
  private static final String DEPENDENT = "@jakarta.enterprise.context.Dependent ";
  private static final String INJECT = "@jakarta.inject.Inject ";

  @Test
  public void constructorCycleIsAnError() throws IOException {
    Result result = compile("A", ctor(SCOPED, "A", "B"), ctor(SCOPED, "B", "A"));

    assertFalse(result.success);
    assertEquals(result.errors.toString(), 1, cycleErrors(result));
    assertTrue(result.errors.toString(),
        result.hasError("Circular dependency between constructors: test.q.A -> test.q.B -> test.q.A"));
  }

  @Test
  public void constructorCycleOfCircularDependenciesIsAccepted() throws IOException {
    Result result = compile("A", ctor(SCOPED + CIRCULAR, "A", "B"),
        ctor(SCOPED + CIRCULAR, "B", "A"));

    assertEquals(result.errors.toString(), 0, cycleErrors(result));
  }

  @Test
  public void cycleWithOneCircularDependencyIsAnError() throws IOException {
    Result result = compile("A", ctor(SCOPED + CIRCULAR, "A", "B"), ctor(SCOPED, "B", "A"));

    assertTrue(result.errors.toString(), result.hasError(
        "Circular dependency between constructors: test.q.A -> test.q.B -> test.q.A"));
    assertTrue(result.errors.toString(), result.hasError("test.q.B is not"));
  }

  @Test
  public void fieldCycleIsAccepted() throws IOException {
    Result result = compile("A", field(SCOPED, "A", "B"), field(SCOPED, "B", "A"));

    assertEquals(result.errors.toString(), 0, cycleErrors(result));
  }

  @Test
  public void constructorAndFieldCycleIsAccepted() throws IOException {
    Result result = compile("A", ctor(SCOPED, "A", "B"), field(SCOPED, "B", "A"));

    assertEquals(result.errors.toString(), 0, cycleErrors(result));
  }

  @Test
  public void fieldSelfInjectionIsAccepted() throws IOException {
    Result result = compile("A", field(SCOPED, "A", "A"));

    assertEquals(result.errors.toString(), 0, cycleErrors(result));
  }

  @Test
  public void constructorSelfInjectionIsAnError() throws IOException {
    Result result = compile("A", ctor(SCOPED, "A", "A"));

    assertTrue(result.errors.toString(), result.hasError(
        "Circular dependency between constructors: test.q.A -> test.q.A"));
  }

  @Test
  public void constructorCycleThroughInstanceIsAccepted() throws IOException {
    Result result = compile("A", ctor(SCOPED, "A", "jakarta.enterprise.inject.Instance<B>"),
        ctor(SCOPED, "B", "A"));

    assertEquals(result.errors.toString(), 0, cycleErrors(result));
  }

  @Test
  public void constructorCycleThroughInterfaceIsAnError() throws IOException {
    Result result = compile("A", ctor(SCOPED, "A", "IB"),
        "package test.q; public interface IB {}",
        "package test.q; " + SCOPED + "public class B implements IB { " + INJECT
            + "public B(A a) {} }");

    assertTrue(result.errors.toString(), result.hasError(
        "Circular dependency between constructors: test.q.A -> test.q.B -> test.q.A"));
  }

  @Test
  public void cycleOfThreeBeansIsReportedWithItsPath() throws IOException {
    Result result = compile("A", ctor(SCOPED, "A", "B"), ctor(SCOPED, "B", "C"),
        ctor(SCOPED, "C", "A"));

    assertTrue(result.errors.toString(), result.hasError(
        "Circular dependency between constructors: test.q.A -> test.q.B -> test.q.C -> test.q.A"));
  }

  @Test
  public void everyCycleIsReported() throws IOException {
    Map<String, String> sources = new HashMap<>();
    sources.put("App", "package test.q; @io.crysknife.annotation.Application public class App { "
        + INJECT + "public A a; " + INJECT + "public C c; }");
    put(sources, ctor(SCOPED, "A", "B"), ctor(SCOPED, "B", "A"), ctor(SCOPED, "C", "D"),
        ctor(SCOPED, "D", "C"));
    Result result = ProcessorTestCompiler.compileAll(sources);

    assertEquals(result.errors.toString(), 2, cycleErrors(result));
    assertTrue(result.errors.toString(), result.hasError("test.q.A -> test.q.B -> test.q.A"));
    assertTrue(result.errors.toString(), result.hasError("test.q.C -> test.q.D -> test.q.C"));
  }

  @Test
  public void dependentCycleIsAnErrorEvenWithCircularDependency() throws IOException {
    Result result = compile("A", ctor(DEPENDENT + CIRCULAR, "A", "B"),
        ctor(DEPENDENT + CIRCULAR, "B", "A"));

    assertTrue(result.errors.toString(), result.hasError(
        "Circular dependency between constructors: test.q.A -> test.q.B -> test.q.A"));
  }

  @Test
  public void constructorCycleThroughProducerIsAnError() throws IOException {
    Result result = compile("A", ctor(SCOPED, "A", "Value"),
        "package test.q; public class Value {}",
        "package test.q; " + SCOPED + "public class Factory { " + INJECT
            + "public Factory(A a) {} @jakarta.enterprise.inject.Produces public Value value() {"
            + " return new Value(); } }");

    assertTrue(result.errors.toString(), result.hasError(
        "Circular dependency between constructors: test.q.A -> test.q.Factory -> test.q.A"));
  }

  @Test
  public void staticProducerDoesNotCloseACycle() throws IOException {
    Result result = compile("A", ctor(SCOPED, "A", "Value"),
        "package test.q; public class Value {}",
        "package test.q; " + SCOPED + "public class Factory { " + INJECT
            + "public Factory(A a) {} @jakarta.enterprise.inject.Produces public static Value "
            + "value() { return new Value(); } }");

    assertEquals(result.errors.toString(), 0, cycleErrors(result));
  }

  private static long cycleErrors(Result result) {
    return result.errors.stream().filter(e -> e.contains("Circular dependency")).count();
  }

  private static Result compile(String root, String... beans) throws IOException {
    Map<String, String> sources = new HashMap<>();
    sources.put("App", "package test.q; @io.crysknife.annotation.Application public class App { "
        + INJECT + "public " + root + " root; }");
    put(sources, beans);
    return ProcessorTestCompiler.compileAll(sources);
  }

  private static void put(Map<String, String> sources, String... beans) {
    for (String bean : beans) {
      String name = bean.replaceAll("(?s).*?(?:class|interface) (\\w+).*", "$1");
      sources.put(name, bean);
    }
  }

  private static String ctor(String annotations, String name, String dependency) {
    return "package test.q; " + annotations + "public class " + name + " { " + INJECT + "public "
        + name + "(" + dependency + " d) {} public void m() {} }";
  }

  private static String field(String annotations, String name, String dependency) {
    return "package test.q; " + annotations + "public class " + name + " { " + INJECT + "public "
        + dependency + " d; public void m() {} }";
  }
}
