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

package org.treblereel.events;

import java.util.List;

import org.junit.Test;
import org.treblereel.AbstractTest;
import org.treblereel.events.priority.OtherTickObserver;
import org.treblereel.events.priority.Tick;
import org.treblereel.events.priority.TickLog;
import org.treblereel.events.priority.TickObservers;
import org.treblereel.events.priority.TickProducer;

import static org.junit.Assert.assertEquals;

/**
 * Observer ordering (CDI 2.0, section 10.5.2): observers are notified by ascending
 * {@code @Priority} of the event parameter, across beans; an observer without it has the default
 * priority {@code APPLICATION + 500} (2500).
 */
public class ObserverPriorityTest extends AbstractTest {

  @Test
  public void testObserversAreNotifiedByAscendingPriority() {
    TickLog log = app.beanManager.lookupBean(TickLog.class).getInstance();
    log.entries.clear();
    app.beanManager.lookupBean(TickObservers.class).getInstance();
    app.beanManager.lookupBean(OtherTickObserver.class).getInstance();

    app.beanManager.lookupBean(TickProducer.class).getInstance().tick.fire(new Tick());

    assertEquals(List.of("10", "20", "30", "default", "3000"), log.entries);
  }
}
