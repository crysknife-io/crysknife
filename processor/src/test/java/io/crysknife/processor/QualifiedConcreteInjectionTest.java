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
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Jakarta CDI typesafe resolution for qualified injection points whose type is a concrete class:
 * the qualifiers must be matched (CDI 2.0, section 5.2), otherwise the dependency is unsatisfied
 * or ambiguous and the build must fail.
 */
public class QualifiedConcreteInjectionTest {

  private static final String RED = "package test.q;\n"
      + "import java.lang.annotation.Retention;\n"
      + "import java.lang.annotation.RetentionPolicy;\n"
      + "import jakarta.inject.Qualifier;\n"
      + "@Qualifier @Retention(RetentionPolicy.RUNTIME)\n"
      + "public @interface Red {}\n";

  private static final String PLAIN = "package test.q;\n"
      + "import jakarta.enterprise.context.Dependent;\n"
      + "@Dependent public class Plain {}\n";

  private static final String APP = "package test.q;\n"
      + "import jakarta.inject.Inject;\n"
      + "import io.crysknife.annotation.Application;\n"
      + "@Application public class App { @Inject public Holder holder; }\n";

  private static final String LEVEL = "package test.q;\n"
      + "import java.lang.annotation.Retention;\n"
      + "import java.lang.annotation.RetentionPolicy;\n"
      + "import jakarta.inject.Qualifier;\n"
      + "@Qualifier @Retention(RetentionPolicy.RUNTIME)\n"
      + "public @interface Level { int value() default 1; }\n";

  private static String levelBean(String name, String level) {
    return "package test.q;\n"
        + "import jakarta.enterprise.context.Dependent;\n"
        + level + " @Dependent public class " + name + " extends Plain {}\n";
  }

  private static String holder(String qualifier) {
    return "package test.q;\n"
        + "import jakarta.enterprise.context.ApplicationScoped;\n"
        + "import jakarta.inject.Inject;\n"
        + "import jakarta.inject.Named;\n"
        + "@ApplicationScoped public class Holder { @Inject " + qualifier
        + " public Plain plain; }\n";
  }

  @Test
  public void unsatisfiedQualifierOnConcreteTypeFailsTheBuild() throws IOException {
    Result result = compile(Map.of("Red", RED, "Plain", PLAIN, "App", APP, "Holder",
        holder("@Red")));

    assertTrue("build must fail", !result.success);
    assertTrue(result.errors.toString(), result.hasError("Unsatisfied dependency"));
    assertTrue(result.errors.toString(), result.hasError("test.q.Plain"));
    assertTrue(result.errors.toString(), result.hasError("@test.q.Red"));
  }

  @Test
  public void unsatisfiedNameOnConcreteTypeFailsTheBuild() throws IOException {
    Result result = compile(Map.of("Red", RED, "Plain", PLAIN, "App", APP, "Holder",
        holder("@Named(\"other\")")));

    assertTrue("build must fail", !result.success);
    assertTrue(result.errors.toString(), result.hasError("Unsatisfied dependency"));
    assertTrue(result.errors.toString(), result.hasError("other"));
  }

  @Test
  public void ambiguousQualifierOnConcreteTypeFailsTheBuild() throws IOException {
    String first = "package test.q;\n"
        + "import jakarta.enterprise.context.Dependent;\n"
        + "@Red @Dependent public class FirstRed extends Plain {}\n";
    String second = "package test.q;\n"
        + "import jakarta.enterprise.context.Dependent;\n"
        + "@Red @Dependent public class SecondRed extends Plain {}\n";
    Result result = compile(Map.of("Red", RED, "Plain", PLAIN, "App", APP, "Holder",
        holder("@Red"), "FirstRed", first, "SecondRed", second));

    assertTrue("build must fail", !result.success);
    assertTrue(result.errors.toString(), result.hasError("Ambiguous dependency"));
    assertTrue(result.errors.toString(), result.hasError("test.q.FirstRed"));
    assertTrue(result.errors.toString(), result.hasError("test.q.SecondRed"));
  }

  @Test
  public void qualifierMemberMismatchFailsTheBuild() throws IOException {
    Result result = compile(Map.of("Level", LEVEL, "Plain", PLAIN, "App", APP, "Holder",
        holder("@Level(3)"), "LevelTwo", levelBean("LevelTwo", "@Level(2)")));

    assertTrue("build must fail", !result.success);
    assertTrue(result.errors.toString(), result.hasError("Unsatisfied dependency"));
    assertTrue(result.errors.toString(), result.hasError("@test.q.Level(3)"));
  }

  @Test
  public void qualifierMemberValueSelectsBean() throws IOException {
    Result result = compile(Map.of("Level", LEVEL, "Plain", PLAIN, "App", APP, "Holder",
        holder("@Level(3)"), "LevelTwo", levelBean("LevelTwo", "@Level(2)"), "LevelThree",
        levelBean("LevelThree", "@Level(3)")));

    assertEquals(result.errors.toString(), 0, result.errors.size());
    assertTrue(result.failure, result.success);
  }

  @Test
  public void defaultQualifierMemberValueMatchesExplicitValue() throws IOException {
    Result result = compile(Map.of("Level", LEVEL, "Plain", PLAIN, "App", APP, "Holder",
        holder("@Level(1)"), "LevelDefault", levelBean("LevelDefault", "@Level"), "LevelTwo",
        levelBean("LevelTwo", "@Level(2)")));

    assertEquals(result.errors.toString(), 0, result.errors.size());
    assertTrue(result.failure, result.success);
  }

  @Test
  public void nestedBeansWithDefaultedMembersResolve() throws IOException {
    String beans = "package test.q;\n"
        + "import java.lang.annotation.Retention;\n"
        + "import java.lang.annotation.RetentionPolicy;\n"
        + "import jakarta.enterprise.context.ApplicationScoped;\n"
        + "import jakarta.enterprise.context.Dependent;\n"
        + "import jakarta.inject.Inject;\n"
        + "import jakarta.inject.Qualifier;\n"
        + "public class Beans {\n"
        + "  public enum Tone { LIGHT, DARK }\n"
        + "  @Qualifier @Retention(RetentionPolicy.RUNTIME)\n"
        + "  public @interface Tint { int level() default 1; Tone tone() default Tone.LIGHT;\n"
        + "    Class<?> kind() default Object.class; String[] tags() default {}; }\n"
        + "  @Dependent public static class Cloth {}\n"
        + "  @Tint(level = 3) @Dependent public static class Three extends Cloth {}\n"
        + "  @Tint(level = 4) @Dependent public static class Four extends Cloth {}\n"
        + "  @ApplicationScoped public static class Holder {\n"
        + "    @Inject @Tint(level = 4) public Cloth cloth; }\n"
        + "}\n";
    String app = "package test.q;\n"
        + "import jakarta.inject.Inject;\n"
        + "import io.crysknife.annotation.Application;\n"
        + "@Application public class App { @Inject public Beans.Holder holder; }\n";
    Result result = compile(Map.of("Beans", beans, "App", app));

    assertEquals(result.errors.toString(), 0, result.errors.size());
    assertTrue(result.failure, result.success);
  }

  @Test
  public void qualifiedSubclassSatisfiesConcreteInjectionPoint() throws IOException {
    String redPlain = "package test.q;\n"
        + "import jakarta.enterprise.context.Dependent;\n"
        + "@Red @Dependent public class RedPlain extends Plain {}\n";
    Result result = compile(Map.of("Red", RED, "Plain", PLAIN, "App", APP, "Holder",
        holder("@Red"), "RedPlain", redPlain));

    assertEquals(result.errors.toString(), 0, result.errors.size());
    assertTrue(result.success);
  }

  /**
   * On a built-in type (supplied by a FIELD_TYPE generator, e.g. Elemental2 elements) the
   * {@code @Named} value is an argument of the generator, not a bean qualifier.
   */
  @Test
  public void namedBuiltInConcreteTypeIsNotResolvedAsBean() throws IOException {
    String elementHolder = "package test.q;\n"
        + "import jakarta.enterprise.context.ApplicationScoped;\n"
        + "import jakarta.inject.Inject;\n"
        + "import jakarta.inject.Named;\n"
        + "import io.crysknife.testfixture.TagElement;\n"
        + "@ApplicationScoped public class Holder { @Inject @Named(\"h5\")"
        + " public TagElement element; }\n";
    Result result = compile(Map.of("App", APP, "Holder", elementHolder));

    assertEquals(result.errors.toString(), 0, result.errors.size());
    assertTrue(result.failure, result.success);
  }

  private static Result compile(Map<String, String> sources) throws IOException {
    JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
    DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
    Path out = Files.createTempDirectory("crysknife-processor-test");

    List<JavaFileObject> units = sources.entrySet().stream()
        .map(e -> new Source("test/q/" + e.getKey() + ".java", e.getValue()))
        .collect(Collectors.toList());
    List<String> options = new ArrayList<>(Arrays.asList("-proc:only", "-s", out.toString(), "-d",
        out.toString(), "-classpath", System.getProperty("java.class.path")));

    JavaCompiler.CompilationTask task =
        compiler.getTask(null, null, diagnostics, options, null, units);
    task.setProcessors(List.of(new ApplicationProcessor()));

    boolean success;
    String failure = "";
    try {
      success = task.call();
    } catch (RuntimeException e) {
      // the processor aborts generation by throwing once it has reported its errors
      success = false;
      failure = String.valueOf(e.getCause() != null ? e.getCause() : e);
    }
    List<String> errors = diagnostics.getDiagnostics().stream()
        .filter(d -> d.getKind() == Diagnostic.Kind.ERROR).map(d -> d.getMessage(null))
        .collect(Collectors.toList());
    return new Result(success, errors, failure);
  }

  private static final class Result {
    private final boolean success;
    private final List<String> errors;
    private final String failure;

    private Result(boolean success, List<String> errors, String failure) {
      this.success = success;
      this.errors = errors;
      this.failure = failure;
    }

    private boolean hasError(String fragment) {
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
