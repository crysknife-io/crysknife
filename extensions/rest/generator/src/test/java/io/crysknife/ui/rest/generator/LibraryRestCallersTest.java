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

package io.crysknife.ui.rest.generator;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * A library without {@code @Application} injects {@code Caller<X>} into its beans and gives them a
 * {@code RestConfig} of its own. The library is compiled without the generated classes; the
 * application's pass wires the library's beans and writes the caller and the mappers, once.
 */
public class LibraryRestCallersTest {

  private static final Map<String, String> LIBRARY = Map.of(
      "lib/Item", "package test.lib;\n"
          + "public class Item {\n"
          + "  private String name;\n"
          + "  public String getName() { return name; }\n"
          + "  public void setName(String name) { this.name = name; }\n"
          + "}\n",
      "lib/Items", "package test.lib;\n"
          + "import jakarta.ws.rs.*;\n"
          + "@Path(\"/items\") public interface Items {\n"
          + "  @GET @Produces(\"application/json\") Item first();\n"
          + "  @POST @Consumes(\"application/json\") void save(Item item);\n}\n",
      "lib/LibraryRest", "package test.lib;\n"
          + "import jakarta.enterprise.context.ApplicationScoped;\n"
          + "import jakarta.enterprise.inject.Produces;\n"
          + "import jakarta.inject.Named;\n"
          + "import org.treblereel.gwt.rest.client.RestConfig;\n"
          + "@ApplicationScoped public class LibraryRest {\n"
          + "  @Produces @Named(\"library\") public RestConfig config() {\n"
          + "    return RestConfig.builder().header(\"X-Library\", \"yes\").build();\n"
          + "  }\n"
          + "}\n",
      "lib/ItemStore", "package test.lib;\n"
          + "import jakarta.enterprise.context.ApplicationScoped;\n"
          + "import jakarta.inject.Inject;\n"
          + "import jakarta.inject.Named;\n"
          + "import org.treblereel.gwt.rest.client.Caller;\n"
          + "@ApplicationScoped public class ItemStore {\n"
          + "  @Inject @Named(\"library\") public Caller<Items> items;\n"
          + "}\n");

  private static final Map<String, String> APP = Map.of(
      "app/App", "package test.app;\n"
          + "import jakarta.inject.Inject;\n"
          + "import io.crysknife.annotation.Application;\n"
          + "import org.treblereel.gwt.rest.client.Caller;\n"
          + "@Application(packages = {\"test\"}) public class App {\n"
          + "  @Inject public test.lib.ItemStore store;\n"
          + "  @Inject public Caller<test.lib.Items> items;\n"
          + "}\n");

  @Test
  public void applicationWritesTheCallersOfLibraryBeans() throws IOException {
    Path lib = Files.createTempDirectory("crysknife-rest-lib");
    // no processor has anything to do in a module without @Application
    compile(LIBRARY, lib, System.getProperty("java.class.path"), false);
    assertTrue(files(lib).toString(), files(lib).contains("ItemStore.class"));

    Path app = Files.createTempDirectory("crysknife-rest-app");
    // the class path scan of the processor sees the library, as it does on a processor path
    ClassLoader previous = Thread.currentThread().getContextClassLoader();
    try (URLClassLoader withLibrary =
        new URLClassLoader(new URL[] {lib.toUri().toURL()}, previous)) {
      Thread.currentThread().setContextClassLoader(withLibrary);
      compile(APP, app, lib + File.pathSeparator + System.getProperty("java.class.path"), true);
    } finally {
      Thread.currentThread().setContextClassLoader(previous);
    }
    List<String> appFiles = files(app);
    assertTrue(appFiles.toString(), appFiles.contains("ItemStore_Factory.java"));
    assertEquals(1, appFiles.stream().filter("Items_RestCaller.java"::equals).count());
    assertEquals(1, appFiles.stream().filter("Item_JsonMapperImpl.java"::equals).count());

    String factory = read(app, "ItemStore_Factory.java");
    assertTrue(factory, factory.contains("new test.lib.Items_RestCaller("));
    assertTrue(factory, factory.contains("createNamed(\"library\")"));
  }

  private static void compile(Map<String, String> sources, Path out, String classpath,
      boolean processors) throws IOException {
    // an empty source path keeps javac from compiling the .java files shipped in the jars
    Path noSources = Files.createTempDirectory("crysknife-rest-lib-src");
    List<JavaFileObject> units = sources.entrySet().stream()
        .map(e -> new Source("test/" + e.getKey() + ".java", e.getValue()))
        .collect(Collectors.toList());
    JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
    DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
    List<String> options = new ArrayList<>(List.of("-s", out.toString(), "-d", out.toString(),
        "-sourcepath", noSources.toString(), "-classpath", classpath));
    if (!processors) {
      options.add("-proc:none");
    }
    JavaCompiler.CompilationTask task =
        compiler.getTask(null, null, diagnostics, options, null, units);
    if (processors) {
      task.setProcessors(List.of(new ApplicationProcessor(), new AfterBurnFactoryProcessor(),
          new BeanManagerGeneratorProcessor()));
    }

    boolean success;
    String failure = "";
    try {
      success = task.call();
    } catch (RuntimeException e) {
      success = false;
      failure = String.valueOf(e.getCause() != null ? e.getCause() : e);
    }
    String errors = diagnostics.getDiagnostics().stream()
        .filter(d -> d.getKind() == Diagnostic.Kind.ERROR).map(d -> d.getMessage(null))
        .collect(Collectors.joining("\n"));
    assertTrue(failure + "\n" + errors, success);
  }

  private static String read(Path dir, String name) throws IOException {
    try (Stream<Path> files = Files.walk(dir)) {
      Path file = files.filter(p -> p.getFileName().toString().equals(name)).findFirst()
          .orElseThrow(() -> new AssertionError(name + " was not written"));
      return Files.readString(file);
    }
  }

  private static List<String> files(Path dir) throws IOException {
    try (Stream<Path> files = Files.walk(dir)) {
      return files.map(p -> p.getFileName().toString()).collect(Collectors.toList());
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
