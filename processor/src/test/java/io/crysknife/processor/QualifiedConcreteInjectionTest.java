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
import java.util.Map;

import io.crysknife.processor.ProcessorTestCompiler.Result;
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
    Result result = ProcessorTestCompiler.compile(Map.of("Red", RED, "Plain", PLAIN, "App", APP, "Holder",
        holder("@Red")));

    assertTrue("build must fail", !result.success);
    assertTrue(result.errors.toString(), result.hasError("Unsatisfied dependency"));
    assertTrue(result.errors.toString(), result.hasError("test.q.Plain"));
    assertTrue(result.errors.toString(), result.hasError("@test.q.Red"));
  }

  @Test
  public void unsatisfiedNameOnConcreteTypeFailsTheBuild() throws IOException {
    Result result = ProcessorTestCompiler.compile(Map.of("Red", RED, "Plain", PLAIN, "App", APP, "Holder",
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
    Result result = ProcessorTestCompiler.compile(Map.of("Red", RED, "Plain", PLAIN, "App", APP, "Holder",
        holder("@Red"), "FirstRed", first, "SecondRed", second));

    assertTrue("build must fail", !result.success);
    assertTrue(result.errors.toString(), result.hasError("Ambiguous dependency"));
    assertTrue(result.errors.toString(), result.hasError("test.q.FirstRed"));
    assertTrue(result.errors.toString(), result.hasError("test.q.SecondRed"));
  }

  @Test
  public void qualifierMemberMismatchFailsTheBuild() throws IOException {
    Result result = ProcessorTestCompiler.compile(Map.of("Level", LEVEL, "Plain", PLAIN, "App", APP, "Holder",
        holder("@Level(3)"), "LevelTwo", levelBean("LevelTwo", "@Level(2)")));

    assertTrue("build must fail", !result.success);
    assertTrue(result.errors.toString(), result.hasError("Unsatisfied dependency"));
    assertTrue(result.errors.toString(), result.hasError("@test.q.Level(3)"));
  }

  @Test
  public void qualifierMemberValueSelectsBean() throws IOException {
    Result result = ProcessorTestCompiler.compile(Map.of("Level", LEVEL, "Plain", PLAIN, "App", APP, "Holder",
        holder("@Level(3)"), "LevelTwo", levelBean("LevelTwo", "@Level(2)"), "LevelThree",
        levelBean("LevelThree", "@Level(3)")));

    assertEquals(result.errors.toString(), 0, result.errors.size());
    assertTrue(result.failure, result.success);
  }

  @Test
  public void defaultQualifierMemberValueMatchesExplicitValue() throws IOException {
    Result result = ProcessorTestCompiler.compile(Map.of("Level", LEVEL, "Plain", PLAIN, "App", APP, "Holder",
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
    Result result = ProcessorTestCompiler.compile(Map.of("Beans", beans, "App", app));

    assertEquals(result.errors.toString(), 0, result.errors.size());
    assertTrue(result.failure, result.success);
  }

  @Test
  public void qualifiedSubclassSatisfiesConcreteInjectionPoint() throws IOException {
    String redPlain = "package test.q;\n"
        + "import jakarta.enterprise.context.Dependent;\n"
        + "@Red @Dependent public class RedPlain extends Plain {}\n";
    Result result = ProcessorTestCompiler.compile(Map.of("Red", RED, "Plain", PLAIN, "App", APP, "Holder",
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
    Result result = ProcessorTestCompiler.compile(Map.of("App", APP, "Holder", elementHolder));

    assertEquals(result.errors.toString(), 0, result.errors.size());
    assertTrue(result.failure, result.success);
  }
}
