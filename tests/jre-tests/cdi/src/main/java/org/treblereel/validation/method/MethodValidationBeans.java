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

import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.Dependent;
import jakarta.interceptor.AroundInvoke;
import jakarta.interceptor.Interceptor;
import jakarta.interceptor.InterceptorBinding;
import jakarta.interceptor.InvocationContext;
import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Beans whose method parameters and return values are validated, for {@code MethodValidationTest}. */
public class MethodValidationBeans {

  public static class Order {

    @NotBlank
    private final String name;

    public Order(String name) {
      this.name = name;
    }

    public String getName() {
      return name;
    }
  }

  public static class Receipt {
  }

  public interface OrderApi {

    Receipt place(@Valid Order order);
  }

  @Dependent
  public static class OrderService implements OrderApi {

    @NotNull
    public Receipt save(@Valid Order order, @NotBlank String comment) {
      return new Receipt();
    }

    @Override
    public Receipt place(Order order) {
      return new Receipt();
    }

    @NotNull
    public String find(@Min(1) int id) {
      return id == 2 ? null : "order " + id;
    }

    public String tag(@MaxWords(max = 2) String label) {
      return label;
    }

    /** {@code words} words. */
    @MaxWords(max = 2)
    public String describe(int words) {
      StringBuilder text = new StringBuilder("w");
      for (int i = 1; i < words; i++) {
        text.append(" w");
      }
      return text.toString();
    }
  }

  /** A user constraint with its own validator, which gets the attribute through initialize. */
  @Constraint(validatedBy = MaxWordsValidator.class)
  @Target({ElementType.FIELD, ElementType.METHOD, ElementType.PARAMETER})
  @Retention(RetentionPolicy.RUNTIME)
  public @interface MaxWords {

    int max();

    String message() default "must have at most {max} words";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
  }

  public static class MaxWordsValidator implements ConstraintValidator<MaxWords, String> {

    private int max;

    public void initialize(int max) {
      this.max = max;
    }

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
      return value == null || value.trim().split(" +").length <= max;
    }
  }

  /** A normal-scoped bean: called through its client proxy. */
  @ApplicationScoped
  public static class CachedOrders {

    @NotNull
    public Receipt save(@Valid Order order, @NotBlank String comment) {
      return new Receipt();
    }

    public @NotNull @Size(min = 2) String label(@NotNull @Size(min = 1) String name) {
      return name;
    }
  }

  @Inherited
  @InterceptorBinding
  @Retention(RetentionPolicy.RUNTIME)
  @Target({ElementType.METHOD, ElementType.TYPE})
  public @interface Trimmed {
  }

  /** Trims the comment, the second argument, before the call. */
  @Dependent
  @Interceptor
  @Trimmed
  public static class TrimmingInterceptor {

    @AroundInvoke
    public Object trim(InvocationContext ctx) throws Exception {
      Object[] params = ctx.getParameters();
      ctx.setParameters(new Object[] {params[0], ((String) params[1]).trim()});
      return ctx.proceed();
    }
  }

  @Dependent
  public static class TrimmedOrders {

    @Trimmed
    public Receipt save(@Valid Order order, @NotBlank String comment) {
      return new Receipt();
    }
  }

  /**
   * Several constraints on one type: as type-use annotations they are part of the types of the
   * signatures the generated subclass repeats.
   */
  @Dependent
  public static class StackedOrders {

    /** {@code count} 5 gives a name too short for the return value. */
    public @NotNull @Size(min = 2) String rename(@NotNull @Size(min = 1) String name,
        @Min(1) @Max(5) int count) {
      return count == 5 ? "x" : name;
    }

    @Trimmed
    public Receipt submit(@Valid @NotNull Order order, @NotNull @Size(min = 1) String comment) {
      return new Receipt();
    }

    /** {@code ""} breaks both constraints, {@code "ab"} only the size, {@code "   "} only blank. */
    public String code(@NotBlank @Size(min = 3) String code) {
      return code;
    }
  }

  /** Implemented by a default method only: the bean inherits it. */
  public interface Notes {

    default String note(@NotBlank String text) {
      return text;
    }

    default String label(@NotBlank String text) {
      return text;
    }
  }

  /** Redeclares a default method: its implementation is the more specific one. */
  public interface UpperNotes extends Notes {

    @Override
    default String label(String text) {
      return text.toUpperCase();
    }
  }

  @Dependent
  public static class NoteService implements UpperNotes {
  }

  /** Counts the calls of every method of the bean, inherited default methods included. */
  @Inherited
  @InterceptorBinding
  @Retention(RetentionPolicy.RUNTIME)
  @Target({ElementType.METHOD, ElementType.TYPE})
  public @interface Counted {
  }

  @Dependent
  @Interceptor
  @Counted
  public static class CountingInterceptor {

    public static int calls;

    @AroundInvoke
    public Object count(InvocationContext ctx) throws Exception {
      calls++;
      return ctx.proceed();
    }
  }

  @Counted
  @Dependent
  public static class CountedNotes implements Notes {
  }
}
