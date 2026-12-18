/*
 * Copyright © 2020 Treblereel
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
package io.crysknife.tests.gwt2.client;

import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.Dependent;
import jakarta.enterprise.event.Observes;
import jakarta.enterprise.inject.Disposes;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import jakarta.interceptor.AroundInvoke;
import jakarta.interceptor.Interceptor;
import jakarta.interceptor.InterceptorBinding;
import jakarta.interceptor.InvocationContext;

import io.crysknife.tests.gwt2.client.other.BaseWithInit;

/** The beans of the GWT2 scenarios. */
public class Beans {

  @ApplicationScoped
  public static class AppScoped {
  }

  @Singleton
  public static class SingletonBean {
  }

  @Dependent
  public static class DependentBean {
    public String ping() {
      return "ok";
    }
  }

  @Dependent
  public static class CtorBean {
    private final DependentBean dep;

    @Inject
    public CtorBean(DependentBean dep) {
      this.dep = dep;
    }

    public DependentBean dep() {
      return dep;
    }
  }

  /** Counts its instances, to see when a lazy field creates one. */
  @Dependent
  public static class Counted {
    public static int created;

    public Counted() {
      created++;
    }
  }

  @ApplicationScoped
  public static class LazyHolder {
    @Inject
    private Counted counted;

    public Counted counted() {
      return counted;
    }
  }

  @ApplicationScoped
  public static class CycleA {
    @Inject
    private CycleB b;

    public CycleB b() {
      return b;
    }
  }

  @ApplicationScoped
  public static class CycleB {
    @Inject
    private CycleA a;

    public CycleA a() {
      return a;
    }
  }

  @Dependent
  public static class Lifecycle {
    public static int postConstructs;
    public static int preDestroys;

    @PostConstruct
    private void init() {
      postConstructs++;
    }

    @PreDestroy
    private void destroy() {
      preDestroys++;
    }
  }

  @Dependent
  public static class Child extends BaseWithInit {
  }

  public static class Ping {
    public final String text;

    public Ping(String text) {
      this.text = text;
    }
  }

  @ApplicationScoped
  public static class PingObserver {
    private String received;

    private void on(@Observes Ping ping) {
      received = ping.text;
    }

    public String received() {
      return received;
    }
  }

  /** Created by the producer only: it has no no-arg or {@code @Inject} constructor. */
  public static class Handle {
    public int closeCalls;

    public Handle(int unused) {
    }
  }

  @ApplicationScoped
  public static class HandleProducer {
    @Produces
    @Dependent
    public Handle handle() {
      return new Handle(0);
    }

    public void close(@Disposes Handle handle) {
      handle.closeCalls++;
    }
  }

  @Inherited
  @InterceptorBinding
  @Retention(RetentionPolicy.RUNTIME)
  @Target({ElementType.METHOD, ElementType.TYPE})
  public @interface Traced {
  }

  @ApplicationScoped
  public static class Trace {
    public String seen;
  }

  @Dependent
  @Interceptor
  @Traced
  public static class TracingInterceptor {
    @Inject
    Trace trace;

    @AroundInvoke
    public Object trace(InvocationContext context) throws Exception {
      trace.seen = String.valueOf(context.getParameters()[0]);
      return "[" + context.proceed() + "]";
    }
  }

  @ApplicationScoped
  public static class TracedBean {
    @Traced
    public String hello(String name) {
      return "hello " + name;
    }
  }

  public interface HasDefault<X> {
    default <T> T echo(T t) {
      return t;
    }

    default X self(X x) {
      return x;
    }
  }

  /**
   * Its injected field is never read. Its JSNI accessors still keep it in the build, so it gets a
   * trap like any other field; the app must start all the same.
   */
  @ApplicationScoped
  public static class UnreadField {
    @Inject
    private DependentBean never;

    public String ping() {
      return "ok";
    }
  }

  public static class ValidatedOrder {
    @jakarta.validation.constraints.NotBlank
    private final String name;

    public ValidatedOrder(String name) {
      this.name = name;
    }

    public String getName() {
      return name;
    }
  }

  /** Parameters and return values validated on each call. */
  @Dependent
  public static class ValidatedOrders {
    public String save(@jakarta.validation.Valid ValidatedOrder order,
        @jakarta.validation.constraints.NotBlank String comment) {
      return "saved " + order.getName();
    }

    @jakarta.validation.constraints.NotNull
    public String find(@jakarta.validation.constraints.Min(1) int id) {
      return id == 2 ? null : "order " + id;
    }

    public String tag(@MaxWords(max = 2) String label) {
      return label;
    }
  }

  /** A user constraint with its own validator, which gets the attribute through initialize. */
  @jakarta.validation.Constraint(validatedBy = MaxWordsValidator.class)
  @Target({ElementType.FIELD, ElementType.METHOD, ElementType.PARAMETER})
  @Retention(RetentionPolicy.RUNTIME)
  public @interface MaxWords {
    int max();

    String message() default "must have at most {max} words";

    Class<?>[] groups() default {};

    Class<? extends jakarta.validation.Payload>[] payload() default {};
  }

  public static class MaxWordsValidator
      implements jakarta.validation.ConstraintValidator<MaxWords, String> {
    private int max;

    public void initialize(int max) {
      this.max = max;
    }

    @Override
    public boolean isValid(String value, jakarta.validation.ConstraintValidatorContext context) {
      return value == null || value.trim().split(" +").length <= max;
    }
  }
}
