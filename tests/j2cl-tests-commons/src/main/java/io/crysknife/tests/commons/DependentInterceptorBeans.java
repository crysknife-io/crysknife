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

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.ArrayList;
import java.util.List;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import jakarta.decorator.Decorator;
import jakarta.decorator.Delegate;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.interceptor.AroundInvoke;
import jakarta.interceptor.Interceptor;
import jakarta.interceptor.InterceptorBinding;
import jakarta.interceptor.InvocationContext;

/** {@code @Dependent} interceptors and decorators, for {@code DependentInterceptorTest}. */
public class DependentInterceptorBeans {

  @InterceptorBinding
  @Retention(RetentionPolicy.RUNTIME)
  @Target({ElementType.METHOD, ElementType.TYPE})
  public @interface Counted {
  }

  /** The interceptor and decorator instances created and destroyed. */
  @ApplicationScoped
  public static class Log {

    public final List<Object> created = new ArrayList<>();
    public final List<Object> destroyed = new ArrayList<>();

    public void clear() {
      created.clear();
      destroyed.clear();
    }
  }

  @Dependent
  @Interceptor
  @Counted
  public static class CountingInterceptor {

    @Inject
    Log log;

    public int calls;

    @PostConstruct
    void init() {
      log.created.add(this);
    }

    @PreDestroy
    void destroy() {
      log.destroyed.add(this);
    }

    @AroundInvoke
    public Object count(InvocationContext ctx) throws Exception {
      calls++;
      return ctx.proceed();
    }
  }

  @InterceptorBinding
  @Retention(RetentionPolicy.RUNTIME)
  @Target({ElementType.METHOD, ElementType.TYPE})
  public @interface UnscopedCounted {
  }

  /** Declares no scope: it is {@code @Dependent}. */
  @Interceptor
  @UnscopedCounted
  public static class UnscopedCountingInterceptor {

    @Inject
    Log log;

    public int calls;

    @PostConstruct
    void init() {
      log.created.add(this);
    }

    @PreDestroy
    void destroy() {
      log.destroyed.add(this);
    }

    @AroundInvoke
    public Object count(InvocationContext ctx) throws Exception {
      calls++;
      return ctx.proceed();
    }
  }

  @Dependent
  public static class UnscopedCountedBean {

    @UnscopedCounted
    public String work() {
      return "work";
    }
  }

  @Dependent
  public static class CountedBean {

    @Counted
    public String work() {
      return "work";
    }
  }

  public interface Counter {

    int next();
  }

  @Dependent
  public static class SimpleCounter implements Counter {

    private int value;

    @Override
    public int next() {
      return ++value;
    }
  }

  @Dependent
  @Decorator
  public static class TracingCounterDecorator implements Counter {

    @Inject
    @Delegate
    Counter delegate;

    @Inject
    Log log;

    public int calls;

    @PostConstruct
    void init() {
      log.created.add(this);
    }

    @PreDestroy
    void destroy() {
      log.destroyed.add(this);
    }

    @Override
    public int next() {
      calls++;
      return delegate.next();
    }
  }

  public interface Gauge {

    int read();
  }

  @Dependent
  public static class SimpleGauge implements Gauge {

    private int value;

    @Override
    public int read() {
      return ++value;
    }
  }

  /** Declares no scope: bound to each instance of the {@code @Dependent} bean it decorates. */
  @Decorator
  public static class UnscopedGaugeDecorator implements Gauge {

    @Inject
    @Delegate
    Gauge delegate;

    @Inject
    Log log;

    public int calls;

    @PostConstruct
    void init() {
      log.created.add(this);
    }

    @PreDestroy
    void destroy() {
      log.destroyed.add(this);
    }

    @Override
    public int read() {
      calls++;
      return delegate.read();
    }
  }

  public interface Meter {

    int measure();
  }

  @ApplicationScoped
  public static class SharedMeter implements Meter {

    private int measures;

    @Override
    public int measure() {
      return ++measures;
    }
  }

  /** Declares no scope: one instance, like the {@code @ApplicationScoped} bean it decorates. */
  @Decorator
  public static class UnscopedMeterDecorator implements Meter {

    @Inject
    @Delegate
    Meter delegate;

    public int calls;

    @Override
    public int measure() {
      calls++;
      return delegate.measure();
    }
  }
}
