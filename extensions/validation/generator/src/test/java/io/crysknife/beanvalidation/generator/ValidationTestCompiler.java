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

package io.crysknife.beanvalidation.generator;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.SimpleJavaFileObject;
import javax.tools.ToolProvider;

import io.crysknife.AfterBurnFactoryProcessor;
import io.crysknife.ApplicationProcessor;
import io.crysknife.BeanManagerGeneratorProcessor;
import org.treblereel.gwt.jakarta.validation.processor.ValidationProcessor;

/**
 * Runs the Crysknife processors (with the method validation generator found on the classpath)
 * and validation-impl's {@link ValidationProcessor}, as an application's processor path does,
 * over in-memory sources of package {@code test.v}. Generated sources are not compiled.
 */
final class ValidationTestCompiler {

  private ValidationTestCompiler() {}

  static Result process(Map<String, String> sources, String platform) {
    try {
      JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
      DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
      Path out = Files.createTempDirectory("crysknife-validation-test");
      // an empty source path keeps javac from compiling the .java files shipped in J2CL jars
      Path noSources = Files.createTempDirectory("crysknife-validation-test-src");
      List<JavaFileObject> units = sources.entrySet().stream()
          .map(e -> new Source("test/v/" + e.getKey() + ".java", e.getValue()))
          .collect(Collectors.toList());
      List<String> options = new ArrayList<>(List.of("-s", out.toString(), "-d", out.toString(),
          "-sourcepath", noSources.toString(), "-classpath", System.getProperty("java.class.path"),
          "-proc:only", "-Acrysknife.platform=" + platform));

      JavaCompiler.CompilationTask task =
          compiler.getTask(null, null, diagnostics, options, null, units);
      task.setProcessors(List.of(new ApplicationProcessor(), new AfterBurnFactoryProcessor(),
          new BeanManagerGeneratorProcessor(), new ValidationProcessor()));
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
      return new Result(success, errors, failure, out);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  static final class Result {
    final boolean success;
    final List<String> errors;
    final String failure;
    private final Path out;

    private Result(boolean success, List<String> errors, String failure, Path out) {
      this.success = success;
      this.errors = errors;
      this.failure = failure;
      this.out = out;
    }

    /** A generated source by its class name, e.g. {@code test.v.OrderValidator}, or null. */
    String generated(String className) {
      try {
        Path file = out.resolve(className.replace('.', '/') + ".java");
        return Files.exists(file) ? Files.readString(file) : null;
      } catch (IOException e) {
        throw new UncheckedIOException(e);
      }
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
