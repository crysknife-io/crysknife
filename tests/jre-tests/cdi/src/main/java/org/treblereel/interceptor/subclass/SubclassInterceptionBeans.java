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
package org.treblereel.interceptor.subclass;

import java.io.IOException;
import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.ArrayList;
import java.util.List;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.interceptor.AroundInvoke;
import jakarta.interceptor.Interceptor;
import jakarta.interceptor.InterceptorBinding;
import jakarta.interceptor.InvocationContext;

/** Beans intercepted through a generated subclass, for {@code SubclassInterceptionTest}. */
public class SubclassInterceptionBeans {

  @Inherited
  @InterceptorBinding
  @Retention(RetentionPolicy.RUNTIME)
  @Target({ElementType.METHOD, ElementType.TYPE})
  public @interface Traced {
  }

  /** What the interceptor saw, in order. */
  @ApplicationScoped
  public static class Trace {

    public final List<String> calls = new ArrayList<>();
    public final List<String> methods = new ArrayList<>();
  }

  @Dependent
  @Interceptor
  @Traced
  public static class TracingInterceptor {

    @Inject
    Trace trace;

    @AroundInvoke
    public Object trace(InvocationContext ctx) throws Exception {
      Object[] params = ctx.getParameters();
      trace.calls.add("args:" + params.length);
      trace.methods.add(ctx.getMethod().getDeclaringClass().getSimpleName() + "."
          + ctx.getMethod().getName());
      if (params.length == 2 && params[0] instanceof Integer) {
        // the interceptor may change the arguments
        ctx.setParameters(new Object[] {((Integer) params[0]) * 10, params[1]});
      }
      return ctx.proceed();
    }
  }

  /** Methods whose calls Closure removed when they were intercepted through a JS Proxy. */
  @Dependent
  public static class ProbeBean {

    public int touched;

    @Traced
    public String pure() {
      return "pure";
    }

    @Traced
    public void empty() {
    }

    @Traced
    public void touch() {
      touched++;
    }

    @Traced
    public int add(int a, int b) {
      return a + b;
    }

    @Traced
    public String load(String name) throws IOException {
      if (name.isEmpty()) {
        throw new IOException("empty name");
      }
      return "loaded " + name;
    }

    @Traced
    public <E> E first(List<E> list) {
      return list.get(0);
    }

    @Traced
    public String outer() {
      return "outer+" + inner();
    }

    @Traced
    public String inner() {
      return "inner";
    }

    public String notTraced() {
      return "notTraced";
    }
  }

  public static class GenericBase<T> {

    public T echo(T value) {
      return value;
    }

    protected int count(int... values) {
      return values.length;
    }

    public final String fixed() {
      return "fixed";
    }
  }

  @Dependent
  public static class Dep {
  }

  /** Signatures the generated subclass must override: it is compiled by the JRE build. */
  @Traced
  @Dependent
  public static class SignaturesBean extends GenericBase<String> {

    private final Dep dep;

    @Inject
    public SignaturesBean(Dep dep) {
      this.dep = dep;
    }

    public Dep dep() {
      return dep;
    }

    public char letter(char c, long l, double d) {
      return c;
    }

    public String read(String name) throws IOException, java.io.FileNotFoundException {
      if (name.isEmpty()) {
        throw new java.io.FileNotFoundException("no name");
      }
      return name;
    }

    public Object any() throws Exception {
      throw new Exception("any");
    }

    public <E extends Comparable<E>> E max(List<? extends E> list) {
      return list.get(0);
    }

    public String[] array(String[][] matrix) {
      return matrix[0];
    }

    private String hidden() {
      return "hidden";
    }

    public int countTwo() {
      return count(1, 2);
    }

    public String callsHidden() {
      return hidden();
    }

    public static String util() {
      return "util";
    }
  }

  public static class TracedBase {

    public String inherited() {
      return "inherited";
    }

    @Traced
    public String marked() {
      return "marked";
    }

    public String overridden() {
      return "base";
    }
  }

  /** Its class binding applies to the methods it inherits too. */
  @Dependent
  @Traced
  public static class ClassTracedChild extends TracedBase {

    @Override
    public String overridden() {
      return "child";
    }
  }

  /** Inherits a method with a binding of its own, and nothing else is bound. */
  @Dependent
  public static class MarkedChild extends TracedBase {
  }

  /** Inherits the class binding of its superclass, which is {@code @Inherited}. */
  @Traced
  public static class TracedParent {

    public String parent() {
      return "parent";
    }
  }

  @Dependent
  public static class InheritsClassBinding extends TracedParent {

    public String own() {
      return "own";
    }
  }

  public enum Color {
    RED, GREEN
  }

  public interface Mapper<A, B> {

    B map(A value);
  }

  /** Generic methods of a superclass, which the bean binds to concrete types. */
  public abstract static class AbstractRepo<K extends Comparable<K>, V> {

    public java.util.Map<K, List<? extends V>> group(java.util.Collection<? extends V> values,
        java.util.function.Function<? super V, ? extends K> key) {
      java.util.Map<K, List<? extends V>> result = new java.util.TreeMap<>();
      for (V value : values) {
        List<V> list = new ArrayList<>();
        list.add(value);
        result.put(key.apply(value), list);
      }
      return result;
    }

    public <R extends java.util.Collection<? super V>> R into(R target, V value) {
      target.add(value);
      return target;
    }

    public V[] fill(V[] array, V value) {
      for (int i = 0; i < array.length; i++) {
        array[i] = value;
      }
      return array;
    }

    public java.util.Optional<V> find(K key) {
      return java.util.Optional.empty();
    }
  }

  /** Complex generic signatures: the subclass overrides them all. */
  @Traced
  @Dependent
  public static class GenericsBean extends AbstractRepo<String, List<Integer>>
      implements Mapper<String, Integer> {

    @Override
    public Integer map(String value) {
      return value.length();
    }

    public <T extends Number & Comparable<T>> T maxOf(List<? extends T> values) {
      T max = values.get(0);
      for (T value : values) {
        if (value.compareTo(max) > 0) {
          max = value;
        }
      }
      return max;
    }

    public <X extends Exception> String failWith(java.util.function.Supplier<X> error) throws X {
      throw error.get();
    }

    public java.util.Map<String, java.util.Map<Integer, List<? super Integer>>> nested() {
      java.util.Map<Integer, List<? super Integer>> inner = new java.util.HashMap<>();
      List<Object> list = new ArrayList<>();
      list.add(1);
      inner.put(1, list);
      java.util.Map<String, java.util.Map<Integer, List<? super Integer>>> outer =
          new java.util.HashMap<>();
      outer.put("one", inner);
      return outer;
    }

    @SuppressWarnings("unchecked")
    public <T> List<T>[] arrays(List<T>... lists) {
      return lists;
    }

    public <K2, V2 extends Comparable<? super V2>> java.util.Map.Entry<K2, V2> entry(K2 key,
        V2 value) {
      return new java.util.AbstractMap.SimpleEntry<>(key, value);
    }

    public <E extends Enum<E>> E first(E[] values) {
      return values[0];
    }
  }
}
