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

package io.crysknife.tests.commons;

import com.google.j2cl.junit.apt.J2clTestInput;
import io.crysknife.client.BeanManager;
import io.crysknife.client.BeanManagerImpl;
import io.crysknife.tests.commons.EventTypeBeans.BaseSignal;
import io.crysknife.tests.commons.EventTypeBeans.ChildSignal;
import io.crysknife.tests.commons.EventTypeBeans.ChildSignalObserver;
import io.crysknife.tests.commons.EventTypeBeans.DependentSignalObserver;
import io.crysknife.tests.commons.EventTypeBeans.SignalObserver;
import io.crysknife.tests.commons.EventTypeBeans.SignalProducer;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

/**
 * Event types in J2CL: the observers of an interface implemented by the event object and of the
 * runtime subtype of the declared event type are notified.
 */
@J2clTestInput(EventTypesTest.class)
public class EventTypesTest {

  private BeanManager beanManager;

  @Before
  public void setUp() {
    new AppBootstrap(new App()).initialize();
    beanManager = BeanManagerImpl.get();
  }

  @Test
  public void testInterfaceAndSubtypeObserversAreNotified() {
    SignalObserver signalObserver = beanManager.lookupBean(SignalObserver.class).getInstance();
    signalObserver.signals.clear();
    ChildSignalObserver childObserver =
        beanManager.lookupBean(ChildSignalObserver.class).getInstance();
    childObserver.signals.clear();
    DependentSignalObserver dependentObserver =
        beanManager.lookupBean(DependentSignalObserver.class).getInstance();

    // declared as Event<BaseSignal>; BaseSignal itself does not implement Signal
    SignalProducer producer = beanManager.lookupBean(SignalProducer.class).getInstance();
    producer.baseSignal.fire(new ChildSignal());

    assertEquals(1, signalObserver.signals.size());
    assertEquals(1, childObserver.signals.size());
    assertEquals(1, dependentObserver.signals.size());
  }

  @Test
  public void testEventNotImplementingTheInterfaceIsNotDelivered() {
    SignalObserver signalObserver = beanManager.lookupBean(SignalObserver.class).getInstance();
    signalObserver.signals.clear();
    ChildSignalObserver childObserver =
        beanManager.lookupBean(ChildSignalObserver.class).getInstance();
    childObserver.signals.clear();

    SignalProducer producer = beanManager.lookupBean(SignalProducer.class).getInstance();
    producer.baseSignal.fire(new BaseSignal());

    assertEquals(0, signalObserver.signals.size());
    assertEquals(0, childObserver.signals.size());
  }
}
