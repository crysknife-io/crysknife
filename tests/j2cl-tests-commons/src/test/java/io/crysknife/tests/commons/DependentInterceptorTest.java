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
import io.crysknife.tests.commons.DependentInterceptorBeans.CountedBean;
import io.crysknife.tests.commons.DependentInterceptorBeans.CountingInterceptor;
import io.crysknife.tests.commons.DependentInterceptorBeans.Counter;
import io.crysknife.tests.commons.DependentInterceptorBeans.Gauge;
import io.crysknife.tests.commons.DependentInterceptorBeans.Log;
import io.crysknife.tests.commons.DependentInterceptorBeans.Meter;
import io.crysknife.tests.commons.DependentInterceptorBeans.TracingCounterDecorator;
import io.crysknife.tests.commons.DependentInterceptorBeans.UnscopedCountedBean;
import io.crysknife.tests.commons.DependentInterceptorBeans.UnscopedCountingInterceptor;
import io.crysknife.tests.commons.DependentInterceptorBeans.UnscopedGaugeDecorator;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;

/**
 * {@code @Dependent} interceptor and decorator instances are bound to the instance they intercept
 * or decorate, in J2CL, where an intercepted bean is a JS proxy.
 */
@J2clTestInput(DependentInterceptorTest.class)
public class DependentInterceptorTest {

  private BeanManager beanManager;
  private Log log;

  @Before
  public void setUp() {
    new AppBootstrap(new App()).initialize();
    beanManager = BeanManagerImpl.get();
    log = beanManager.lookupBean(Log.class).getInstance();
    log.clear();
  }

  @Test
  public void eachBeanInstanceHasItsOwnInterceptorForAllItsCalls() {
    CountedBean first = beanManager.lookupBean(CountedBean.class).getInstance();
    CountedBean second = beanManager.lookupBean(CountedBean.class).getInstance();

    // the results are used: ADVANCED would drop a call of this side-effect free method otherwise
    assertEquals("work", first.work());
    assertEquals("work", first.work());
    assertEquals("work", second.work());

    assertEquals("created", 2, log.created.size());
    assertNotSame(log.created.get(0), log.created.get(1));
    assertEquals("first calls", 2, ((CountingInterceptor) log.created.get(0)).calls);
    assertEquals("second calls", 1, ((CountingInterceptor) log.created.get(1)).calls);
  }

  @Test
  public void theInterceptorIsDestroyedWithTheBean() {
    CountedBean bean = beanManager.lookupBean(CountedBean.class).getInstance();
    assertEquals("work", bean.work());

    beanManager.destroyBean(bean);

    assertEquals(1, log.destroyed.size());
    assertSame(log.created.get(0), log.destroyed.get(0));
  }

  @Test
  public void eachInstanceOfADependentBeanHasItsOwnDecorator() {
    Counter first = beanManager.lookupBean(Counter.class).getInstance();
    Counter second = beanManager.lookupBean(Counter.class).getInstance();

    assertEquals(1, first.next());
    assertEquals(2, first.next());
    assertEquals(1, second.next());
    assertEquals(2, log.created.size());
    assertEquals(2, ((TracingCounterDecorator) log.created.get(0)).calls);

    beanManager.destroyBean(first);

    assertEquals(1, log.destroyed.size());
    assertSame(log.created.get(0), log.destroyed.get(0));
  }

  @Test
  public void anUnscopedInterceptorIsBoundToTheBeanInstanceLikeADependentOne() {
    UnscopedCountedBean first = beanManager.lookupBean(UnscopedCountedBean.class).getInstance();
    UnscopedCountedBean second = beanManager.lookupBean(UnscopedCountedBean.class).getInstance();

    assertEquals("work", first.work());
    assertEquals("work", first.work());
    assertEquals("work", second.work());

    assertEquals("created", 2, log.created.size());
    assertNotSame(log.created.get(0), log.created.get(1));
    assertEquals("first calls", 2, ((UnscopedCountingInterceptor) log.created.get(0)).calls);
    assertEquals("second calls", 1, ((UnscopedCountingInterceptor) log.created.get(1)).calls);

    beanManager.destroyBean(first);

    assertEquals(1, log.destroyed.size());
    assertSame(log.created.get(0), log.destroyed.get(0));
  }

  @Test
  public void anUnscopedDecoratorOfADependentBeanIsBoundToEachInstance() {
    Gauge first = beanManager.lookupBean(Gauge.class).getInstance();
    Gauge second = beanManager.lookupBean(Gauge.class).getInstance();

    assertEquals(1, first.read());
    assertEquals(2, first.read());
    assertEquals(1, second.read());
    assertEquals("created", 2, log.created.size());
    assertNotSame(log.created.get(0), log.created.get(1));
    assertEquals("calls", 2, ((UnscopedGaugeDecorator) log.created.get(0)).calls);

    beanManager.destroyBean(first);

    assertEquals("destroyed", 1, log.destroyed.size());
    assertSame(log.created.get(0), log.destroyed.get(0));
  }

  @Test
  public void anUnscopedDecoratorOfANormalScopedBeanHasOneInstance() {
    Meter first = beanManager.lookupBean(Meter.class).getInstance();
    Meter second = beanManager.lookupBean(Meter.class).getInstance();

    assertSame(first, second);
    assertEquals(1, first.measure());
    assertEquals(2, second.measure());
  }
}
