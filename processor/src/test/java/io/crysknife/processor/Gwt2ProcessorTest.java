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
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import io.crysknife.processor.ProcessorTestCompiler.Result;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** The code generated for GWT2: JSNI accessors and lazy fields keyed by {@code Impl.getNameOf}. */
public class Gwt2ProcessorTest {

  private static final List<String> GWT2 = List.of("-Acrysknife.platform=gwt2");

  /** The application injects the beans: only beans in its graph get factories. */
  private static String app(String... beans) {
    StringBuilder app = new StringBuilder("package test;\n"
        + "@io.crysknife.annotation.Application public class App {\n");
    for (int i = 0; i < beans.length; i++) {
      app.append("  @jakarta.inject.Inject public ").append(beans[i]).append(" bean").append(i)
          .append(";\n");
    }
    return app.append("}\n").toString();
  }

  private static final String DEP = "package test;\n"
      + "@jakarta.enterprise.context.ApplicationScoped public class Dep {}\n";

  private static final String BEAN = "package test;\n"
      + "import jakarta.inject.Inject;\n"
      + "@jakarta.enterprise.context.ApplicationScoped public class Bean {\n"
      + "  @Inject private Dep dep;\n"
      + "  @jakarta.annotation.PostConstruct private void init() {}\n"
      + "}\n";

  private static Result compile(Map<String, String> sources, String... injected)
      throws IOException {
    Map<String, String> all = new HashMap<>(sources);
    all.put("test/App", app(injected));
    Result result = ProcessorTestCompiler.compileAllWithOptions(all, GWT2);
    // jsinterop-base on this classpath does not resolve (javaemul), as in the other tests that run
    // every processor: any other error fails the test
    assertTrue(result.errors + " " + result.failure,
        result.errors.stream().allMatch(e -> e.contains("javaemul.internal")));
    return result;
  }

  @Test
  public void unsupportedGeneratorIsSkippedWithNote() throws IOException {
    io.crysknife.testfixture.J2clOnlyGenerator.registered = false;
    Result result = compile(Map.of("test/Dep", DEP), "Dep");
    String skipped = "io.crysknife.testfixture.J2clOnlyGenerator does not support the gwt2 "
        + "platform, only: j2cl, jre; skipped";
    // a note, not a warning: GWT2 builds stay free of warnings for builds that fail on them
    assertTrue(result.notes.toString(), result.hasNote(skipped));
    assertFalse(result.warnings.toString(), result.hasWarning(skipped));
    assertFalse(io.crysknife.testfixture.J2clOnlyGenerator.registered);
  }

  @Test
  public void lazyFieldUsesGetNameOfAndAccessors() throws IOException {
    Result result = compile(Map.of("test/Dep", DEP, "test/Bean", BEAN), "Bean");

    String factory = result.generated("test/Bean_Factory.java");
    assertTrue(factory, factory.contains(
        "com.google.gwt.core.client.impl.Impl.getNameOf(\"@test.Bean::dep\")"));
    assertTrue(factory, factory.contains("Gwt2OnFieldAccessed"));
    assertTrue(factory, factory.contains("test.Bean_JsniAccess.get_dep"));
    assertTrue(factory, factory.contains("test.Bean_JsniAccess.set_dep"));

    String access = result.generated("test/Bean_JsniAccess.java");
    assertTrue(access, access.contains("return instance.@test.Bean::dep;"));
    assertTrue(access, access.contains("instance.@test.Bean::dep = value;"));
  }

  @Test
  public void privatePostConstructCallsAccessor() throws IOException {
    Result result = compile(Map.of("test/Dep", DEP, "test/Bean", BEAN), "Bean");

    String factory = result.generated("test/Bean_Factory.java");
    assertTrue(factory, factory.contains("test.Bean_JsniAccess.call_init_0(instance)"));
    String access = result.generated("test/Bean_JsniAccess.java");
    assertTrue(access, access.contains("instance.@test.Bean::init()();"));
  }

  @Test
  public void superclassInOtherPackage() throws IOException {
    Result result = compile(Map.of(
        "test/a/Base", "package test.a;\n"
            + "public abstract class Base {\n"
            + "  @jakarta.annotation.PostConstruct private void init() {}\n"
            + "}\n",
        "test/b/Child", "package test.b;\n"
            + "@jakarta.enterprise.context.ApplicationScoped\n"
            + "public class Child extends test.a.Base {}\n"), "test.b.Child");

    String factory = result.generated("test/b/Child_Factory.java");
    assertTrue(factory, factory.contains("test.a.Base_JsniAccess.call_init_0(instance)"));
    String access = result.generated("test/a/Base_JsniAccess.java");
    assertTrue(access, access.contains("instance.@test.a.Base::init()();"));
  }

  @Test
  public void noJ2clOnlyCodeInGwt2Output() throws IOException {
    Result result = compile(Map.of("test/Dep", DEP, "test/Bean", BEAN), "Bean");

    for (String source : generatedSources(result)) {
      assertFalse(source, source.contains("goog.reflect"));
      assertFalse(source, source.contains("io.crysknife.client.Reflect"));
      assertFalse(source, source.contains("@JsType(isNative"));
      assertFalse(source, source.contains("ProxyBridge"));
    }
  }

  @Test
  public void circularDependencyProxyHasNoBridges() throws IOException {
    Result result = compile(Map.of(
        "test/HasDefault", "package test;\n"
            + "public interface HasDefault<X> {\n"
            + "  default <T> T echo(T t) { return t; }\n"
            + "  default X self(X x) { return x; }\n"
            + "}\n",
        "test/Circular", "package test;\n"
            + "@io.crysknife.annotation.CircularDependency\n"
            + "@jakarta.enterprise.context.ApplicationScoped\n"
            + "public class Circular implements HasDefault<String> {}\n"), "Circular");

    String factory = result.generated("test/Circular_Factory.java");
    assertTrue(factory, factory.contains("ProxyCircular"));
    assertFalse(factory, factory.contains("ProxyBridge.forward"));
  }

  private static List<String> generatedSources(Result result) throws IOException {
    Path root = result.outDir();
    try (Stream<Path> files = Files.walk(root)) {
      return files.filter(f -> f.toString().endsWith(".java")).map(f -> {
        try {
          return Files.readString(f);
        } catch (IOException e) {
          throw new java.io.UncheckedIOException(e);
        }
      }).collect(Collectors.toList());
    }
  }
}
