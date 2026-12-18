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

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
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

/** The WebSocket endpoint generator on GWT2: not skipped, and it generates the endpoint. */
public class Gwt2WebSocketGenerationTest {

  private static final String IMPORTS = "package test.q;\n"
      + "import jakarta.inject.Inject;\n"
      + "import jakarta.inject.Singleton;\n"
      + "import jakarta.websocket.*;\n"
      + "import io.crysknife.annotation.Application;\n";

  private static final Map<String, String> SOURCES = Map.of(
      "App", IMPORTS + "@Application public class App { @Inject public Endpoint endpoint; }\n",
      "Endpoint", IMPORTS + "@ClientEndpoint @Singleton public class Endpoint {\n"
          + "  @OnMessage public void message(String text) {}\n}\n");

  @Test
  public void gwt2IsSelected() {
    Result result = compile(SOURCES, "gwt2");
    assertTrue(result.toString(), result.hasNote("GWT2 generation mode"));
  }

  @Test
  public void webSocketEndpointGeneratorIsNotSkipped() {
    Result result = compile(SOURCES, "gwt2");
    assertFalse(result.toString(), result.hasNote("WebSocketEndpointGenerator does not support"));
  }

  @Test
  public void endpointIsGenerated() {
    Result result = compile(SOURCES, "gwt2");
    assertTrue(result.toString(), result.success);
    assertTrue(result.toString(), result.generated.contains("class Endpoint_WebSocketEndpoint"));
  }

  /** The generator on the processor path, its api not on the classpath: the app still builds. */
  @Test
  public void appWithoutWebSocketApiBuilds() {
    String classpath = Arrays.stream(System.getProperty("java.class.path").split(File.pathSeparator))
        .filter(entry -> Stream.of("websocket-api", "websocket/api", "/gwt/jakarta/websocket/").noneMatch(entry::contains))
        .collect(Collectors.joining(File.pathSeparator));
    Result result = compile(Map.of("App", "package test.q;\n"
        + "import io.crysknife.annotation.Application;\n"
        + "@Application public class App {}\n"), "gwt2", classpath);
    assertTrue(result.toString(), result.success);
  }

  static Result compile(Map<String, String> sources, String platform) {
    return compile(sources, platform, System.getProperty("java.class.path"));
  }

  /** Runs the processors on {@code sources} for {@code platform}; collects notes and output. */
  static Result compile(Map<String, String> sources, String platform, String classpath) {
    try {
      JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
      DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
      Path out = Files.createTempDirectory("crysknife-websocket-gwt2-test");
      // an empty source path keeps javac from compiling the .java files shipped in the jars
      Path noSources = Files.createTempDirectory("crysknife-websocket-gwt2-test-src");
      List<JavaFileObject> units = sources.entrySet().stream()
          .map(e -> new Source("test/q/" + e.getKey() + ".java", e.getValue()))
          .collect(Collectors.toList());
      List<String> options = new ArrayList<>(Arrays.asList("-proc:only", "-s", out.toString(),
          "-d", out.toString(), "-sourcepath", noSources.toString(), "-classpath",
          classpath, "-Acrysknife.platform=" + platform));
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
      List<String> notes = diagnostics.getDiagnostics().stream()
          .filter(d -> d.getKind() == Diagnostic.Kind.NOTE).map(d -> d.getMessage(null))
          .collect(Collectors.toList());
      List<String> errors = diagnostics.getDiagnostics().stream()
          .filter(d -> d.getKind() == Diagnostic.Kind.ERROR).map(d -> d.getMessage(null))
          .collect(Collectors.toList());
      String generated;
      try (Stream<Path> files = Files.walk(out)) {
        generated = files.filter(p -> p.toString().endsWith(".java")).map(p -> {
          try {
            return "// " + p.getFileName() + "\n" + Files.readString(p);
          } catch (IOException e) {
            throw new UncheckedIOException(e);
          }
        }).collect(Collectors.joining("\n"));
      }
      return new Result(success, notes, errors, failure, generated);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  static final class Result {
    final boolean success;
    final List<String> notes;
    final List<String> errors;
    final String failure;
    final String generated;

    private Result(boolean success, List<String> notes, List<String> errors, String failure,
        String generated) {
      this.success = success;
      this.notes = notes;
      this.errors = errors;
      this.failure = failure;
      this.generated = generated;
    }

    boolean hasNote(String fragment) {
      return notes.stream().anyMatch(n -> n.contains(fragment));
    }

    @Override
    public String toString() {
      return "success=" + success + "\nfailure=" + failure + "\nerrors=" + errors + "\nnotes="
          + notes;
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
