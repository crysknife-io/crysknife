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
package io.crysknife.ui.websocket.generator;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.SimpleJavaFileObject;
import javax.tools.ToolProvider;

import io.crysknife.AfterBurnFactoryProcessor;
import io.crysknife.ApplicationProcessor;
import io.crysknife.BeanManagerGeneratorProcessor;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Compile-time checks of the callback methods of a {@code @ClientEndpoint}. The processor runs
 * over in-memory sources of package {@code test.q}; generated sources are not compiled.
 */
public class WebSocketEndpointGeneratorTest {

  private static final String IMPORTS = "package test.q;\n"
      + "import jakarta.inject.Inject;\n"
      + "import jakarta.inject.Singleton;\n"
      + "import jakarta.websocket.*;\n"
      + "import io.crysknife.annotation.Application;\n";

  private static final String APP =
      IMPORTS + "@Application public class App { @Inject public Endpoint endpoint; }\n";

  private static String endpoint(String members) {
    return IMPORTS + "@ClientEndpoint @Singleton public class Endpoint extends Base {\n" + members
        + "}\n";
  }

  private static Result process(String endpoint, String baseMembers) {
    Map<String, String> sources = new HashMap<>();
    sources.put("App", APP);
    sources.put("Base", IMPORTS + "public class Base {\n" + baseMembers + "}\n");
    sources.put("Endpoint", endpoint);
    return compile(sources);
  }

  private static void assertReported(Result result, String message) {
    assertFalse(result.toString(), result.success);
    assertTrue(result.toString(), (result.failure + result.errors).contains(message));
  }

  @Test
  public void callbacksThatAreNotPrivateAreCalled() {
    Result result = process(endpoint("  @OnOpen public void opened(Session session) {}\n"
        + "  @OnMessage void message(String text) {}\n"
        + "  @OnClose protected void closed(CloseReason reason) {}\n"), "");
    assertTrue(result.toString(), result.success);
    assertTrue(result.generated, result.generated.contains("delegate.opened(session);"));
    assertTrue(result.generated, result.generated.contains("delegate.message(message);"));
    assertTrue(result.generated, result.generated.contains("delegate.closed(closeReason);"));
  }

  @Test
  public void privateOnOpenIsReported() {
    assertReported(process(endpoint("  @OnOpen private void opened(Session session) {}\n"), ""),
        "@OnOpen method opened in test.q.Endpoint must not be private");
  }

  @Test
  public void privateOnMessageIsReported() {
    assertReported(process(endpoint("  @OnMessage private void message(String text) {}\n"), ""),
        "@OnMessage method message in test.q.Endpoint must not be private");
  }

  @Test
  public void privateOnCloseIsReported() {
    assertReported(process(endpoint("  @OnClose private void closed(CloseReason reason) {}\n"), ""),
        "@OnClose method closed in test.q.Endpoint must not be private");
  }

  @Test
  public void privateOnErrorIsReported() {
    assertReported(process(endpoint("  @OnError private void failed(Throwable error) {}\n"), ""),
        "@OnError method failed in test.q.Endpoint must not be private");
  }

  /** A private callback of a superclass is not inherited: it would never be called. */
  @Test
  public void privateCallbackOfSuperclassIsReported() {
    assertReported(process(endpoint(""), "  @OnOpen private void opened(Session session) {}\n"),
        "@OnOpen method opened in test.q.Base must not be private");
  }

  private static Result compile(Map<String, String> sources) {
    try {
      JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
      DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
      Path out = Files.createTempDirectory("crysknife-websocket-test");
      // an empty source path keeps javac from compiling the .java files shipped in J2CL jars
      Path noSources = Files.createTempDirectory("crysknife-websocket-test-src");
      List<JavaFileObject> units = sources.entrySet().stream()
          .map(e -> new Source("test/q/" + e.getKey() + ".java", e.getValue()))
          .collect(Collectors.toList());
      List<String> options = new ArrayList<>(Arrays.asList("-proc:only", "-s", out.toString(),
          "-d", out.toString(), "-sourcepath", noSources.toString(), "-classpath",
          System.getProperty("java.class.path")));
      JavaCompiler.CompilationTask task =
          compiler.getTask(null, null, diagnostics, options, null, units);
      task.setProcessors(List.of(new ApplicationProcessor(), new AfterBurnFactoryProcessor(),
          new BeanManagerGeneratorProcessor()));
      boolean success;
      String failure = "";
      try {
        success = task.call();
      } catch (RuntimeException e) {
        success = false;
        Throwable cause = e.getCause() != null ? e.getCause() : e;
        failure = cause.getClass().getName() + ": " + cause.getMessage();
      }
      List<String> errors = diagnostics.getDiagnostics().stream()
          .filter(d -> d.getKind() == Diagnostic.Kind.ERROR).map(d -> d.getMessage(null))
          .collect(Collectors.toList());
      String generated;
      try (Stream<Path> files = Files.walk(out)) {
        generated = files.filter(p -> p.toString().endsWith("_WebSocketEndpoint.java")).map(p -> {
          try {
            return Files.readString(p);
          } catch (IOException e) {
            throw new UncheckedIOException(e);
          }
        }).collect(Collectors.joining("\n"));
      }
      return new Result(success, errors, failure, generated);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  private static final class Result {
    final boolean success;
    final List<String> errors;
    final String failure;
    final String generated;

    private Result(boolean success, List<String> errors, String failure, String generated) {
      this.success = success;
      this.errors = errors;
      this.failure = failure;
      this.generated = generated;
    }

    @Override
    public String toString() {
      return "success=" + success + "\nfailure=" + failure + "\nerrors=" + errors + "\n"
          + generated;
    }
  }

  private static final class Source extends SimpleJavaFileObject {
    private final String code;

    private Source(String path, String code) {
      super(URI.create("string:///" + path), Kind.SOURCE);
      this.code = code;
    }

    @Override
    public CharSequence getCharContent(boolean ignoreEncodingErrors) {
      return code;
    }
  }
}
