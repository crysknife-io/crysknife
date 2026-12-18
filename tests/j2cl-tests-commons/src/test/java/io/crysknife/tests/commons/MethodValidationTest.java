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
package io.crysknife.tests.commons;

import java.util.Set;

import com.google.j2cl.junit.apt.J2clTestInput;
import io.crysknife.client.BeanManager;
import io.crysknife.client.BeanManagerImpl;
import io.crysknife.tests.commons.MethodValidationBeans.Order;
import io.crysknife.tests.commons.MethodValidationBeans.OrderService;
import io.crysknife.tests.commons.MethodValidationBeans.TrimmedOrders;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

/** Parameters and return values of bean methods are validated on each call, under ADVANCED. */
@J2clTestInput(MethodValidationTest.class)
public class MethodValidationTest {

  private BeanManager beanManager;
  private OrderService orders;

  @Before
  public void setUp() {
    new AppBootstrap(new App()).initialize();
    beanManager = BeanManagerImpl.get();
    orders = beanManager.lookupBean(OrderService.class).getInstance();
  }

  @Test
  public void invalidCascadedArgumentThrows() {
    ConstraintViolation<?> violation = only(() -> orders.save(new Order(""), "ok"));
    assertEquals("save.order.name", violation.getPropertyPath().toString());
    assertEquals("must not be blank", violation.getMessage());
    assertEquals("ok", violation.getExecutableParameters()[1]);
  }

  @Test
  public void invalidReturnValueThrows() {
    ConstraintViolation<?> violation = only(() -> orders.find(2));
    assertEquals("find.<return value>", violation.getPropertyPath().toString());
    assertEquals("must not be null", violation.getMessage());
  }

  @Test
  public void customConstraintOnParameter() {
    assertEquals("a b", orders.tag("a b"));
    ConstraintViolation<?> violation = only(() -> orders.tag("a b c"));
    assertEquals("tag.label", violation.getPropertyPath().toString());
    assertEquals("must have at most 2 words", violation.getMessage());
  }

  @Test
  public void customConstraintOnReturnValue() {
    ConstraintViolation<?> violation = only(() -> orders.describe(3));
    assertEquals("describe.<return value>", violation.getPropertyPath().toString());
    assertEquals("must have at most 2 words", violation.getMessage());
  }

  @Test
  public void interfaceDeclaredConstraintsAreEnforced() {
    ConstraintViolation<?> violation = only(() -> orders.place(new Order("")));
    assertEquals("place.order.name", violation.getPropertyPath().toString());
  }

  @Test
  public void interceptedArgumentIsValidatedAfterInterceptors() {
    TrimmedOrders trimmed = beanManager.lookupBean(TrimmedOrders.class).getInstance();
    ConstraintViolation<?> violation = only(() -> trimmed.save(new Order("a"), "   "));
    assertEquals("save.comment", violation.getPropertyPath().toString());
    assertEquals("", violation.getInvalidValue());
  }

  private static ConstraintViolation<?> only(Runnable call) {
    try {
      call.run();
    } catch (ConstraintViolationException e) {
      Set<ConstraintViolation<?>> violations = e.getConstraintViolations();
      assertEquals(1, violations.size());
      return violations.iterator().next();
    }
    fail("expected a ConstraintViolationException");
    return null;
  }
}
