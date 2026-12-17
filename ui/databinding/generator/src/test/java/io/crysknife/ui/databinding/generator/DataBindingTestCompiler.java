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
package io.crysknife.ui.databinding.generator;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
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

/**
 * Runs the Crysknife processors, with the data binding generators found on the classpath, over
 * in-memory sources of package {@code test.q}. Generated sources are not compiled.
 */
final class DataBindingTestCompiler {

  private DataBindingTestCompiler() {}

  static Result process(Map<String, String> sources) {
    return process(sources, Map.of(), List.of());
  }

  /** Runs the processors generating for the given platform ({@code -Acrysknife.platform}). */
  static Result processForPlatform(Map<String, String> sources, String platform) {
    return process(sources, Map.of(), List.of("-Acrysknife.platform=" + platform));
  }

  /**
   * Runs the processors over the sources, with the library sources compiled beforehand (without
   * processors) to classes on the class path and the processor path, as a jar dependency of the
   * application is.
   */
  static Result process(Map<String, String> sources, Map<String, String> library) {
    return process(sources, library, List.of());
  }

  private static Result process(Map<String, String> sources, Map<String, String> library,
      List<String> extraOptions) {
    try {
      JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
      DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
      Path out = Files.createTempDirectory("crysknife-databinding-test");
      // an empty source path keeps javac from compiling the .java files shipped in J2CL jars
      Path noSources = Files.createTempDirectory("crysknife-databinding-test-src");
      String classpath = System.getProperty("java.class.path");
      Path classes = null;
      if (!library.isEmpty()) {
        classes = Files.createTempDirectory("crysknife-databinding-test-lib");
        List<String> libraryOptions = Arrays.asList("-proc:none", "-d", classes.toString(),
            "-sourcepath", noSources.toString(), "-classpath", classpath);
        if (!compiler.getTask(null, null, diagnostics, libraryOptions, null, units(library))
            .call()) {
          throw new IllegalStateException("library does not compile: "
              + diagnostics.getDiagnostics());
        }
        classpath += File.pathSeparator + classes;
      }
      List<String> options = new ArrayList<>(Arrays.asList("-proc:only", "-s", out.toString(),
          "-d", out.toString(), "-sourcepath", noSources.toString(), "-classpath", classpath));
      options.addAll(extraOptions);
      JavaCompiler.CompilationTask task =
          compiler.getTask(null, null, diagnostics, options, null, units(sources));
      task.setProcessors(List.of(new ApplicationProcessor(), new AfterBurnFactoryProcessor(),
          new BeanManagerGeneratorProcessor()));
      boolean success;
      String failure = "";
      Thread thread = Thread.currentThread();
      ClassLoader previous = thread.getContextClassLoader();
      // the class path scan reads the processor's class loaders: the library is on the processor
      // path
      try (URLClassLoader processorPath =
          new URLClassLoader(classes == null ? new URL[0] : new URL[] {classes.toUri().toURL()},
              previous)) {
        thread.setContextClassLoader(processorPath);
        success = task.call();
      } catch (RuntimeException e) {
        success = false;
        Throwable cause = e.getCause() != null ? e.getCause() : e;
        failure = cause.getClass().getName() + ": " + cause.getMessage();
      } finally {
        thread.setContextClassLoader(previous);
      }
      List<String> errors = diagnostics.getDiagnostics().stream()
          .filter(d -> d.getKind() == Diagnostic.Kind.ERROR).map(d -> d.getMessage(null))
          .collect(Collectors.toList());
      List<String> notes = diagnostics.getDiagnostics().stream()
          .filter(d -> d.getKind() == Diagnostic.Kind.NOTE).map(d -> d.getMessage(null))
          .collect(Collectors.toList());
      return new Result(success, errors, notes, failure, out);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  private static List<JavaFileObject> units(Map<String, String> sources) {
    return sources.entrySet().stream()
        .map(e -> new Source("test/q/" + e.getKey() + ".java", e.getValue()))
        .collect(Collectors.toList());
  }

  static final class Result {
    final boolean success;
    final List<String> errors;
    final List<String> notes;
    final String failure;
    private final Path out;

    private Result(boolean success, List<String> errors, List<String> notes, String failure,
        Path out) {
      this.success = success;
      this.errors = errors;
      this.notes = notes;
      this.failure = failure;
      this.out = out;
    }

    boolean hasNote(String fragment) {
      return notes.stream().anyMatch(n -> n.contains(fragment));
    }

    /** All generated Java sources concatenated, for asserting on emitted code. */
    String generatedSources() {
      try (Stream<Path> files = Files.walk(out)) {
        return files.filter(p -> p.toString().endsWith(".java")).map(p -> {
          try {
            return Files.readString(p);
          } catch (IOException e) {
            throw new UncheckedIOException(e);
          }
        }).collect(Collectors.joining("\n"));
      } catch (IOException e) {
        throw new UncheckedIOException(e);
      }
    }

    boolean hasError(String fragment) {
      return errors.stream().anyMatch(e -> e.contains(fragment)) || failure.contains(fragment);
    }

    @Override
    public String toString() {
      return "success=" + success + "\nfailure=" + failure + "\nerrors=" + errors;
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
