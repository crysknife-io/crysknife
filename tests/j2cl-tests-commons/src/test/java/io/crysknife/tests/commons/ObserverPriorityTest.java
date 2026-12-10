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

import java.util.Arrays;

import com.google.j2cl.junit.apt.J2clTestInput;
import io.crysknife.client.BeanManager;
import io.crysknife.client.BeanManagerImpl;
import io.crysknife.tests.commons.PriorityEventBeans.Pulse;
import io.crysknife.tests.commons.PriorityEventBeans.PulseObservers;
import io.crysknife.tests.commons.PriorityEventBeans.PulseProducer;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

/**
 * Observer ordering by {@code @Priority} in J2CL.
 */
@J2clTestInput(ObserverPriorityTest.class)
public class ObserverPriorityTest {

  @Test
  public void testObserversAreNotifiedByAscendingPriority() {
    new AppBootstrap(new App()).initialize();
    BeanManager beanManager = BeanManagerImpl.get();
    PulseObservers observers = beanManager.lookupBean(PulseObservers.class).getInstance();
    observers.log.clear();

    beanManager.lookupBean(PulseProducer.class).getInstance().pulse.fire(new Pulse());

    assertEquals(Arrays.asList("10", "default", "3000"), observers.log);
  }
}
