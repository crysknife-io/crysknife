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

import org.junit.Test;
import org.treblereel.AbstractTest;
import org.treblereel.events.hierarchy.BaseEventObserver;
import org.treblereel.events.hierarchy.ChildEvent;
import org.treblereel.events.iface.ChildEventObserver;
import org.treblereel.events.iface.DependentNoticeObserver;
import org.treblereel.events.iface.NoticeObserver;
import org.treblereel.events.iface.NoticeProducer;
import org.treblereel.events.iface.PlainNotice;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Jakarta CDI event types (CDI 2.0, section 10.1): the event types are the runtime class of the
 * event object and all its superclasses and interfaces; an observer is notified if its observed
 * type is one of them.
 */
public class EventTypeResolutionTest extends AbstractTest {

  @Test
  public void testInterfaceObserverIsNotified() {
    NoticeObserver observer = app.beanManager.lookupBean(NoticeObserver.class).getInstance();
    observer.notices.clear();

    producer().notice.fire(new PlainNotice("hello"));

    assertEquals(1, observer.notices.size());
    assertEquals("hello", observer.notices.get(0).text());
  }

  @Test
  public void testDependentInterfaceObserverIsNotified() {
    DependentNoticeObserver observer =
        app.beanManager.lookupBean(DependentNoticeObserver.class).getInstance();

    producer().notice.fire(new PlainNotice("dependent"));

    assertEquals(1, observer.notices.size());
    assertEquals("dependent", observer.notices.get(0).text());
  }

  @Test
  public void testDestroyStopsInterfaceDispatch() {
    DependentNoticeObserver observer =
        app.beanManager.lookupBean(DependentNoticeObserver.class).getInstance();
    producer().notice.fire(new PlainNotice("before"));
    assertEquals(1, observer.notices.size());

    app.beanManager.destroyBean(observer);
    producer().notice.fire(new PlainNotice("after"));

    assertEquals(1, observer.notices.size());
  }

  @Test
  public void testRuntimeTypeReachesSubtypeObserver() {
    ChildEventObserver childObserver =
        app.beanManager.lookupBean(ChildEventObserver.class).getInstance();
    childObserver.events.clear();
    BaseEventObserver baseObserver =
        app.beanManager.lookupBean(BaseEventObserver.class).getInstance();
    baseObserver.events.clear();

    // the producer declares Event<BaseEvent>, the event object is a ChildEvent
    producer().baseEvent.fire(new ChildEvent("child"));

    assertEquals(1, childObserver.events.size());
    assertEquals(1, baseObserver.events.size());
    assertTrue(baseObserver.events.get(0) instanceof ChildEvent);
  }

  private NoticeProducer producer() {
    return app.beanManager.lookupBean(NoticeProducer.class).getInstance();
  }
}
