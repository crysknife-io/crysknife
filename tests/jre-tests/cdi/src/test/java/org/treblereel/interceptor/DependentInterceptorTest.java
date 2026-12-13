/*
 * Copyright © 2024 Treblereel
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
package org.treblereel.interceptor;

import org.junit.Before;
import org.junit.Test;
import org.treblereel.AbstractTest;
import org.treblereel.interceptor.dependent.CountLog;
import org.treblereel.interceptor.dependent.CountedBean;
import org.treblereel.interceptor.dependent.UnscopedCountedBean;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;

/**
 * A {@code @Dependent} interceptor instance is bound to the instance of the bean it intercepts
 * (CDI 4.0, 9.2): created with it, used for all its calls, destroyed with it.
 */
public class DependentInterceptorTest extends AbstractTest {

  private CountLog log;

  @Before
  public void clearLog() {
    log = app.beanManager.lookupBean(CountLog.class).getInstance();
    log.clear();
  }

  @Test
  public void oneInterceptorInstanceServesAllCallsOfABeanInstance() {
    CountedBean bean = app.beanManager.lookupBean(CountedBean.class).getInstance();

    assertEquals(1, bean.work());
    assertEquals(2, bean.work());
    assertEquals(3, bean.work());
    assertEquals(1, log.created.size());
  }

  @Test
  public void eachBeanInstanceHasItsOwnInterceptorInstance() {
    CountedBean first = app.beanManager.lookupBean(CountedBean.class).getInstance();
    CountedBean second = app.beanManager.lookupBean(CountedBean.class).getInstance();

    first.work();
    first.work();

    assertEquals(1, second.work());
    assertEquals(2, log.created.size());
    assertNotSame(log.created.get(0), log.created.get(1));
  }

  @Test
  public void theInterceptorIsDestroyedWithTheBean() {
    CountedBean bean = app.beanManager.lookupBean(CountedBean.class).getInstance();
    bean.work();

    app.beanManager.destroyBean(bean);

    assertEquals(1, log.destroyed.size());
    assertSame(log.created.get(0), log.destroyed.get(0));
  }

  @Test
  public void anUnscopedInterceptorIsBoundToTheBeanInstanceLikeADependentOne() {
    UnscopedCountedBean first = app.beanManager.lookupBean(UnscopedCountedBean.class).getInstance();
    UnscopedCountedBean second =
        app.beanManager.lookupBean(UnscopedCountedBean.class).getInstance();

    first.work();
    first.work();
    second.work();

    assertEquals(2, log.unscopedCreated.size());
    assertNotSame(log.unscopedCreated.get(0), log.unscopedCreated.get(1));
    assertEquals(2, log.unscopedCreated.get(0).calls);
    assertEquals(1, log.unscopedCreated.get(1).calls);

    app.beanManager.destroyBean(first);

    assertEquals(1, log.unscopedDestroyed.size());
    assertSame(log.unscopedCreated.get(0), log.unscopedDestroyed.get(0));
  }
}
