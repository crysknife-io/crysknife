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
package org.treblereel.decorator;

import org.junit.Before;
import org.junit.Test;
import org.treblereel.AbstractTest;
import org.treblereel.decorator.dependent.Clock;
import org.treblereel.decorator.dependent.Counter;
import org.treblereel.decorator.dependent.DecoratorLog;
import org.treblereel.decorator.dependent.Gauge;
import org.treblereel.decorator.dependent.Meter;
import org.treblereel.decorator.dependent.SimpleCounter;
import org.treblereel.decorator.dependent.SimpleGauge;
import org.treblereel.decorator.dependent.TracingCounterDecorator;
import org.treblereel.decorator.dependent.UnscopedGaugeDecorator;
import org.treblereel.decorator.dependent.UnscopedMeterDecorator;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * A {@code @Dependent} decorator instance is bound to the instance of the bean it decorates (CDI
 * 4.0, 10.1): one per instance of a {@code @Dependent} bean, one for a normal-scoped bean.
 */
public class DependentDecoratorTest extends AbstractTest {

  private DecoratorLog log;

  @Before
  public void clearLog() {
    log = app.beanManager.lookupBean(DecoratorLog.class).getInstance();
    log.clear();
  }

  @Test
  public void eachInstanceOfADependentBeanHasItsOwnDecorator() {
    Counter first = app.beanManager.lookupBean(Counter.class).getInstance();
    Counter second = app.beanManager.lookupBean(Counter.class).getInstance();

    assertEquals(1, first.next());
    assertEquals(2, first.next());
    assertEquals(1, second.next());
    assertEquals(2, log.created.size());
    assertNotSame(log.created.get(0), log.created.get(1));
    assertEquals(2, ((TracingCounterDecorator) log.created.get(0)).calls);
  }

  @Test
  public void theDecoratorIsDestroyedWithTheDecoratedInstance() {
    Counter counter = app.beanManager.lookupBean(Counter.class).getInstance();
    counter.next();

    app.beanManager.destroyBean(counter);

    assertEquals(2, log.destroyed.size());
    assertTrue(log.destroyed.contains(log.created.get(0)));
    assertTrue(log.destroyed.get(0) instanceof SimpleCounter
        || log.destroyed.get(1) instanceof SimpleCounter);
  }

  @Test
  public void aNormalScopedBeanHasOneDecoratorInstance() {
    Clock first = app.beanManager.lookupBean(Clock.class).getInstance();
    Clock second = app.beanManager.lookupBean(Clock.class).getInstance();

    assertSame(first, second);
    assertEquals(1, first.tick());
    assertEquals(2, second.tick());
  }

  @Test
  public void anUnscopedDecoratorOfADependentBeanIsBoundToEachInstance() {
    Gauge first = app.beanManager.lookupBean(Gauge.class).getInstance();
    Gauge second = app.beanManager.lookupBean(Gauge.class).getInstance();

    assertEquals(1, first.read());
    assertEquals(2, first.read());
    assertEquals(1, second.read());
    assertEquals(2, log.created.size());
    assertNotSame(log.created.get(0), log.created.get(1));
    assertEquals(2, ((UnscopedGaugeDecorator) log.created.get(0)).calls);

    app.beanManager.destroyBean(first);

    assertEquals(2, log.destroyed.size());
    assertTrue(log.destroyed.contains(log.created.get(0)));
    assertTrue(log.destroyed.get(0) instanceof SimpleGauge
        || log.destroyed.get(1) instanceof SimpleGauge);
  }

  @Test
  public void anUnscopedDecoratorOfANormalScopedBeanHasOneInstance() {
    Meter first = app.beanManager.lookupBean(Meter.class).getInstance();
    Meter second = app.beanManager.lookupBean(Meter.class).getInstance();

    assertSame(first, second);
    assertEquals(1, first.measure());
    assertEquals(2, second.measure());
    assertEquals(2, ((UnscopedMeterDecorator) first).calls);
  }
}
