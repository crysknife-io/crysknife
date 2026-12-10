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

package org.treblereel;

import java.util.Collection;
import java.util.Collections;
import java.util.Optional;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Typed;

import io.crysknife.client.internal.AbstractBeanManager;
import io.crysknife.client.internal.BeanFactory;
import io.crysknife.client.internal.IOCResolutionException;
import io.crysknife.client.internal.QualifierUtil;
import io.crysknife.client.internal.SyncBeanDefImpl;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.fail;

/**
 * A bean found without qualifiers, or with {@code @Default}, is resolved once; a registration
 * resolves it again.
 */
public class BeanLookupCacheTest {

  private AbstractBeanManager beanManager;

  @Before
  public void setUp() {
    // a manager of its own: the registrations here stay out of the application's
    beanManager = new AbstractBeanManager() {};
  }

  @Test
  public void testRepeatedLookupIsResolvedOnce() {
    CountingDef<One> one = new CountingDef<>(One.class);
    beanManager.register(one);

    assertSame(one, beanManager.lookupBean(Service.class));
    assertSame(one, beanManager.lookupBean(Service.class, QualifierUtil.DEFAULT_ANNOTATION));
    int resolved = one.typedChecks;
    assertSame(one, beanManager.lookupBean(Service.class));
    assertSame(one, beanManager.lookupBean(Service.class, QualifierUtil.DEFAULT_ANNOTATION));
    assertEquals(resolved, one.typedChecks);
  }

  @Test
  public void testRegistrationResolvesAgain() {
    CountingDef<One> one = new CountingDef<>(One.class);
    beanManager.register(one);
    assertSame(one, beanManager.lookupBean(Service.class));

    beanManager.register(new CountingDef<>(Two.class));
    try {
      beanManager.lookupBean(Service.class);
      fail("Service has two beans now");
    } catch (IOCResolutionException expected) {
      // ambiguous
    }
  }

  @Test
  public void testUnsatisfiedLookupIsNotRemembered() {
    try {
      beanManager.lookupBean(Service.class);
      fail("Service has no bean yet");
    } catch (IOCResolutionException expected) {
      // unsatisfied
    }

    CountingDef<One> one = new CountingDef<>(One.class);
    beanManager.register(one);
    assertSame(one, beanManager.lookupBean(Service.class));
  }

  interface Service {
  }

  static class One implements Service {
  }

  static class Two implements Service {
  }

  /** A bean of {@link Service} that counts how often its {@code @Typed} is checked. */
  private class CountingDef<T> extends SyncBeanDefImpl<T> {

    private final Collection<Class<?>> assignableTypes;
    private final BeanFactory<T> factory;
    private int typedChecks;

    private CountingDef(Class<T> type) {
      super(type, ApplicationScoped.class);
      this.assignableTypes = Collections.singletonList(Service.class);
      this.factory = new BeanFactory<T>(beanManager) {
        @Override
        public T getInstance() {
          return null;
        }
      };
    }

    @Override
    public Collection<Class<?>> getAssignableTypes() {
      return assignableTypes;
    }

    @Override
    public Optional<BeanFactory<T>> getFactory() {
      return Optional.of(factory);
    }

    @Override
    public Optional<Typed> getTyped() {
      typedChecks++;
      return Optional.empty();
    }
  }
}
