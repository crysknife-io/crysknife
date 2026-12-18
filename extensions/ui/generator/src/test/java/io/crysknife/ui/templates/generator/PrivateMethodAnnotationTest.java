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
package io.crysknife.ui.templates.generator;

import java.util.HashMap;
import java.util.Map;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * What the processor does with a framework annotation on a {@code private} method: it is either
 * accepted and called, or reported.
 */
public class PrivateMethodAnnotationTest {

  private static final String IMPORTS = "package test.q;\n"
      + "import jakarta.annotation.*;\n"
      + "import jakarta.inject.*;\n"
      + "import jakarta.enterprise.context.*;\n"
      + "import jakarta.enterprise.event.*;\n"
      + "import jakarta.enterprise.inject.*;\n"
      + "import jakarta.interceptor.*;\n"
      + "import elemental2.dom.*;\n"
      + "import io.crysknife.client.IsElement;\n"
      + "import io.crysknife.annotation.Application;\n"
      + "import io.crysknife.ui.mutationobserver.client.*;\n"
      + "import io.crysknife.ui.templates.client.annotation.*;\n"
      + "import io.crysknife.ui.translation.client.annotation.*;\n";

  private static final String APP =
      IMPORTS + "@Application public class App { @Inject public Bean bean; }\n";

  private static final String THING = IMPORTS + "@Singleton public class Thing {}\n";

  private static TemplateTestCompiler.Result compile(String bean, String... more) {
    Map<String, String> sources = new HashMap<>();
    sources.put("App", APP);
    sources.put("Thing", THING);
    sources.put("Bean", IMPORTS + bean);
    for (int i = 0; i < more.length; i += 2) {
      sources.put(more[i], IMPORTS + more[i + 1]);
    }
    return TemplateTestCompiler.compile(sources);
  }

  private static void assertCalled(TemplateTestCompiler.Result result, String mangledName) {
    assertTrue(result.toString(), result.success);
    String generated = result.generatedSources();
    assertTrue(generated, generated.contains("objectProperty(\"" + mangledName));
  }

  private static void assertReported(TemplateTestCompiler.Result result, String message) {
    assertFalse(result.toString(), result.success);
    assertTrue(result.toString(), result.failure.contains(message) || result.hasError(message));
  }

  // ------------------------------------------------------------------ accepted and called

  @Test
  public void privatePostConstructIsCalledAlsoInSuperclass() {
    TemplateTestCompiler.Result result = compile("@Singleton public class Bean extends Base {\n"
        + "  @PostConstruct private void init() {}\n}\n",
        "Base", "public class Base { @PostConstruct private void baseInit() {} }\n");
    assertCalled(result, "m_init__void_$p_test_q_Bean");
    assertCalled(result, "m_baseInit__void_$p_test_q_Base");
  }

  @Test
  public void privatePreDestroyIsCalled() {
    assertCalled(compile("@Singleton public class Bean {\n"
        + "  @PreDestroy private void destroy() {}\n}\n"), "m_destroy__void_$p_test_q_Bean");
  }

  @Test
  public void privateObserverIsCalled() {
    assertCalled(compile("@Singleton public class Bean {\n"
        + "  private void on(@Observes Thing event) {}\n}\n"),
        "m_on__test_q_Thing__void_$p_test_q_Bean");
  }

  @Test
  public void privateEventHandlerIsCalled() {
    assertCalled(compile("@Singleton @Templated(inline = \"<div><button data-field='btn'>"
        + "</button></div>\")\n"
        + "public class Bean implements IsElement<HTMLDivElement> {\n"
        + "  @Inject @DataField HTMLButtonElement btn;\n"
        + "  @Inject HTMLDivElement root;\n"
        + "  @EventHandler(\"btn\") private void onClick(@ForEvent(\"click\") MouseEvent e) {}\n"
        + "  @Override public HTMLDivElement getElement() { return root; }\n}\n"),
        "m_onClick__elemental2_dom_MouseEvent__void_$p_test_q_Bean");
  }

  // ------------------------------------------------------------------ reported

  @Test
  public void privateProducerIsReported() {
    assertReported(compile("@Singleton public class Bean {\n"
        + "  @Produces private StringBuilder make() { return new StringBuilder(); }\n}\n"),
        "@Produces method must be public");
  }

  @Test
  public void privateOnAttachIsReported() {
    assertReported(compile("@Singleton public class Bean {\n"
        + "  HTMLElement element;\n"
        + "  @OnAttach(\"element\") private void attached(MutationRecord record) {}\n}\n"),
        "Method [attached] in test.q.Bean must not be private");
  }

  @Test
  public void privateTranslationKeyIsReported() {
    assertReported(compile("@Singleton public class Bean { @Inject Msgs msgs; }\n",
        "Msgs", "@TranslationBundle public interface Msgs {\n"
            + "  @TranslationKey(key = \"hello\", defaultValue = \"Hello\")"
            + " private String hello() { return null; }\n}\n"),
        "@TranslationKey method hello must be public and abstract");
  }

  // ------------------------------------------------------------------ interceptors

  private static final String LOGGED = "@InterceptorBinding\n"
      + "@java.lang.annotation.Retention(java.lang.annotation.RetentionPolicy.RUNTIME)\n"
      + "@java.lang.annotation.Target({java.lang.annotation.ElementType.METHOD,"
      + " java.lang.annotation.ElementType.TYPE})\n"
      + "public @interface Logged {}\n";

  private static String interceptor(String modifier) {
    return "@Logged @Interceptor public class LogInterceptor {\n"
        + "  @AroundInvoke " + modifier
        + " Object around(InvocationContext ctx) throws Exception { return ctx.proceed(); }\n}\n";
  }

  /** The interceptor chain calls the method directly, so it cannot be private. */
  @Test
  public void privateAroundInvokeIsReported() {
    TemplateTestCompiler.Result result = compile("@Singleton public class Bean {\n"
        + "  @Logged public void work() {}\n}\n",
        "Logged", LOGGED, "LogInterceptor", interceptor("private"));
    assertReported(result, "@AroundInvoke method must not be private");
    assertFalse(result.toString(), result.hasError("Bean_Factory.java"));
  }

  /** A method that cannot be intercepted must not carry an interceptor binding itself. */
  @Test
  public void interceptorBindingOnMethodThatCannotBeInterceptedIsReported() {
    for (String modifier : new String[] {"private", "static", "final"}) {
      TemplateTestCompiler.Result result = compile("@Singleton public class Bean {\n"
          + "  @Logged " + modifier + " void work() {}\n}\n",
          "Logged", LOGGED, "LogInterceptor", interceptor("public"));
      assertReported(result,
          "Method with the interceptor binding @Logged must not be " + modifier);
    }
  }

  /** A binding of the class applies to the methods that can be intercepted, and only to them. */
  @Test
  public void classLevelBindingSkipsPrivateMethods() {
    TemplateTestCompiler.Result result = compile("@Logged @Singleton public class Bean {\n"
        + "  public void work() { helper(); }\n"
        + "  private void helper() {}\n}\n",
        "Logged", LOGGED, "LogInterceptor", interceptor("public"));
    assertTrue(result.toString(), result.success);
    String generated = result.generatedSources();
    // the generated subclass overrides the intercepted methods
    assertTrue(generated, generated.contains("public void work()"));
    assertFalse(generated, generated.contains("void helper("));
  }

  /** Not reported yet: initializer methods are not supported, whatever their visibility. */
  @Test
  public void injectOnMethodIsSilentlyIgnored() {
    for (String modifier : new String[] {"private", "public"}) {
      TemplateTestCompiler.Result result = compile("@Singleton public class Bean {\n"
          + "  Thing thing;\n"
          + "  @Inject " + modifier + " void setThing(Thing thing) { this.thing = thing; }\n}\n");
      assertTrue(result.toString(), result.success);
      assertFalse(result.toString(),
          result.warnings.stream().anyMatch(w -> w.contains("setThing")));
      assertFalse(modifier, result.generatedSources().contains("setThing("));
      assertFalse(modifier, result.generatedSources().contains("objectProperty(\"m_setThing"));
    }
  }
}
