/*
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.  You may obtain a copy of the License at
 *
 *   http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied.  See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */
package org.treblereel.validation.method;

import java.util.Set;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.junit.Before;
import org.junit.Test;
import org.treblereel.AbstractTest;
import org.treblereel.validation.method.MethodValidationBeans.CachedOrders;
import org.treblereel.validation.method.MethodValidationBeans.Order;
import org.treblereel.validation.method.MethodValidationBeans.OrderService;
import org.treblereel.validation.method.MethodValidationBeans.StackedOrders;
import org.treblereel.validation.method.MethodValidationBeans.TrimmedOrders;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.fail;

/** Parameters and return values of bean methods are validated on each call. */
public class MethodValidationTest extends AbstractTest {

  private OrderService orders;

  @Before
  public void setUpBeans() {
    orders = app.beanManager.lookupBean(OrderService.class).getInstance();
  }

  @Test
  public void validArgumentsPass() {
    assertNotNull(orders.save(new Order("a"), "ok"));
  }

  @Test
  public void invalidCascadedArgumentThrows() {
    Set<ConstraintViolation<?>> violations = violations(() -> orders.save(new Order(""), "ok"));
    assertEquals(1, violations.size());
    ConstraintViolation<?> violation = violations.iterator().next();
    assertEquals("save.order.name", violation.getPropertyPath().toString());
    assertEquals("must not be blank", violation.getMessage());
    assertEquals("ok", violation.getExecutableParameters()[1]);
  }

  @Test
  public void invalidParameterThrows() {
    assertEquals("save.comment", onlyPath(() -> orders.save(new Order("a"), "")));
  }

  @Test
  public void bothViolationsAreReported() {
    assertEquals(2, violations(() -> orders.save(new Order(""), "")).size());
  }

  @Test
  public void invalidReturnValueThrows() {
    ConstraintViolation<?> violation = only(() -> orders.find(2));
    assertEquals("find.<return value>", violation.getPropertyPath().toString());
    assertEquals("must not be null", violation.getMessage());
  }

  @Test
  public void primitiveParameterConstraint() {
    ConstraintViolation<?> violation = only(() -> orders.find(0));
    assertEquals("find.id", violation.getPropertyPath().toString());
    assertEquals("must be greater than or equal to 1", violation.getMessage());
  }

  @Test
  public void customConstraintOnParameter() {
    assertEquals("a b", orders.tag("a b"));
    ConstraintViolation<?> violation = only(() -> orders.tag("a b c"));
    assertEquals("tag.label", violation.getPropertyPath().toString());
    assertEquals("must have at most 2 words", violation.getMessage());
    assertEquals("a b c", violation.getInvalidValue());
  }

  @Test
  public void customConstraintOnReturnValue() {
    assertEquals("w w", orders.describe(2));
    ConstraintViolation<?> violation = only(() -> orders.describe(3));
    assertEquals("describe.<return value>", violation.getPropertyPath().toString());
    assertEquals("must have at most 2 words", violation.getMessage());
  }

  @Test
  public void interfaceDeclaredConstraintsAreEnforced() {
    assertEquals("place.order.name", onlyPath(() -> orders.place(new Order(""))));
  }

  @Test
  public void normalScopedBeanIsValidated() {
    CachedOrders cached = app.beanManager.lookupBean(CachedOrders.class).getInstance();
    assertEquals("save.order.name", onlyPath(() -> cached.save(new Order(""), "ok")));
  }

  @Test
  public void interceptedArgumentIsValidatedAfterInterceptors() {
    TrimmedOrders trimmed = app.beanManager.lookupBean(TrimmedOrders.class).getInstance();
    ConstraintViolation<?> violation = only(() -> trimmed.save(new Order("a"), "   "));
    assertEquals("save.comment", violation.getPropertyPath().toString());
    assertEquals("", violation.getInvalidValue());
  }

  @Test
  public void stackedConstraintsOnParametersAndReturnValue() {
    StackedOrders stacked = app.beanManager.lookupBean(StackedOrders.class).getInstance();
    assertEquals("ab", stacked.rename("ab", 1));
    assertEquals("rename.name", onlyPath(() -> stacked.rename(null, 1)));
    assertEquals("rename.name", onlyPath(() -> stacked.rename("", 1)));
    assertEquals("rename.count", onlyPath(() -> stacked.rename("ab", 6)));
    assertEquals("rename.<return value>", onlyPath(() -> stacked.rename("ab", 5)));
  }

  @Test
  public void validAndNotNullOnAnInterceptedMethod() {
    StackedOrders stacked = app.beanManager.lookupBean(StackedOrders.class).getInstance();
    assertNotNull(stacked.submit(new Order("a"), "ok"));
    assertEquals("submit.order", onlyPath(() -> stacked.submit(null, "ok")));
    assertEquals("submit.order.name", onlyPath(() -> stacked.submit(new Order(""), "ok")));
    assertEquals("submit.comment", onlyPath(() -> stacked.submit(new Order("a"), "   ")));
  }

  @Test
  public void stackedConstraintsOnANormalScopedBean() {
    CachedOrders cached = app.beanManager.lookupBean(CachedOrders.class).getInstance();
    assertEquals("ab", cached.label("ab"));
    assertEquals("label.name", onlyPath(() -> cached.label("")));
    assertEquals("label.<return value>", onlyPath(() -> cached.label("a")));
  }

  private static Set<ConstraintViolation<?>> violations(Runnable call) {
    try {
      call.run();
    } catch (ConstraintViolationException e) {
      return e.getConstraintViolations();
    }
    fail("expected a ConstraintViolationException");
    return null;
  }

  private static ConstraintViolation<?> only(Runnable call) {
    Set<ConstraintViolation<?>> violations = violations(call);
    assertEquals(violations.toString(), 1, violations.size());
    return violations.iterator().next();
  }

  private static String onlyPath(Runnable call) {
    return only(call).getPropertyPath().toString();
  }
}
