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
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.VariableElement;

import io.crysknife.platform.gwt2.Gwt2Accessors;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

public class Gwt2AccessorsTest {

  private static final String BEAN = "package p;\n"
      + "public class Bean {\n"
      + "  private Object dep;\n"
      + "  private void init() {}\n"
      + "  private void init(String s) {}\n"
      + "  private void m(long a) {}\n"
      + "  private void n(int a) {}\n"
      + "}\n";

  private static final String OUTER = "package p;\n"
      + "public class Outer { static class Inner { private void run() {} } }\n";

  private static final String UNSAFE = "@com.google.gwt.core.client.UnsafeNativeLong";

  private ProcessorTestCompiler.Result compile(java.util.function.Consumer<ModelProcessor> test)
      throws IOException {
    ProcessorTestCompiler.Result result = ProcessorTestCompiler.compileWithProcessor(
        Map.of("p/Bean", BEAN, "p/Outer", OUTER), new ModelProcessor(test));
    assertTrue(result.errors.toString(), result.success);
    return result;
  }

  @Test
  public void overloadsGetDistinctNames() throws IOException {
    AtomicReference<List<String>> calls = new AtomicReference<>();
    compile(m -> {
      Gwt2Accessors accessors = new Gwt2Accessors(m.env());
      ExecutableElement first = (ExecutableElement) m.member("p.Bean", "init", 0);
      ExecutableElement second = (ExecutableElement) m.member("p.Bean", "init", 1);
      calls.set(List.of(accessors.call(first, "instance", List.of()),
          accessors.call(second, "instance", List.of("s")),
          accessors.call(first, "other", List.of())));
    });
    assertEquals("p.Bean_JsniAccess.call_init_0(instance)", calls.get().get(0));
    assertNotEquals(calls.get().get(0).replace("(instance)", ""),
        calls.get().get(1).replace("(instance, s)", ""));
    assertEquals("p.Bean_JsniAccess.call_init_1(instance, s)", calls.get().get(1));
    assertEquals("p.Bean_JsniAccess.call_init_0(other)", calls.get().get(2));
  }

  @Test
  public void longParameterIsMarked() throws IOException {
    ProcessorTestCompiler.Result result = compile(m -> {
      Gwt2Accessors accessors = new Gwt2Accessors(m.env());
      accessors.call((ExecutableElement) m.member("p.Bean", "m"), "instance", List.of("1L"));
      accessors.call((ExecutableElement) m.member("p.Bean", "n"), "instance", List.of("1"));
      accessors.write();
    });
    String source = result.generated("p/Bean_JsniAccess.java");
    String beforeM = source.substring(0, source.indexOf("call_m_"));
    String beforeN = source.substring(source.indexOf("call_m_"), source.indexOf("call_n_"));
    assertTrue(source, beforeM.contains(UNSAFE));
    assertFalse(source, beforeN.contains(UNSAFE));
    assertTrue(source, source.contains("long p0"));
  }

  @Test
  public void writesOneClassPerDeclaringType() throws IOException {
    AtomicReference<String> names = new AtomicReference<>();
    ProcessorTestCompiler.Result result = compile(m -> {
      Gwt2Accessors accessors = new Gwt2Accessors(m.env());
      VariableElement dep = (VariableElement) m.member("p.Bean", "dep");
      names.set(accessors.getter(dep) + " " + accessors.setter(dep));
      accessors.call((ExecutableElement) m.member("p.Outer.Inner", "run"), "instance",
          List.of());
      accessors.write();
    });
    assertEquals("p.Bean_JsniAccess.get_dep p.Bean_JsniAccess.set_dep", names.get());
    String bean = result.generated("p/Bean_JsniAccess.java");
    String inner = result.generated("p/Outer_Inner_JsniAccess.java");
    assertTrue(bean, bean.contains("/*-{"));
    assertTrue(bean, bean.contains("return instance.@p.Bean::dep;"));
    assertTrue(bean, bean.contains("instance.@p.Bean::dep = value;"));
    assertTrue(inner, inner.contains("instance.@p.Outer.Inner::run()();"));
    assertTrue(inner, inner.contains("public final class Outer_Inner_JsniAccess"));
  }

  /** A later round hands out new member objects for the same members: one accessor each. */
  @Test
  public void sameMemberFromAnotherRoundGetsOneAccessor() throws IOException {
    AtomicReference<List<String>> calls = new AtomicReference<>();
    ProcessorTestCompiler.Result result = compile(m -> {
      Gwt2Accessors accessors = new Gwt2Accessors(m.env());
      VariableElement dep = (VariableElement) m.member("p.Bean", "dep");
      ExecutableElement init = (ExecutableElement) m.member("p.Bean", "init", 0);
      accessors.getter(dep);
      accessors.getter(reentered(dep, VariableElement.class));
      calls.set(List.of(accessors.call(init, "instance", List.of()),
          accessors.call(reentered(init, ExecutableElement.class), "instance", List.of())));
      accessors.write();
    });
    assertEquals(calls.get().get(0), calls.get().get(1));
    String bean = result.generated("p/Bean_JsniAccess.java");
    assertEquals(bean, 1, bean.split("get_dep\\(", -1).length - 1);
    assertEquals(bean, 1, bean.split("call_init_", -1).length - 1);
  }

  /** The same member as a different, unequal object, as javac re-enters members each round. */
  @SuppressWarnings("unchecked")
  private static <T> T reentered(T member, Class<T> type) {
    return (T) java.lang.reflect.Proxy.newProxyInstance(type.getClassLoader(),
        new Class<?>[] {type}, (proxy, method, args) -> {
          if (method.getName().equals("equals")) {
            return proxy == args[0];
          }
          if (method.getName().equals("hashCode")) {
            return System.identityHashCode(proxy);
          }
          return method.invoke(member, args);
        });
  }
}
