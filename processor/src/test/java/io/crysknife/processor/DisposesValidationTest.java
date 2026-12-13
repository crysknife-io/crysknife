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

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Disposer methods ({@code @Disposes}) are matched to the producer methods of their class by type
 * and qualifiers; definition errors fail the build with a message on the disposer.
 */
public class DisposesValidationTest {

  private static final String APP = "package test.q;\n"
      + "import jakarta.inject.Inject;\n"
      + "import io.crysknife.annotation.Application;\n"
      + "@Application public class App { @Inject public Holder holder; }\n";

  private static final String WIDGET = "package test.q;\n"
      + "public interface Widget {}\n";

  private static final String SPECIAL = "package test.q;\n"
      + "import java.lang.annotation.*;\n"
      + "import jakarta.inject.Qualifier;\n"
      + "@Qualifier @Retention(RetentionPolicy.RUNTIME)\n"
      + "@Target({ElementType.FIELD, ElementType.METHOD, ElementType.PARAMETER, ElementType.TYPE})\n"
      + "public @interface Special {}\n";

  private static final String HOLDER = "package test.q;\n"
      + "import jakarta.enterprise.context.ApplicationScoped;\n"
      + "import jakarta.inject.Inject;\n"
      + "@ApplicationScoped public class Holder { @Inject public Widget widget; }\n";

  private static String producer(String members) {
    return "package test.q;\n"
        + "import jakarta.enterprise.context.Dependent;\n"
        + "import jakarta.enterprise.inject.Disposes;\n"
        + "import jakarta.enterprise.inject.Produces;\n"
        + "public class WidgetProducer {\n"
        + "  @Produces @Dependent public Widget widget() { return new Widget() {}; }\n"
        + members + "\n"
        + "}\n";
  }

  private static Result compile(String producer, Map<String, String> extra) throws IOException {
    Map<String, String> sources = new HashMap<>(Map.of("App", APP, "Widget", WIDGET, "Special",
        SPECIAL, "Holder", HOLDER, "WidgetProducer", producer));
    sources.putAll(extra);
    return ProcessorTestCompiler.compileAll(sources);
  }

  private static Result compile(String producer) throws IOException {
    return compile(producer, Map.of());
  }

  @Test
  public void matchingDisposerIsWiredToTheProducer() throws IOException {
    Result result = compile(producer("  public void close(@Disposes Widget widget) {}"));
    // the generated J2CL code does not resolve on this classpath (javaemul): only the source counts
    assertFalse(result.errors.toString(), result.hasError("@Disposes"));
    String beanManager = result.generated("io/crysknife/client/BeanManagerImpl.java");
    assertTrue(beanManager, beanManager.contains(".close(instance)"));
  }

  @Test
  public void disposerWithoutAMatchingProducerIsAnError() throws IOException {
    Result result = compile(producer("  public void close(@Disposes @Special Widget widget) {}"));
    assertFalse(result.success);
    assertTrue(result.errors.toString(),
        result.hasError("@Disposes method close has no matching @Produces method"));
  }

  @Test
  public void disposerForATypeTheClassDoesNotProduceIsAnError() throws IOException {
    Result result = compile(producer("  public void close(@Disposes String value) {}"));
    assertFalse(result.success);
    assertTrue(result.errors.toString(),
        result.hasError("@Disposes method close has no matching @Produces method"));
  }

  @Test
  public void twoDisposersForOneProducerAreAnError() throws IOException {
    Result result = compile(producer("  public void close(@Disposes Widget widget) {}\n"
        + "  public void release(@Disposes Widget widget) {}"));
    assertFalse(result.success);
    assertTrue(result.errors.toString(), result.hasError("has more than one @Disposes method"));
  }

  @Test
  public void twoDisposedParametersAreAnError() throws IOException {
    Result result =
        compile(producer("  public void close(@Disposes Widget a, @Disposes Widget b) {}"));
    assertFalse(result.success);
    assertTrue(result.errors.toString(),
        result.hasError("@Disposes method close must have exactly one @Disposes parameter"));
  }

  @Test
  public void otherParametersAreNotSupported() throws IOException {
    Result result =
        compile(producer("  public void close(@Disposes Widget widget, Holder holder) {}"));
    assertFalse(result.success);
    assertTrue(result.errors.toString(),
        result.hasError("@Disposes method close must have no parameters other than"));
  }

  @Test
  public void nonPublicDisposerIsAnError() throws IOException {
    Result result = compile(producer("  void close(@Disposes Widget widget) {}"));
    assertFalse(result.success);
    assertTrue(result.errors.toString(), result.hasError("@Disposes method close must be public"));
  }

  @Test
  public void disposerAlsoAnnotatedWithProducesIsAnError() throws IOException {
    // producer methods take no parameters, so the producer check rejects it first
    Result result = compile(producer(
        "  @Produces @Dependent public String close(@Disposes Widget widget) { return \"\"; }"));
    assertFalse(result.success);
    assertTrue(result.errors.toString(), result.hasError("@Produces method must have no args"));
  }

  @Test
  public void disposerInAnotherClassDoesNotMatch() throws IOException {
    String other = "package test.q;\n"
        + "import jakarta.enterprise.inject.Disposes;\n"
        + "public class Other { public void close(@Disposes Widget widget) {} }\n";
    Result result = compile(producer(""), Map.of("Other", other));
    assertFalse(result.success);
    assertTrue(result.errors.toString(),
        result.hasError("@Disposes method close has no matching @Produces method"));
  }
}
