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
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;

import javax.lang.model.element.VariableElement;

import io.crysknife.generator.context.IOCContext;
import io.crysknife.platform.MemberAccess;
import io.crysknife.platform.gwt2.Gwt2Accessors;
import io.crysknife.platform.gwt2.Gwt2MemberAccess;
import io.crysknife.platform.j2cl.J2clMemberAccess;
import io.crysknife.platform.jre.JreMemberAccess;
import org.junit.Test;
import org.mockito.Mockito;
import org.treblereel.j2cl.processors.utils.J2CLUtils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.when;

/** Field reads and writes of generated code, as each platform's {@link MemberAccess} writes them. */
public class FieldAccessTest {

  private static final String BEAN = "package p;\n"
      + "public class Bean { private Object dep; private long big; private int small; }\n";

  private static final String BASE = "package q;\n"
      + "public class Base { private Object inherited; }\n";

  private static final String SUB = "package p;\n"
      + "public class Sub extends q.Base {}\n";

  private static final String UNSAFE = "@com.google.gwt.core.client.UnsafeNativeLong";

  /** Runs {@code test} on the compiler's model; it gets the model and returns a result. */
  private static <T> T run(Function<ModelProcessor, T> test) throws IOException {
    AtomicReference<T> result = new AtomicReference<>();
    ProcessorTestCompiler.Result compiled = ProcessorTestCompiler.compileWithProcessor(
        Map.of("p/Bean", BEAN, "q/Base", BASE, "p/Sub", SUB),
        new ModelProcessor(m -> result.set(test.apply(m))));
    assertTrue(compiled.errors.toString(), compiled.success);
    return result.get();
  }

  private static IOCContext context(ModelProcessor m) {
    IOCContext context = Mockito.mock(IOCContext.class, Mockito.RETURNS_DEEP_STUBS);
    when(context.getGenerationContext().getProcessingEnvironment()).thenReturn(m.env());
    return context;
  }

  private static VariableElement field(ModelProcessor m, String type, String name) {
    return (VariableElement) m.member(type, name);
  }

  private static String mangled(ModelProcessor m) {
    return new J2CLUtils(m.env()).getVariableMangledName(field(m, "p.Bean", "dep"));
  }

  @Test
  public void j2clFieldGet() throws IOException {
    String[] got = run(m -> new String[] {mangled(m),
        new J2clMemberAccess(context(m)).fieldGetSource(field(m, "p.Bean", "dep"), "instance")});
    assertEquals("Js.asPropertyMap(instance).get(Reflect.objectProperty(\"" + got[0]
        + "\", instance))", got[1]);
  }

  @Test
  public void j2clFieldSet() throws IOException {
    String[] got = run(m -> new String[] {mangled(m), new J2clMemberAccess(context(m))
        .fieldSetSource(field(m, "p.Bean", "dep"), "instance", "v")});
    assertEquals("Js.asPropertyMap(instance).set(Reflect.objectProperty(\"" + got[0]
        + "\", instance), v)", got[1]);
  }

  @Test
  public void jreMatchesJ2cl() throws IOException {
    String[] got = run(m -> {
      VariableElement dep = field(m, "p.Bean", "dep");
      MemberAccess j2cl = new J2clMemberAccess(context(m));
      MemberAccess jre = new JreMemberAccess(context(m));
      return new String[] {j2cl.fieldGetSource(dep, "instance"), jre.fieldGetSource(dep, "instance"),
          j2cl.fieldSetSource(dep, "instance", "v"), jre.fieldSetSource(dep, "instance", "v")};
    });
    assertEquals(got[0], got[1]);
    assertEquals(got[2], got[3]);
  }

  @Test
  public void gwt2FieldGet() throws IOException {
    assertEquals("p.Bean_JsniAccess.get_dep(instance)", run(m -> new Gwt2MemberAccess(context(m),
        new Gwt2Accessors(m.env())).fieldGetSource(field(m, "p.Bean", "dep"), "instance")));
  }

  @Test
  public void gwt2FieldSet() throws IOException {
    assertEquals("p.Bean_JsniAccess.set_dep(instance, v)", run(m -> new Gwt2MemberAccess(
        context(m), new Gwt2Accessors(m.env())).fieldSetSource(field(m, "p.Bean", "dep"),
        "instance", "v")));
  }

  @Test
  public void superclassFieldUsesDeclaringTypeAccessor() throws IOException {
    assertEquals("q.Base_JsniAccess.get_inherited(instance)", run(m -> new Gwt2MemberAccess(
        context(m), new Gwt2Accessors(m.env())).fieldGetSource(
        field(m, "q.Base", "inherited"), "instance")));
  }

  @Test
  public void longFieldAccessorIsMarked() throws IOException {
    AtomicReference<String> source = new AtomicReference<>();
    ProcessorTestCompiler.Result result = ProcessorTestCompiler.compileWithProcessor(
        Map.of("p/Bean", BEAN, "q/Base", BASE, "p/Sub", SUB), new ModelProcessor(m -> {
          Gwt2Accessors accessors = new Gwt2Accessors(m.env());
          MemberAccess access = new Gwt2MemberAccess(context(m), accessors);
          VariableElement big = field(m, "p.Bean", "big");
          VariableElement small = field(m, "p.Bean", "small");
          access.fieldGetSource(big, "instance");
          access.fieldSetSource(big, "instance", "1L");
          access.fieldGetSource(small, "instance");
          access.fieldSetSource(small, "instance", "1");
          accessors.write();
        }));
    assertTrue(result.errors.toString(), result.success);
    source.set(result.generated("p/Bean_JsniAccess.java"));
    String bean = source.get();
    String big = bean.substring(0, bean.indexOf("get_small"));
    assertEquals(bean, 2, big.split(java.util.regex.Pattern.quote(UNSAFE), -1).length - 1);
    assertTrue(bean, bean.contains("public static native long get_big(Object instance)"));
    assertTrue(bean, bean.contains("public static native void set_big(Object instance, long value)"));
    assertTrue(bean, bean.contains("public static native int get_small(Object instance)"));
    assertTrue(bean, bean.contains("public static native void set_small(Object instance, int value)"));
    assertEquals(bean, 2, bean.split(java.util.regex.Pattern.quote(UNSAFE), -1).length - 1);
  }
}
