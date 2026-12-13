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
 * Interceptors and decorators are {@code @Dependent} (CDI 4.0, 9.2 and 10.1): their instances are
 * bound to the instance they intercept or decorate. Any other scope is a definition error.
 */
public class InterceptorDecoratorScopeTest {

  private static final String APP = "package test.s;\n"
      + "import jakarta.inject.Inject;\n"
      + "import io.crysknife.annotation.Application;\n"
      + "@Application public class App { @Inject public Service service; }\n";

  private static final String BINDING = "package test.s;\n"
      + "import java.lang.annotation.*;\n"
      + "import jakarta.interceptor.InterceptorBinding;\n"
      + "@InterceptorBinding @Retention(RetentionPolicy.RUNTIME)\n"
      + "@Target({ElementType.METHOD, ElementType.TYPE})\n"
      + "public @interface Traced {}\n";

  private static final String SERVICE = "package test.s;\n"
      + "public interface Service { String call(); }\n";

  private static final String SERVICE_IMPL = "package test.s;\n"
      + "import jakarta.enterprise.context.ApplicationScoped;\n"
      + "@ApplicationScoped public class ServiceImpl implements Service {\n"
      + "  @Traced public String call() { return \"call\"; }\n"
      + "}\n";

  @Test
  public void normalScopedInterceptorIsAnError() throws IOException {
    Result result = compile(interceptor("@jakarta.enterprise.context.ApplicationScoped"), null);

    assertFalse(result.success);
    assertTrue(result.errors.toString(), result.hasError(
        "Interceptor test.s.TracingInterceptor must be @Dependent, not @ApplicationScoped"));
  }

  @Test
  public void singletonInterceptorIsAnError() throws IOException {
    Result result = compile(interceptor("@jakarta.inject.Singleton"), null);

    assertTrue(result.errors.toString(), result.hasError(
        "Interceptor test.s.TracingInterceptor must be @Dependent, not @Singleton"));
  }

  @Test
  public void normalScopedDecoratorIsAnError() throws IOException {
    Result result = compile(null, decorator("@jakarta.enterprise.context.ApplicationScoped"));

    assertFalse(result.success);
    assertTrue(result.errors.toString(), result.hasError(
        "Decorator test.s.ServiceDecorator must be @Dependent, not @ApplicationScoped"));
  }

  @Test
  public void dependentAndUnscopedInterceptorsAndDecoratorsAreAccepted() throws IOException {
    Result dependent = compile(interceptor("@jakarta.enterprise.context.Dependent"),
        decorator("@jakarta.enterprise.context.Dependent"));
    Result unscoped = compile(interceptor(""), decorator(""));

    for (Result result : new Result[] {dependent, unscoped}) {
      assertFalse(result.errors.toString(), result.hasError("must be @Dependent"));
    }
  }

  private static String interceptor(String scope) {
    return "package test.s;\n"
        + "import jakarta.interceptor.*;\n"
        + scope + " @Interceptor @Traced public class TracingInterceptor {\n"
        + "  @AroundInvoke public Object trace(InvocationContext ctx) throws Exception {\n"
        + "    return ctx.proceed();\n"
        + "  }\n"
        + "}\n";
  }

  private static String decorator(String scope) {
    return "package test.s;\n"
        + "import jakarta.decorator.*;\n"
        + "import jakarta.inject.Inject;\n"
        + scope + " @Decorator public class ServiceDecorator implements Service {\n"
        + "  @Inject @Delegate Service delegate;\n"
        + "  public String call() { return \"[\" + delegate.call() + \"]\"; }\n"
        + "}\n";
  }

  private static Result compile(String interceptor, String decorator) throws IOException {
    Map<String, String> sources = new HashMap<>(Map.of("App", APP, "Traced", BINDING,
        "Service", SERVICE, "ServiceImpl", SERVICE_IMPL));
    if (interceptor != null) {
      sources.put("TracingInterceptor", interceptor);
    }
    if (decorator != null) {
      sources.put("ServiceDecorator", decorator);
    }
    return ProcessorTestCompiler.compileAll(sources);
  }
}
