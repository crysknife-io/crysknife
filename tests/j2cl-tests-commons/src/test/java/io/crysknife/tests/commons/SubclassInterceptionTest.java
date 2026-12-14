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

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.google.j2cl.junit.apt.J2clTestInput;
import io.crysknife.client.BeanManager;
import io.crysknife.client.BeanManagerImpl;
import io.crysknife.tests.commons.SubclassInterceptionBeans.AbstractRepo;
import io.crysknife.tests.commons.SubclassInterceptionBeans.ClassTracedChild;
import io.crysknife.tests.commons.SubclassInterceptionBeans.Color;
import io.crysknife.tests.commons.SubclassInterceptionBeans.GenericsBean;
import io.crysknife.tests.commons.SubclassInterceptionBeans.InheritsClassBinding;
import io.crysknife.tests.commons.SubclassInterceptionBeans.Mapper;
import io.crysknife.tests.commons.SubclassInterceptionBeans.MarkedChild;
import io.crysknife.tests.commons.SubclassInterceptionBeans.ProbeBean;
import io.crysknife.tests.commons.SubclassInterceptionBeans.Trace;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * Interception through a generated subclass. Unlike the other tests, the results of most calls
 * are not used: ADVANCED must keep a call that only its interceptor makes observable.
 */
@J2clTestInput(SubclassInterceptionTest.class)
public class SubclassInterceptionTest {

  private BeanManager beanManager;
  private Trace trace;
  private ProbeBean bean;

  @Before
  public void setUp() {
    new AppBootstrap(new App()).initialize();
    beanManager = BeanManagerImpl.get();
    trace = beanManager.lookupBean(Trace.class).getInstance();
    trace.calls.clear();
    bean = beanManager.lookupBean(ProbeBean.class).getInstance();
  }

  @Test
  public void aSideEffectFreeCallWithAnUnusedResultIsIntercepted() {
    bean.pure();
    assertEquals(1, trace.calls.size());
  }

  @Test
  public void aCallOfAnEmptyMethodIsIntercepted() {
    bean.empty();
    assertEquals(1, trace.calls.size());
  }

  @Test
  public void aCallWhoseOnlyEffectIsNeverReadIsIntercepted() {
    bean.touch();
    assertEquals(1, trace.calls.size());
  }

  @Test
  public void primitiveArgumentsAndResultsPassThroughTheInterceptor() {
    // the interceptor multiplies the first argument by ten
    assertEquals(32, bean.add(3, 2));
    assertEquals("args:2", trace.calls.get(0));
  }

  @Test
  public void aCheckedExceptionReachesTheCaller() {
    try {
      bean.load("");
      fail("no exception");
    } catch (IOException e) {
      assertEquals("empty name", e.getMessage());
    }
    assertEquals(1, trace.calls.size());
  }

  @Test
  public void genericMethodsAreIntercepted() {
    assertEquals("a", bean.first(Arrays.asList("a", "b")));
    assertEquals(1, trace.calls.size());
  }

  @Test
  public void callsFromInsideTheBeanAreIntercepted() {
    assertEquals("outer+inner", bean.outer());
    assertEquals(2, trace.calls.size());
  }

  @Test
  public void methodsWithoutABindingAreNotIntercepted() {
    assertEquals("notTraced", bean.notTraced());
    assertTrue(trace.calls.isEmpty());
  }

  @Test
  public void aClassBindingAppliesToInheritedMethods() {
    ClassTracedChild child = beanManager.lookupBean(ClassTracedChild.class).getInstance();
    assertEquals("inherited", child.inherited());
    assertEquals("child", child.overridden());
    assertEquals("marked", child.marked());
    assertEquals(3, trace.calls.size());
  }

  @Test
  public void anInheritedMethodKeepsItsOwnBinding() {
    MarkedChild child = beanManager.lookupBean(MarkedChild.class).getInstance();
    assertEquals("marked", child.marked());
    assertEquals(1, trace.calls.size());
    assertEquals("inherited", child.inherited());
    assertEquals(1, trace.calls.size());
  }

  @Test
  public void anInheritedClassBindingApplies() {
    InheritsClassBinding bean = beanManager.lookupBean(InheritsClassBinding.class).getInstance();
    assertEquals("own", bean.own());
    assertEquals("parent", bean.parent());
    assertEquals(2, trace.calls.size());
  }

  @Test
  public void complexGenericSignaturesAreIntercepted() throws Exception {
    GenericsBean bean = beanManager.lookupBean(GenericsBean.class).getInstance();

    assertEquals(Integer.valueOf(3), bean.map("abc"));
    assertEquals(Integer.valueOf(7), bean.maxOf(Arrays.asList(3, 7, 5)));
    assertEquals(1, bean.nested().get("one").get(1).size());
    assertEquals(2, bean.arrays(Arrays.asList("a"), Arrays.asList("b")).length);
    assertEquals("v", bean.entry("k", "v").getValue());
    assertEquals(Color.GREEN, bean.first(new Color[] {Color.GREEN, Color.RED}));
    assertEquals(1, bean.group(Arrays.asList(Arrays.asList(1), Arrays.asList(2)),
        list -> "key").size());
    assertEquals(1, bean.into(new ArrayList<Object>(), Arrays.asList(1)).size());
    assertEquals(2, bean.fill(new List[2], Arrays.asList(1)).length);
    assertFalse(bean.find("none").isPresent());
    assertEquals(10, trace.calls.size());
  }

  @Test
  public void callsThroughASupertypeAreIntercepted() {
    GenericsBean bean = beanManager.lookupBean(GenericsBean.class).getInstance();
    Mapper<String, Integer> mapper = bean;
    AbstractRepo<String, List<Integer>> repo = bean;

    assertEquals(Integer.valueOf(2), mapper.map("ab"));
    assertFalse(repo.find("none").isPresent());
    assertEquals(2, trace.calls.size());
  }

  @Test
  public void anExceptionDeclaredAsATypeVariablePassesAsItIs() {
    GenericsBean bean = beanManager.lookupBean(GenericsBean.class).getInstance();
    try {
      bean.failWith(() -> new IOException("typed"));
      fail("no exception");
    } catch (IOException e) {
      assertEquals("typed", e.getMessage());
    }
    assertEquals(1, trace.calls.size());
  }
}
