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

import java.lang.ref.WeakReference;

import org.junit.Test;
import org.treblereel.AbstractTest;
import org.treblereel.lifecycle.identity.IdentityLifecycleBeans.ConstructorOwner;
import org.treblereel.lifecycle.identity.IdentityLifecycleBeans.EqualFieldOwner;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/**
 * A {@code @Dependent} bean that is never destroyed must not be kept alive by its factory: the
 * factory remembers its {@code @Dependent} dependencies only while the bean itself is reachable.
 */
public class UndestroyedDependentGcTest extends AbstractTest {

  @Test
  public void testOwnerWithDependentFieldsIsCollected() {
    assertCollected(fieldOwner());
  }

  @Test
  public void testOwnerWithDependentConstructorParametersIsCollected() {
    assertCollected(constructorOwner());
  }

  /** The dependencies of a bean that is still reachable are still destroyed with it. */
  @Test
  public void testReachableOwnerStillDestroysItsDependencies() {
    fieldOwner();
    EqualFieldOwner kept = app.beanManager.lookupBean(EqualFieldOwner.class).getInstance();
    assertEquals(2, kept.first.key + kept.second.key);
    collectGarbage();

    app.beanManager.destroyBean(kept);

    assertEquals(1, kept.destroyCalls);
    assertEquals(1, kept.first.destroyCalls);
    assertEquals(1, kept.second.destroyCalls);
  }

  private WeakReference<EqualFieldOwner> fieldOwner() {
    EqualFieldOwner owner = app.beanManager.lookupBean(EqualFieldOwner.class).getInstance();
    // reading the fields injects the dependencies, which the factory then records
    assertEquals(2, owner.first.key + owner.second.key);
    return new WeakReference<>(owner);
  }

  private WeakReference<ConstructorOwner> constructorOwner() {
    ConstructorOwner owner = app.beanManager.lookupBean(ConstructorOwner.class).getInstance();
    assertEquals(2, owner.first.key + owner.second.key);
    return new WeakReference<>(owner);
  }

  private static void assertCollected(WeakReference<?> reference) {
    for (int i = 0; i < 50 && reference.get() != null; i++) {
      collectGarbage();
    }
    assertNull("the undestroyed bean is still strongly reachable", reference.get());
  }

  private static void collectGarbage() {
    System.gc();
    try {
      Thread.sleep(10);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
  }
}
