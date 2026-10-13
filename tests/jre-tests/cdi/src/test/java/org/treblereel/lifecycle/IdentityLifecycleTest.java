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

package org.treblereel.lifecycle;

import io.crysknife.client.ManagedInstance;
import io.crysknife.client.internal.ManagedInstanceImpl;
import org.junit.Test;
import org.treblereel.AbstractTest;
import org.treblereel.lifecycle.identity.IdentityLifecycleBeans.ConstructorOwner;
import org.treblereel.lifecycle.identity.IdentityLifecycleBeans.EqualDependentBean;
import org.treblereel.lifecycle.identity.IdentityLifecycleBeans.EqualFieldOwner;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertTrue;

public class IdentityLifecycleTest extends AbstractTest {

  @Test
  public void testEqualOwnersDestroyOnlyTheirOwnFieldDependencies() {
    EqualFieldOwner first = app.beanManager.lookupBean(EqualFieldOwner.class).getInstance();
    EqualFieldOwner second = app.beanManager.lookupBean(EqualFieldOwner.class).getInstance();
    assertNotSame(first, second);
    assertEquals(first, second);
    assertNotSame(first.first, first.second);
    assertEquals(first.first, first.second);

    app.beanManager.destroyBean(first);

    assertEquals(1, first.destroyCalls);
    assertEquals(1, first.first.destroyCalls);
    assertEquals(1, first.second.destroyCalls);
    assertEquals(0, second.destroyCalls);
    assertEquals(0, second.first.destroyCalls);
    assertEquals(0, second.second.destroyCalls);
    assertTrue(app.beanManager.lookupBeanDefinition(second).isPresent());

    app.beanManager.destroyBean(second);

    assertEquals(1, second.destroyCalls);
    assertEquals(1, second.first.destroyCalls);
    assertEquals(1, second.second.destroyCalls);
  }

  @Test
  public void testEqualConstructorDependenciesAreBothDestroyed() {
    ConstructorOwner owner = app.beanManager.lookupBean(ConstructorOwner.class).getInstance();
    assertNotSame(owner.first, owner.second);
    assertEquals(owner.first, owner.second);

    app.beanManager.destroyBean(owner);

    assertEquals(1, owner.first.destroyCalls);
    assertEquals(1, owner.second.destroyCalls);
  }

  @Test
  public void testDestroyAfterOwnerAndDependencyHashCodesChange() {
    EqualFieldOwner owner = app.beanManager.lookupBean(EqualFieldOwner.class).getInstance();
    owner.key++;
    owner.first.key++;
    owner.second.key++;

    app.beanManager.destroyBean(owner);

    assertEquals(1, owner.destroyCalls);
    assertEquals(1, owner.first.destroyCalls);
    assertEquals(1, owner.second.destroyCalls);
  }

  @Test
  public void testManagedInstanceDestroysAllEqualInstances() {
    ManagedInstance<EqualDependentBean> instances =
        new ManagedInstanceImpl<>(app.beanManager, EqualDependentBean.class);
    EqualDependentBean first = instances.get();
    EqualDependentBean second = instances.get();
    assertNotSame(first, second);
    assertEquals(first, second);

    instances.destroyAll();

    assertEquals(1, first.destroyCalls);
    assertEquals(1, second.destroyCalls);
  }

  @Test
  public void testManagedInstanceDestroyKeepsEqualInstanceTracked() {
    ManagedInstance<EqualDependentBean> instances =
        new ManagedInstanceImpl<>(app.beanManager, EqualDependentBean.class);
    EqualDependentBean first = instances.get();
    EqualDependentBean second = instances.get();

    instances.destroy(first);
    assertEquals(1, first.destroyCalls);
    assertEquals(0, second.destroyCalls);
    instances.destroyAll();

    assertEquals(1, first.destroyCalls);
    assertEquals(1, second.destroyCalls);
  }

  @Test
  public void testManagedInstanceTracksEqualInstancesFromIterators() {
    ManagedInstance<EqualDependentBean> instances =
        new ManagedInstanceImpl<>(app.beanManager, EqualDependentBean.class);
    EqualDependentBean first = instances.iterator().next();
    EqualDependentBean second = instances.iterator().next();
    first.key++;
    second.key++;

    instances.destroyAll();

    assertEquals(1, first.destroyCalls);
    assertEquals(1, second.destroyCalls);
  }
}
