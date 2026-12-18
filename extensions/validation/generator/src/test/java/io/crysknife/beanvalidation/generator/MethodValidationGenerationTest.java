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

import java.util.Map;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** A bean method with constrained parameters is called through its executable validator. */
public class MethodValidationGenerationTest {

  private static final String APP = "package test.v;\n"
      + "@io.crysknife.annotation.Application public class App {\n"
      + "  @jakarta.inject.Inject public OrderService orders;\n"
      + "  @jakarta.inject.Inject public Plain plain;\n"
      + "}\n";

  private static final String ORDER = "package test.v;\n"
      + "public class Order {\n"
      + "  @jakarta.validation.constraints.NotBlank private String name;\n"
      + "  public String getName() { return name; }\n"
      + "}\n";

  private static final String ORDER_SERVICE = "package test.v;\n"
      + "import jakarta.validation.Valid;\n"
      + "import jakarta.validation.constraints.NotBlank;\n"
      + "@jakarta.enterprise.context.Dependent public class OrderService {\n"
      + "  public void save(@Valid Order order, @NotBlank String comment) {}\n"
      + "}\n";

  private static final String PLAIN = "package test.v;\n"
      + "@jakarta.enterprise.context.Dependent public class Plain {\n"
      + "  public void run(String value) {}\n"
      + "}\n";

  private static ValidationTestCompiler.Result compile(String platform) {
    ValidationTestCompiler.Result result = ValidationTestCompiler.process(Map.of("App", APP,
        "Order", ORDER, "OrderService", ORDER_SERVICE, "Plain", PLAIN), platform);
    assertTrue(result.toString(), result.success);
    return result;
  }

  @Test
  public void validatedMethodCallsTheExecutableValidator() {
    ValidationTestCompiler.Result result = compile("jre");
    String factory = result.generated("test.v.OrderService_Factory");
    assertNotNull(factory);
    assertTrue(factory,
        factory.contains("OrderServiceExecutableValidator.save_0Parameters(this, p0, p1);"));
    assertNotNull(result.generated("test.v.OrderValidator"));
    assertNotNull(result.generated("test.v.OrderServiceExecutableValidator"));
  }

  @Test
  public void unconstrainedBeanHasNoSubclass() {
    String factory = compile("jre").generated("test.v.Plain_Factory");
    assertNotNull(factory);
    assertFalse(factory, factory.contains("Intercepted"));
  }

  @Test
  public void gwt2IsSupported() {
    ValidationTestCompiler.Result result = compile("gwt2");
    String factory = result.generated("test.v.OrderService_Factory");
    assertNotNull(factory);
    assertTrue(factory,
        factory.contains("OrderServiceExecutableValidator.save_0Parameters(this, p0, p1);"));
    assertNotNull(result.generated("test.v.OrderServiceExecutableValidator"));
  }
}
