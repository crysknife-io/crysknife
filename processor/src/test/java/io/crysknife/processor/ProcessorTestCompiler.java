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
import java.net.URI;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.SimpleJavaFileObject;
import javax.tools.ToolProvider;

import io.crysknife.ApplicationProcessor;

/**
 * Runs {@link ApplicationProcessor} over in-memory sources of package {@code test.q}
 * ({@code -proc:only}) and collects the reported errors and warnings. A source whose key contains
 * a {@code /} is taken as the path of a class outside {@code test.q}.
 */
final class ProcessorTestCompiler {

  private ProcessorTestCompiler() {}

  static Result compile(Map<String, String> sources) throws IOException {
    return compile(sources, List.of(new ApplicationProcessor()));
  }

  /** Runs {@link ApplicationProcessor} with extra javac options, e.g. {@code -Akey=value}. */
  static Result compileWithOptions(Map<String, String> sources, List<String> javacOptions)
      throws IOException {
    return compile(sources, List.of(new ApplicationProcessor()),
        System.getProperty("java.class.path"), null, javacOptions);
  }

  /** Runs only the given processor, e.g. one that hands the compiler's model to a test. */
  static Result compileWithProcessor(Map<String, String> sources,
      javax.annotation.processing.Processor processor) throws IOException {
    return compile(sources, List.of(processor));
  }

  /** Runs every crysknife processor with extra javac options, e.g. {@code -Akey=value}. */
  static Result compileAllWithOptions(Map<String, String> sources, List<String> javacOptions)
      throws IOException {
    return compile(sources, List.of(new ApplicationProcessor(),
        new io.crysknife.AfterBurnFactoryProcessor(), new io.crysknife.BeanManagerGeneratorProcessor()),
        System.getProperty("java.class.path"), null, javacOptions);
  }

  /** Runs every crysknife processor, the bean manager's included. */
  static Result compileAll(Map<String, String> sources) throws IOException {
    return compile(sources, List.of(new ApplicationProcessor(),
        new io.crysknife.AfterBurnFactoryProcessor(), new io.crysknife.BeanManagerGeneratorProcessor()));
  }

  /**
   * Compiles the headers first and puts them on the class path before the classes of the same
   * name, so that the compiler's model of those classes differs from what the class path scan
   * finds, as it does under Turbine. The keys of the headers are paths, e.g. {@code a/b/Base}.
   */
  static Result compileWithHeaders(Map<String, String> sources, Map<String, String> headers)
      throws IOException {
    Path dir = Files.createTempDirectory("crysknife-processor-test-headers");
    JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
    List<JavaFileObject> units = headers.entrySet().stream()
        .map(e -> new Source(e.getKey() + ".java", e.getValue())).collect(Collectors.toList());
    List<String> options = Arrays.asList("-proc:none", "-d", dir.toString(), "-classpath",
        System.getProperty("java.class.path"));
    if (!compiler.getTask(null, null, null, options, null, units).call()) {
      throw new IllegalStateException("The headers do not compile: " + headers.keySet());
    }
    return compile(sources, List.of(new ApplicationProcessor()),
        dir + java.io.File.pathSeparator + System.getProperty("java.class.path"), null,
        List.of());
  }

  /**
   * Runs every crysknife processor over the sources, with the library sources compiled
   * beforehand (without processors) to classes on the class path and the processor path, as a jar
   * dependency of the application is.
   */
  static Result compileAllWithLibrary(Map<String, String> sources, Map<String, String> library)
      throws IOException {
    Path classes = Files.createTempDirectory("crysknife-processor-test-lib");
    JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
    DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
    List<String> options = Arrays.asList("-proc:none", "-d", classes.toString(), "-classpath",
        System.getProperty("java.class.path"));
    if (!compiler.getTask(null, null, diagnostics, options, null, units(library)).call()) {
      throw new IllegalStateException("library does not compile: " + diagnostics.getDiagnostics());
    }
    return compile(sources, List.of(new ApplicationProcessor(),
        new io.crysknife.AfterBurnFactoryProcessor(), new io.crysknife.BeanManagerGeneratorProcessor()),
        System.getProperty("java.class.path") + java.io.File.pathSeparator + classes, classes,
        List.of());
  }

  private static Result compile(Map<String, String> sources,
      List<? extends javax.annotation.processing.Processor> processors) throws IOException {
    return compile(sources, processors, System.getProperty("java.class.path"), null, List.of());
  }

  private static List<JavaFileObject> units(Map<String, String> sources) {
    return sources.entrySet().stream()
        .map(e -> new Source((e.getKey().contains("/") ? "" : "test/q/") + e.getKey() + ".java",
            e.getValue()))
        .collect(Collectors.toList());
  }

  /** {@code library}, if not null, is also on the processor path, where the class path scan looks. */
  private static Result compile(Map<String, String> sources,
      List<? extends javax.annotation.processing.Processor> processors, String classpath,
      Path library, List<String> javacOptions) throws IOException {
    JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
    DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
    Path out = Files.createTempDirectory("crysknife-processor-test");

    List<String> options = new ArrayList<>(Arrays.asList("-proc:only", "-s", out.toString(), "-d",
        out.toString(), "-classpath", classpath));
    options.addAll(javacOptions);

    JavaCompiler.CompilationTask task =
        compiler.getTask(null, null, diagnostics, options, null, units(sources));
    task.setProcessors(processors);

    boolean success;
    String failure = "";
    Thread thread = Thread.currentThread();
    ClassLoader previous = thread.getContextClassLoader();
    // the class path scan reads the processor's class loaders: the library is on the processor path
    URLClassLoader processorPath = library == null ? null
        : new URLClassLoader(new URL[] {library.toUri().toURL()}, previous);
    try {
      if (processorPath != null) {
        thread.setContextClassLoader(processorPath);
      }
      success = task.call();
    } catch (RuntimeException e) {
      // the processor aborts generation by throwing once it has reported its errors
      success = false;
      failure = String.valueOf(e.getCause() != null ? e.getCause() : e);
    } finally {
      thread.setContextClassLoader(previous);
      if (processorPath != null) {
        processorPath.close();
      }
    }
    List<String> errors = diagnostics.getDiagnostics().stream()
        .filter(d -> d.getKind() == Diagnostic.Kind.ERROR).map(d -> d.getMessage(null))
        .collect(Collectors.toList());
    List<String> warnings = diagnostics.getDiagnostics().stream()
        .filter(d -> d.getKind() == Diagnostic.Kind.WARNING
            || d.getKind() == Diagnostic.Kind.MANDATORY_WARNING)
        .map(d -> d.getMessage(null)).collect(Collectors.toList());
    List<String> notes = diagnostics.getDiagnostics().stream()
        .filter(d -> d.getKind() == Diagnostic.Kind.NOTE).map(d -> d.getMessage(null))
        .collect(Collectors.toList());
    return new Result(success, errors, warnings, notes, failure, out);
  }

  static final class Result {
    final boolean success;
    final List<String> errors;
    final List<String> warnings;
    final List<String> notes;
    final String failure;
    private final Path out;

    private Result(boolean success, List<String> errors, List<String> warnings,
        List<String> notes, String failure, Path out) {
      this.success = success;
      this.errors = errors;
      this.warnings = warnings;
      this.notes = notes;
      this.failure = failure;
      this.out = out;
    }

    /** A generated source, by its path relative to the source output, e.g. {@code a/B.java}. */
    String generated(String path) throws IOException {
      return Files.readString(out.resolve(path));
    }

    boolean hasWarning(String fragment) {
      return warnings.stream().anyMatch(w -> w.contains(fragment));
    }

    /** The source output directory. */
    Path outDir() {
      return out;
    }

    boolean hasNote(String fragment) {
      return notes.stream().anyMatch(n -> n.contains(fragment));
    }

    boolean hasError(String fragment) {
      return errors.stream().anyMatch(e -> e.contains(fragment));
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
