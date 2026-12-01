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

import java.util.ArrayList;
import java.util.List;

import com.google.j2cl.junit.apt.J2clTestInput;
import io.crysknife.client.BeanManager;
import io.crysknife.client.BeanManagerImpl;
import io.crysknife.client.ManagedInstance;
import io.crysknife.client.internal.ManagedInstanceImpl;
import io.crysknife.client.internal.event.ObserverRegistry;
import io.crysknife.client.internal.weak.WeakMap;
import io.crysknife.client.internal.weak.WeakSet;
import io.crysknife.tests.commons.IdentityLifecycleBeans.ConstructorOwner;
import io.crysknife.tests.commons.IdentityLifecycleBeans.EqualDependentBean;
import io.crysknife.tests.commons.IdentityLifecycleBeans.EqualFieldOwner;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertTrue;

@J2clTestInput(InstanceIdentityTest.class)
public class InstanceIdentityTest {

  private BeanManager beanManager;

  @Before
  public void setUp() {
    new AppBootstrap(new App()).initialize();
    beanManager = BeanManagerImpl.get();
  }

  @Test
  public void testEqualOwnersDestroyOnlyTheirOwnFieldDependencies() {
    EqualFieldOwner first = beanManager.lookupBean(EqualFieldOwner.class).getInstance();
    EqualFieldOwner second = beanManager.lookupBean(EqualFieldOwner.class).getInstance();
    assertNotSame(first, second);
    assertEquals(first, second);
    EqualDependentBean firstChild = first.first;
    EqualDependentBean firstOtherChild = first.second;
    EqualDependentBean secondChild = second.first;
    EqualDependentBean secondOtherChild = second.second;
    assertNotSame(firstChild, firstOtherChild);
    assertEquals(firstChild, firstOtherChild);

    beanManager.destroyBean(first);

    assertEquals(1, first.destroyCalls);
    assertEquals(1, firstChild.destroyCalls);
    assertEquals(1, firstOtherChild.destroyCalls);
    assertEquals(0, second.destroyCalls);
    assertEquals(0, secondChild.destroyCalls);
    assertEquals(0, secondOtherChild.destroyCalls);
    second.key++;
    secondChild.key++;
    secondOtherChild.key++;

    beanManager.destroyBean(second);

    assertEquals(1, second.destroyCalls);
    assertEquals(1, secondChild.destroyCalls);
    assertEquals(1, secondOtherChild.destroyCalls);
  }

  @Test
  public void testEqualConstructorDependenciesAreBothDestroyed() {
    ConstructorOwner owner = beanManager.lookupBean(ConstructorOwner.class).getInstance();
    assertNotSame(owner.first, owner.second);
    assertEquals(owner.first, owner.second);

    beanManager.destroyBean(owner);

    assertEquals(1, owner.first.destroyCalls);
    assertEquals(1, owner.second.destroyCalls);
  }

  @Test
  public void testManagedInstanceKeepsEqualInstanceAfterDestroy() {
    ManagedInstance<EqualDependentBean> instances =
        new ManagedInstanceImpl<>(beanManager, EqualDependentBean.class);
    EqualDependentBean first = instances.get();
    EqualDependentBean second = instances.get();
    assertNotSame(first, second);
    assertEquals(first, second);

    instances.destroy(first);
    assertEquals(1, first.destroyCalls);
    assertEquals(0, second.destroyCalls);
    second.key++;
    instances.destroyAll();

    assertEquals(1, first.destroyCalls);
    assertEquals(1, second.destroyCalls);
  }

  @Test
  public void testEqualObserverOwnersKeepOrderAndSeparateSubscriptions() {
    ObserverRegistry registry = new ObserverRegistry();
    EqualDependentBean first = new EqualDependentBean();
    EqualDependentBean second = new EqualDependentBean();
    List<String> log = new ArrayList<>();
    registry.subscribe(String.class, first, e -> log.add("first-1"));
    registry.subscribe(String.class, second, e -> log.add("second"));
    registry.subscribe(String.class, first, e -> log.add("first-2"));
    registry.fire(String.class, "event");
    assertEquals(List.of("first-1", "first-2", "second"), log);

    first.key++;
    registry.unsubscribeAll(first);
    log.clear();
    registry.fire(String.class, "event");

    assertEquals(List.of("second"), log);
  }

  @Test
  public void testWeakMapKeysUseIdentity() {
    WeakMap<EqualDependentBean, String> map = new WeakMap<>();
    EqualDependentBean first = new EqualDependentBean();
    EqualDependentBean second = new EqualDependentBean();
    map.set(first, "first");
    map.set(second, "second");
    assertEquals("first", map.get(first));
    assertEquals("second", map.get(second));

    first.key++;
    assertTrue(map.delete(first));
    assertFalse(map.has(first));
    assertTrue(map.has(second));
    assertEquals("second", map.get(second));
  }

  @Test
  public void testWeakSetInstancesUseIdentity() {
    WeakSet<EqualDependentBean> set = new WeakSet<>();
    EqualDependentBean first = new EqualDependentBean();
    EqualDependentBean second = new EqualDependentBean();
    set.add(first);
    set.add(second);

    first.key++;
    assertTrue(set.delete(first));
    assertFalse(set.has(first));
    assertTrue(set.has(second));
    assertTrue(set.delete(second));
  }
}
