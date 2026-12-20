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

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.junit.Before;
import org.junit.Test;
import org.treblereel.AbstractTest;
import org.treblereel.validation.method.MethodValidationBeans.CachedOrders;
import org.treblereel.validation.method.MethodValidationBeans.CountedNotes;
import org.treblereel.validation.method.MethodValidationBeans.CountingInterceptor;
import org.treblereel.validation.method.MethodValidationBeans.NoteService;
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
    assertEquals(List.of("rename.name NotNull"), constraints(() -> stacked.rename(null, 1)));
    assertEquals(List.of("rename.name Size"), constraints(() -> stacked.rename("", 1)));
    assertEquals(List.of("rename.count Min"), constraints(() -> stacked.rename("ab", 0)));
    assertEquals(List.of("rename.count Max"), constraints(() -> stacked.rename("ab", 6)));
    assertEquals(List.of("rename.<return value> Size"),
        constraints(() -> stacked.rename("ab", 5)));
  }

  @Test
  public void everyConstraintOfOneArgumentIsChecked() {
    StackedOrders stacked = app.beanManager.lookupBean(StackedOrders.class).getInstance();
    assertEquals("abc", stacked.code("abc"));
    assertEquals(List.of("code.code NotBlank", "code.code Size"),
        constraints(() -> stacked.code("")));
    assertEquals(List.of("code.code Size"), constraints(() -> stacked.code("ab")));
    assertEquals(List.of("code.code NotBlank"), constraints(() -> stacked.code("   ")));
  }

  @Test
  public void validAndNotNullOnAnInterceptedMethod() {
    StackedOrders stacked = app.beanManager.lookupBean(StackedOrders.class).getInstance();
    assertNotNull(stacked.submit(new Order("a"), "ok"));
    assertEquals(List.of("submit.order NotNull"), constraints(() -> stacked.submit(null, "ok")));
    assertEquals("submit.order.name", onlyPath(() -> stacked.submit(new Order(""), "ok")));
    assertEquals(List.of("submit.comment Size"),
        constraints(() -> stacked.submit(new Order("a"), "   ")));
  }

  @Test
  public void stackedConstraintsOnANormalScopedBean() {
    CachedOrders cached = app.beanManager.lookupBean(CachedOrders.class).getInstance();
    assertEquals("ab", cached.label("ab"));
    assertEquals(List.of("label.name NotNull"), constraints(() -> cached.label(null)));
    assertEquals(List.of("label.name Size"), constraints(() -> cached.label("")));
    assertEquals(List.of("label.<return value> Size"), constraints(() -> cached.label("a")));
  }

  @Test
  public void inheritedDefaultMethodIsValidated() {
    NoteService notes = app.beanManager.lookupBean(NoteService.class).getInstance();
    assertEquals("a", notes.note("a"));
    assertEquals("note.text", onlyPath(() -> notes.note("")));
  }

  @Test
  public void mostSpecificDefaultMethodIsCalledAndValidated() {
    NoteService notes = app.beanManager.lookupBean(NoteService.class).getInstance();
    assertEquals("AB", notes.label("ab"));
    assertEquals("label.text", onlyPath(() -> notes.label("")));
  }

  @Test
  public void inheritedDefaultMethodIsIntercepted() {
    CountedNotes notes = app.beanManager.lookupBean(CountedNotes.class).getInstance();
    int before = CountingInterceptor.calls;
    assertEquals("a", notes.note("a"));
    assertEquals(before + 1, CountingInterceptor.calls);
    assertEquals("note.text", onlyPath(() -> notes.note("")));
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

  /**
   * Each violation as its path and the simple name of its constraint, sorted. The name is read
   * from the message template, {@code {jakarta.validation.constraints.NotNull.message}}: the
   * violations carry no constraint descriptor.
   */
  private static List<String> constraints(Runnable call) {
    return violations(call).stream()
        .map(v -> v.getPropertyPath() + " " + constraintName(v.getMessageTemplate()))
        .sorted().collect(Collectors.toList());
  }

  private static String constraintName(String template) {
    String name = template.substring(0, template.lastIndexOf(".message}"));
    return name.substring(name.lastIndexOf('.') + 1);
  }

  private static String onlyPath(Runnable call) {
    return only(call).getPropertyPath().toString();
  }
}
