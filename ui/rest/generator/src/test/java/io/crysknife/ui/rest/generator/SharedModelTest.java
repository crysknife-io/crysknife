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

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** Two REST interfaces that use the same model type: its JSON mapper is written once. */
public class SharedModelTest {

  private static final String ITEM = "package test.q;\n"
      + "public class Item {\n"
      + "  private String name;\n"
      + "  private Part part;\n"
      + "  public String getName() { return name; }\n"
      + "  public void setName(String name) { this.name = name; }\n"
      + "  public Part getPart() { return part; }\n"
      + "  public void setPart(Part part) { this.part = part; }\n"
      + "}\n";

  private static final String PART = "package test.q;\n"
      + "public class Part {\n"
      + "  private String id;\n"
      + "  public String getId() { return id; }\n"
      + "  public void setId(String id) { this.id = id; }\n"
      + "}\n";

  private static final Map<String, String> SOURCES = Map.of(
      "App", "package test.q;\n"
          + "import jakarta.inject.Inject;\n"
          + "import io.crysknife.annotation.Application;\n"
          + "import org.treblereel.gwt.rest.client.Caller;\n"
          + "@Application public class App {\n"
          + "  @Inject public Caller<Items> items;\n"
          + "  @Inject public Caller<Parts> parts;\n"
          + "}\n",
      "Items", "package test.q;\n"
          + "import jakarta.ws.rs.*;\n"
          + "@Path(\"/items\") public interface Items {\n"
          + "  @GET @Produces(\"application/json\") Item first();\n}\n",
      // Part again, as a type of its own and inside Item
      "Parts", "package test.q;\n"
          + "import jakarta.ws.rs.*;\n"
          + "@Path(\"/parts\") public interface Parts {\n"
          + "  @GET @Produces(\"application/json\") Part first();\n"
          + "  @GET @Path(\"/owner\") @Produces(\"application/json\") Item owner();\n}\n",
      "Item", ITEM,
      "Part", PART);

  @Test
  public void sharedModelTypeGetsOneMapper() throws IOException {
    Path out = Files.createTempDirectory("crysknife-rest-shared-model");
    // an empty source path keeps javac from compiling the .java files shipped in the jars
    Path noSources = Files.createTempDirectory("crysknife-rest-shared-model-src");
    List<JavaFileObject> units = SOURCES.entrySet().stream()
        .map(e -> new Source("test/q/" + e.getKey() + ".java", e.getValue()))
        .collect(Collectors.toList());
    JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
    DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
    JavaCompiler.CompilationTask task = compiler.getTask(null, null, diagnostics,
        Arrays.asList("-proc:only", "-s", out.toString(), "-d", out.toString(), "-sourcepath",
            noSources.toString(), "-classpath", System.getProperty("java.class.path")),
        null, units);
    task.setProcessors(List.of(new ApplicationProcessor(), new AfterBurnFactoryProcessor(),
        new BeanManagerGeneratorProcessor()));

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

    List<String> generated;
    try (Stream<Path> files = Files.walk(out)) {
      generated = files.map(p -> p.getFileName().toString()).collect(Collectors.toList());
    }
    assertTrue(generated.toString(), generated.contains("Items_RestCaller.java"));
    assertTrue(generated.toString(), generated.contains("Parts_RestCaller.java"));
    assertEquals(1, count(generated, "Item_JsonMapperImpl.java"));
    assertEquals(1, count(generated, "Part_JsonMapperImpl.java"));
  }

  private static long count(List<String> files, String name) {
    return files.stream().filter(name::equals).count();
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
