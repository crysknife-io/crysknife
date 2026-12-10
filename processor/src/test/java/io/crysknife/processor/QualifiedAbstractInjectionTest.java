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
import java.util.HashMap;
import java.util.Map;

import io.crysknife.processor.ProcessorTestCompiler.Result;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Jakarta CDI typesafe resolution for qualified injection points whose type is an interface or an
 * abstract class: the dependency must be satisfied by exactly one bean carrying the qualifiers;
 * otherwise it is unsatisfied or ambiguous and the build must fail instead of injecting an
 * unqualified or arbitrary bean.
 */
public class QualifiedAbstractInjectionTest {

  private static final String APP = "package test.q;\n"
      + "import jakarta.inject.Inject;\n"
      + "import io.crysknife.annotation.Application;\n"
      + "@Application public class App { @Inject public Holder holder; }\n";

  private static String qualifier(String name) {
    return "package test.q;\n"
        + "import java.lang.annotation.Retention;\n"
        + "import java.lang.annotation.RetentionPolicy;\n"
        + "import jakarta.inject.Qualifier;\n"
        + "@Qualifier @Retention(RetentionPolicy.RUNTIME) public @interface " + name + " {}\n";
  }

  private static String bean(String declaration) {
    return "package test.q;\n"
        + "import jakarta.enterprise.context.Dependent;\n"
        + "import jakarta.enterprise.inject.Alternative;\n"
        + "import jakarta.enterprise.inject.Specializes;\n"
        + "import jakarta.inject.Named;\n"
        + "@Dependent " + declaration + " {}\n";
  }

  private static String holder(String point) {
    return "package test.q;\n"
        + "import jakarta.enterprise.context.ApplicationScoped;\n"
        + "import jakarta.inject.Inject;\n"
        + "import jakarta.inject.Named;\n"
        + "@ApplicationScoped public class Holder { @Inject " + point + " value; }\n";
  }

  private static Map<String, String> paints() {
    Map<String, String> sources = new HashMap<>();
    sources.put("App", APP);
    sources.put("Red", qualifier("Red"));
    sources.put("Blue", qualifier("Blue"));
    sources.put("Paint", "package test.q;\npublic interface Paint {}\n");
    return sources;
  }

  @Test
  public void twoBeansWithTheQualifierFailTheBuild() throws IOException {
    Map<String, String> sources = paints();
    sources.put("Crimson", bean("@Red public class Crimson implements Paint"));
    sources.put("Scarlet", bean("@Red public class Scarlet implements Paint"));
    sources.put("Holder", holder("@Red public Paint"));
    Result result = ProcessorTestCompiler.compile(sources);

    assertTrue("build must fail", !result.success);
    assertTrue(result.errors.toString(), result.hasError("Ambiguous dependency"));
    assertTrue(result.errors.toString(), result.hasError("test.q.Crimson, test.q.Scarlet"));
    assertTrue(result.errors.toString(), result.hasError("@test.q.Red"));
  }

  @Test
  public void twoBeansWithTheNameFailTheBuild() throws IOException {
    Map<String, String> sources = paints();
    sources.put("Crimson", bean("@Named(\"red\") public class Crimson implements Paint"));
    sources.put("Scarlet", bean("@Named(\"red\") public class Scarlet implements Paint"));
    sources.put("Holder", holder("@Named(\"red\") public Paint"));
    Result result = ProcessorTestCompiler.compile(sources);

    assertTrue("build must fail", !result.success);
    assertTrue(result.errors.toString(), result.hasError("Ambiguous dependency"));
  }

  @Test
  public void abstractClassTypeIsResolvedTheSameWay() throws IOException {
    Map<String, String> sources = paints();
    sources.put("Paint", "package test.q;\npublic abstract class Paint {}\n");
    sources.put("Crimson", bean("@Red public class Crimson extends Paint"));
    sources.put("Scarlet", bean("@Red public class Scarlet extends Paint"));
    sources.put("Holder", holder("@Red public Paint"));
    Result result = ProcessorTestCompiler.compile(sources);

    assertTrue("build must fail", !result.success);
    assertTrue(result.errors.toString(), result.hasError("Ambiguous dependency"));
  }

  @Test
  public void noBeanWithTheQualifierFailsTheBuild() throws IOException {
    Map<String, String> sources = paints();
    sources.put("Crimson", bean("public class Crimson implements Paint"));
    sources.put("Holder", holder("@Red public Paint"));
    Result result = ProcessorTestCompiler.compile(sources);

    assertTrue("build must fail", !result.success);
    assertTrue(result.errors.toString(), result.hasError("Unsatisfied dependency"));
    assertTrue(result.errors.toString(), result.hasError("test.q.Paint with qualifiers @test.q.Red"));
  }

  @Test
  public void noBeanWithTheNameFailsTheBuild() throws IOException {
    Map<String, String> sources = paints();
    sources.put("Crimson", bean("@Named(\"crimson\") public class Crimson implements Paint"));
    sources.put("Holder", holder("@Named(\"scarlet\") public Paint"));
    Result result = ProcessorTestCompiler.compile(sources);

    assertTrue("build must fail", !result.success);
    assertTrue(result.errors.toString(), result.hasError("Unsatisfied dependency"));
  }

  @Test
  public void differentQualifierMemberValueFailsTheBuild() throws IOException {
    Map<String, String> sources = paints();
    sources.put("Level", "package test.q;\n"
        + "import java.lang.annotation.Retention;\n"
        + "import java.lang.annotation.RetentionPolicy;\n"
        + "import jakarta.inject.Qualifier;\n"
        + "@Qualifier @Retention(RetentionPolicy.RUNTIME)\n"
        + "public @interface Level { int value(); }\n");
    sources.put("Crimson", bean("@Level(2) public class Crimson implements Paint"));
    sources.put("Holder", holder("@Level(3) public Paint"));
    Result result = ProcessorTestCompiler.compile(sources);

    assertTrue("build must fail", !result.success);
    assertTrue(result.errors.toString(), result.hasError("Unsatisfied dependency"));
  }

  @Test
  public void otherQualifiersDoNotMakeItAmbiguous() throws IOException {
    Map<String, String> sources = paints();
    sources.put("Crimson", bean("@Red public class Crimson implements Paint"));
    sources.put("Navy", bean("@Blue public class Navy implements Paint"));
    sources.put("Holder", holder("@Red public Paint"));

    assertResolves(ProcessorTestCompiler.compile(sources));
  }

  @Test
  public void singleAlternativeResolvesTheAmbiguity() throws IOException {
    Map<String, String> sources = paints();
    sources.put("Crimson", bean("@Red public class Crimson implements Paint"));
    sources.put("Scarlet", bean("@Red @Alternative public class Scarlet implements Paint"));
    sources.put("Holder", holder("@Red public Paint"));

    assertResolves(ProcessorTestCompiler.compile(sources));
  }

  @Test
  public void specializedBeanIsNotACandidate() throws IOException {
    Map<String, String> sources = paints();
    sources.put("Crimson", bean("@Red public class Crimson implements Paint"));
    sources.put("DeepCrimson", bean("@Red @Specializes public class DeepCrimson extends Crimson"));
    sources.put("Holder", holder("@Red public Paint"));

    assertResolves(ProcessorTestCompiler.compile(sources));
  }

  @Test
  public void qualifiedParameterizedTypeMatchesTypeArguments() throws IOException {
    Map<String, String> sources = paints();
    sources.put("Store", "package test.q;\npublic interface Store<T> {}\n");
    sources.put("RedStringStore", bean("@Red public class RedStringStore implements Store<String>"));
    sources.put("RedIntStore", bean("@Red public class RedIntStore implements Store<Integer>"));
    sources.put("Holder", holder("@Red public Store<Integer>"));

    assertResolves(ProcessorTestCompiler.compile(sources));
  }

  @Test
  public void unresolvedTypeVariableKeepsPreviousResolution() throws IOException {
    Map<String, String> sources = paints();
    sources.put("Store", "package test.q;\npublic interface Store<T> {}\n");
    sources.put("RedStringStore", bean("@Red public class RedStringStore implements Store<String>"));
    sources.put("RedIntStore", bean("@Red public class RedIntStore implements Store<Integer>"));
    sources.put("AbstractHolder", "package test.q;\n"
        + "import jakarta.inject.Inject;\n"
        + "public abstract class AbstractHolder<T> { @Inject @Red public Store<T> value; }\n");
    sources.put("Holder", "package test.q;\n"
        + "import jakarta.enterprise.context.ApplicationScoped;\n"
        + "@ApplicationScoped public class Holder extends AbstractHolder<String> {}\n");

    assertResolves(ProcessorTestCompiler.compile(sources));
  }

  private static void assertResolves(Result result) {
    assertEquals(result.errors.toString(), 0, result.errors.size());
    assertTrue(result.failure, result.success);
  }
}
