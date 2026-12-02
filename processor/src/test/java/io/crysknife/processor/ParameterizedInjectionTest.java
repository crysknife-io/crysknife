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
import static org.junit.Assert.assertTrue;

/**
 * Jakarta CDI typesafe resolution for injection points whose type is a parameterized interface or
 * abstract class: a bean matches if it is assignable to the parameterized type (CDI 2.0, section
 * 5.2.4), on fields and constructor parameters alike; anything but exactly one match fails the
 * build.
 */
public class ParameterizedInjectionTest {

  private static final String STORE = "package test.q;\n"
      + "public interface Store<T> {}\n";

  private static final String APP = "package test.q;\n"
      + "import jakarta.inject.Inject;\n"
      + "import io.crysknife.annotation.Application;\n"
      + "@Application public class App { @Inject public Holder holder; }\n";

  private static String bean(String declaration) {
    return "package test.q;\n"
        + "import jakarta.enterprise.context.Dependent;\n"
        + "import jakarta.enterprise.inject.Typed;\n"
        + "@Dependent " + declaration + " {}\n";
  }

  private static String fieldHolder(String type) {
    return "package test.q;\n"
        + "import jakarta.enterprise.context.ApplicationScoped;\n"
        + "import jakarta.inject.Inject;\n"
        + "@ApplicationScoped public class Holder { @Inject public " + type + " value; }\n";
  }

  private static String constructorHolder(String type) {
    return "package test.q;\n"
        + "import jakarta.enterprise.context.ApplicationScoped;\n"
        + "import jakarta.inject.Inject;\n"
        + "@ApplicationScoped public class Holder {\n"
        + "  public Holder() {}\n"
        + "  @Inject public Holder(" + type + " value) {}\n"
        + "}\n";
  }

  private static Map<String, String> stores() {
    Map<String, String> sources = new HashMap<>();
    sources.put("Store", STORE);
    sources.put("App", APP);
    sources.put("StringStore", bean("public class StringStore implements Store<String>"));
    sources.put("IntStore", bean("public class IntStore implements Store<Integer>"));
    return sources;
  }

  @Test
  public void constructorParameterResolvesByTypeArgument() throws IOException {
    Map<String, String> sources = stores();
    sources.put("Holder", constructorHolder("Store<String>"));

    assertResolves(ProcessorTestCompiler.compile(sources));
  }

  @Test
  public void fieldResolvesByTypeArgument() throws IOException {
    Map<String, String> sources = stores();
    sources.put("Holder", fieldHolder("Store<Integer>"));

    assertResolves(ProcessorTestCompiler.compile(sources));
  }

  @Test
  public void noAssignableBeanFailsTheBuild() throws IOException {
    Map<String, String> sources = stores();
    sources.put("Holder", fieldHolder("Store<Long>"));
    Result result = ProcessorTestCompiler.compile(sources);

    assertTrue("build must fail", !result.success);
    assertTrue(result.errors.toString(), result.hasError("Unsatisfied dependency"));
    assertTrue(result.errors.toString(), result.hasError("test.q.Store<java.lang.Long>"));
  }

  @Test
  public void singleNonAssignableImplementationIsNotInjected() throws IOException {
    Map<String, String> sources = new HashMap<>();
    sources.put("Store", STORE);
    sources.put("App", APP);
    sources.put("StringStore", bean("public class StringStore implements Store<String>"));
    sources.put("Holder", constructorHolder("Store<Integer>"));
    Result result = ProcessorTestCompiler.compile(sources);

    assertTrue("build must fail", !result.success);
    assertTrue(result.errors.toString(), result.hasError("Unsatisfied dependency"));
  }

  @Test
  public void twoAssignableBeansFailTheBuild() throws IOException {
    Map<String, String> sources = stores();
    sources.put("OtherStringStore",
        bean("public class OtherStringStore implements Store<String>"));
    sources.put("Holder", constructorHolder("Store<String>"));
    Result result = ProcessorTestCompiler.compile(sources);

    assertTrue("build must fail", !result.success);
    assertTrue(result.errors.toString(), result.hasError("Ambiguous dependency"));
    assertTrue(result.errors.toString(), result.hasError("test.q.OtherStringStore"));
    assertTrue(result.errors.toString(), result.hasError("test.q.StringStore"));
  }

  @Test
  public void qualifiedBeanIsNotADefaultCandidate() throws IOException {
    Map<String, String> sources = stores();
    sources.put("Red", "package test.q;\n"
        + "import java.lang.annotation.Retention;\n"
        + "import java.lang.annotation.RetentionPolicy;\n"
        + "import jakarta.inject.Qualifier;\n"
        + "@Qualifier @Retention(RetentionPolicy.RUNTIME) public @interface Red {}\n");
    sources.put("RedStringStore", bean("@Red public class RedStringStore implements Store<String>"));
    sources.put("Holder", fieldHolder("Store<String>"));

    assertResolves(ProcessorTestCompiler.compile(sources));
  }

  @Test
  public void typedRestrictsCandidates() throws IOException {
    Map<String, String> sources = stores();
    sources.put("TypedStringStore", bean(
        "@Typed(TypedStringStore.class) public class TypedStringStore implements Store<String>"));
    sources.put("Holder", fieldHolder("Store<String>"));

    assertResolves(ProcessorTestCompiler.compile(sources));
  }

  @Test
  public void alternativeWinsOverOtherCandidate() throws IOException {
    Map<String, String> sources = stores();
    sources.put("AltStringStore", "package test.q;\n"
        + "import jakarta.enterprise.context.Dependent;\n"
        + "import jakarta.enterprise.inject.Alternative;\n"
        + "@Alternative @Dependent public class AltStringStore implements Store<String> {}\n");
    sources.put("Holder", fieldHolder("Store<String>"));

    assertResolves(ProcessorTestCompiler.compile(sources));
  }

  @Test
  public void genericBeanMatchesAnyTypeArgument() throws IOException {
    Map<String, String> sources = new HashMap<>();
    sources.put("Store", STORE);
    sources.put("App", APP);
    sources.put("IntStore", bean("public class IntStore implements Store<Integer>"));
    sources.put("AnyStore", bean("public class AnyStore<T> implements Store<T>"));
    sources.put("Holder", constructorHolder("Store<String>"));

    assertResolves(ProcessorTestCompiler.compile(sources));
  }

  @Test
  public void severalTypeArgumentsAreMatched() throws IOException {
    Map<String, String> sources = new HashMap<>();
    sources.put("Pair", "package test.q;\npublic interface Pair<A, B> {}\n");
    sources.put("App", APP);
    sources.put("StringInt", bean("public class StringInt implements Pair<String, Integer>"));
    sources.put("IntString", bean("public class IntString implements Pair<Integer, String>"));
    sources.put("Holder", constructorHolder("Pair<Integer, String>"));

    assertResolves(ProcessorTestCompiler.compile(sources));
  }

  @Test
  public void typeVariableResolvedFromSubclass() throws IOException {
    Map<String, String> sources = stores();
    sources.put("AbstractHolder", "package test.q;\n"
        + "import jakarta.inject.Inject;\n"
        + "public abstract class AbstractHolder<T> { @Inject public Store<T> value; }\n");
    sources.put("Holder", "package test.q;\n"
        + "import jakarta.enterprise.context.ApplicationScoped;\n"
        + "@ApplicationScoped public class Holder extends AbstractHolder<String> {}\n");

    assertResolves(ProcessorTestCompiler.compile(sources));
  }

  private static void assertResolves(Result result) {
    assertEquals(result.errors.toString(), 0, result.errors.size());
    assertTrue(result.failure, result.success);
  }
}
