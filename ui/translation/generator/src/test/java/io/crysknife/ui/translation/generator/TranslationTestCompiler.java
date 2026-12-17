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

package io.crysknife.ui.translation.generator;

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

/**
 * Runs the Crysknife processors (with the translation generator found on the classpath) over
 * in-memory sources of package {@code test.q}.
 */
final class TranslationTestCompiler {

  private TranslationTestCompiler() {}

  /** Runs the processor only; generated sources are not compiled. */
  static Result process(Map<String, String> sources) {
    return run(sources, true);
  }

  /** Runs the processor and compiles everything, generated sources included. */
  static Result compile(Map<String, String> sources) {
    return run(sources, false);
  }

  /**
   * Runs the processor only, with the sources and the given files (such as translation bundles,
   * keyed by path, e.g. {@code test/q/Msgs_ru.properties}) on the source path, where generators
   * look for files next to a source.
   */
  static Result processWithFiles(Map<String, String> sources, Map<String, String> files) {
    return run(sources, true, files);
  }

  /** As {@link #processWithFiles}, with extra javac options, e.g. {@code -Acrysknife.platform=gwt2}. */
  static Result processWithOptions(Map<String, String> sources, Map<String, String> files,
      List<String> javacOptions) {
    return run(sources, true, files, javacOptions);
  }

  private static Result run(Map<String, String> sources, boolean procOnly) {
    return run(sources, procOnly, Map.of());
  }

  private static Result run(Map<String, String> sources, boolean procOnly,
      Map<String, String> files) {
    return run(sources, procOnly, files, List.of());
  }

  private static Result run(Map<String, String> sources, boolean procOnly,
      Map<String, String> files, List<String> javacOptions) {
    try {
      JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
      DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
      Path out = Files.createTempDirectory("crysknife-translation-test");

      List<JavaFileObject> units = sources.entrySet().stream()
          // a key is a class of package test.q, or a path such as test/r/Msgs for another package
          .map(e -> new Source((e.getKey().contains("/") ? "" : "test/q/") + e.getKey() + ".java",
              e.getValue()))
          .collect(Collectors.toList());
      // an empty source path keeps javac from compiling the .java files shipped in J2CL jars
      Path noSources = Files.createTempDirectory("crysknife-translation-test-src");
      if (!files.isEmpty()) {
        for (Map.Entry<String, String> source : sources.entrySet()) {
          String path = (source.getKey().contains("/") ? "" : "test/q/") + source.getKey()
              + ".java";
          write(noSources.resolve(path), source.getValue());
        }
        for (Map.Entry<String, String> file : files.entrySet()) {
          write(noSources.resolve(file.getKey()), file.getValue());
        }
      }
      List<String> options = new ArrayList<>(Arrays.asList("-s", out.toString(), "-d",
          out.toString(), "-sourcepath", noSources.toString(), "-classpath",
          System.getProperty("java.class.path")));
      if (procOnly) {
        options.add("-proc:only");
      }
      // gwt-user is on the test classpath, so detection would pick GWT2: J2CL unless a test says
      if (javacOptions.stream().noneMatch(o -> o.startsWith("-Acrysknife.platform="))) {
        options.add("-Acrysknife.platform=j2cl");
      }
      options.addAll(javacOptions);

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
      String dump = System.getProperty("templates.dump");
      if (dump != null) {
        System.err.println("generated sources in " + out);
      }
      return new Result(success, messages(diagnostics, Diagnostic.Kind.ERROR),
          messages(diagnostics, Diagnostic.Kind.WARNING, Diagnostic.Kind.MANDATORY_WARNING),
          failure, out);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  private static void write(Path path, String content) throws IOException {
    Files.createDirectories(path.getParent());
    Files.writeString(path, content);
  }

  private static List<String> messages(DiagnosticCollector<JavaFileObject> diagnostics,
      Diagnostic.Kind... kinds) {
    List<Diagnostic.Kind> wanted = Arrays.asList(kinds);
    return diagnostics.getDiagnostics().stream().filter(d -> wanted.contains(d.getKind()))
        .map(d -> (d.getSource() != null ? d.getSource().getName() + ": " : "")
            + d.getMessage(null))
        .collect(Collectors.toList());
  }

  static final class Result {
    final boolean success;
    final List<String> errors;
    final List<String> warnings;
    final String failure;
    private final Path out;

    private Result(boolean success, List<String> errors, List<String> warnings, String failure,
        Path out) {
      this.success = success;
      this.errors = errors;
      this.warnings = warnings;
      this.failure = failure;
      this.out = out;
    }

    boolean hasError(String fragment) {
      return errors.stream().anyMatch(e -> e.contains(fragment));
    }

    boolean hasWarning(String fragment) {
      return warnings.stream().anyMatch(e -> e.contains(fragment));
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

    /** Paths of every generated file, relative to the output directory. */
    List<String> generatedPaths() {
      try (Stream<Path> files = Files.walk(out)) {
        return files.filter(Files::isRegularFile).map(p -> out.relativize(p).toString())
            .collect(Collectors.toList());
      } catch (IOException e) {
        throw new UncheckedIOException(e);
      }
    }

    /** A generated file by its path in the output, e.g. {@code a/B.native.js}, or null. */
    String generatedFile(String path) {
      try {
        Path file = out.resolve(path);
        return Files.exists(file) ? Files.readString(file) : null;
      } catch (IOException e) {
        throw new UncheckedIOException(e);
      }
    }

    @Override
    public String toString() {
      return "success=" + success + "\nfailure=" + failure + "\nerrors=" + errors + "\nwarnings="
          + warnings;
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
