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

import com.google.j2cl.junit.apt.J2clTestInput;
import io.crysknife.client.BeanManager;
import io.crysknife.client.BeanManagerImpl;
import io.crysknife.tests.commons.DisposerBeans.Handle;
import io.crysknife.tests.commons.DisposerBeans.HandleOwner;
import io.crysknife.tests.commons.DisposerBeans.HandleProducer;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/** Disposer methods in J2CL, where the bean pool is a JS WeakMap and beans are JS proxies. */
@J2clTestInput(DisposesTest.class)
public class DisposesTest {

  private BeanManager beanManager;
  private HandleProducer producer;

  @Before
  public void setUp() {
    new AppBootstrap(new App()).initialize();
    beanManager = BeanManagerImpl.get();
    producer = beanManager.lookupBean(HandleProducer.class).getInstance();
    producer.disposed.clear();
  }

  @Test
  public void destroyingTheOwnerDisposesItsProducedDependencies() {
    HandleOwner owner = beanManager.lookupBean(HandleOwner.class).getInstance();
    Handle field = owner.handle;
    Handle constructor = owner.constructorHandle;
    assertNotSame(field, constructor);

    beanManager.destroyBean(owner);

    assertEquals(1, field.closeCalls);
    assertEquals(1, constructor.closeCalls);
    assertEquals(2, producer.disposed.size());
    assertTrue(producer.disposed.contains(field));
    assertTrue(producer.disposed.contains(constructor));
  }

  @Test
  public void destroyBeanDisposesAProducedInstanceOnce() {
    Handle handle = beanManager.lookupBean(Handle.class).getInstance();

    beanManager.destroyBean(handle);
    beanManager.destroyBean(handle);

    assertEquals(1, handle.closeCalls);
    assertEquals(1, producer.disposed.size());
    assertSame(handle, producer.disposed.get(0));
  }
}
