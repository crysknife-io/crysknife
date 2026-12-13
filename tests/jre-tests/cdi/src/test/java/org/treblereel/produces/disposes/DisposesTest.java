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
package org.treblereel.produces.disposes;

import io.crysknife.client.ManagedInstance;
import io.crysknife.client.internal.ManagedInstanceImpl;
import org.junit.Before;
import org.junit.Test;
import org.treblereel.AbstractTest;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

public class DisposesTest extends AbstractTest {

  private ResourceProducer producer;

  @Before
  public void lookupProducer() {
    producer = app.beanManager.lookupBean(ResourceProducer.class).getInstance();
    producer.disposed.clear();
    StaticResourceProducer.DISPOSED.clear();
  }

  @Test
  public void destroyingTheOwnerDisposesItsProducedDependencies() {
    ResourceOwner owner = app.beanManager.lookupBean(ResourceOwner.class).getInstance();
    Resource field = owner.resource;
    Resource special = owner.special;
    Resource constructor = owner.constructorResource;
    assertNotSame(field, constructor);

    app.beanManager.destroyBean(owner);

    assertEquals(1, field.closeCalls);
    assertEquals(1, special.closeCalls);
    assertEquals(1, constructor.closeCalls);
    assertEquals(3, producer.disposed.size());
    assertTrue(producer.disposed.stream().anyMatch(r -> r == field));
    assertTrue(producer.disposed.stream().anyMatch(r -> r == special));
    assertTrue(producer.disposed.stream().anyMatch(r -> r == constructor));
  }

  @Test
  public void eachProducerIsDisposedByTheDisposerWithMatchingQualifiers() {
    ResourceOwner owner = app.beanManager.lookupBean(ResourceOwner.class).getInstance();
    Resource field = owner.resource;
    Resource special = owner.special;

    app.beanManager.destroyBean(owner);

    assertEquals("default", field.kind);
    assertEquals("close", field.closedBy);
    assertEquals("special", special.kind);
    assertEquals("closeSpecial", special.closedBy);
  }

  @Test
  public void destroyBeanDisposesAProducedInstance() {
    Resource resource = app.beanManager.lookupBean(Resource.class).getInstance();

    app.beanManager.destroyBean(resource);

    assertEquals(1, resource.closeCalls);
    assertEquals(1, producer.disposed.size());
    assertSame(resource, producer.disposed.get(0));
  }

  @Test
  public void aProducedInstanceIsDisposedOnlyOnce() {
    Resource resource = app.beanManager.lookupBean(Resource.class).getInstance();

    app.beanManager.destroyBean(resource);
    app.beanManager.destroyBean(resource);

    assertEquals(1, resource.closeCalls);
  }

  @Test
  public void managedInstanceDestroyDisposesTheProducedInstance() {
    ManagedInstance<Resource> instances = new ManagedInstanceImpl<>(app.beanManager, Resource.class);
    Resource first = instances.get();
    Resource second = instances.get();

    instances.destroy(first);

    assertEquals(1, first.closeCalls);
    assertEquals(0, second.closeCalls);

    instances.destroyAll();

    assertEquals(1, first.closeCalls);
    assertEquals(1, second.closeCalls);
  }

  @Test
  public void staticDisposerDisposesStaticProducerInstances() {
    StaticResource resource = app.beanManager.lookupBean(StaticResource.class).getInstance();

    app.beanManager.destroyBean(resource);

    assertEquals(1, resource.closeCalls);
    assertEquals(1, StaticResourceProducer.DISPOSED.size());
    assertSame(resource, StaticResourceProducer.DISPOSED.get(0));
  }

  @Test
  public void destroyingANormalScopedProductDisposesItAndAFreshOneIsProduced() {
    SharedResource first = app.beanManager.lookupBean(SharedResource.class).getInstance();
    assertSame(first, app.beanManager.lookupBean(SharedResource.class).getInstance());

    app.beanManager.destroyBean(first);

    assertEquals(1, first.closeCalls);
    SharedResource second = app.beanManager.lookupBean(SharedResource.class).getInstance();
    assertNotSame(first, second);
    assertEquals(0, second.closeCalls);
  }

  @Test
  public void productsWithoutADisposerAreUnaffected() {
    // QualifierBean producers declare no disposer: destroying them must not fail
    Object bean = app.beanManager
        .lookupBean(org.treblereel.produces.qualifier.QualifierBean.class).getInstance();
    app.beanManager.destroyBean(bean);
  }
}
