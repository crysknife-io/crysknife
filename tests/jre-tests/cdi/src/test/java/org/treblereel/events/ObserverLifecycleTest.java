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
package org.treblereel.events;


import java.lang.ref.WeakReference;

import io.crysknife.client.internal.event.EventManager;
import org.junit.Test;
import org.treblereel.AbstractTest;

import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** Observers do not keep beans alive, and destroying a bean ends only its own observation. */
public class ObserverLifecycleTest extends AbstractTest {

  private void fire(String payload) {
    app.beanManager.lookupBean(EventManager.class).getInstance().get(LazyActivationEvent.class)
        .fire(new LazyActivationEvent(payload));
  }

  @Test
  public void testUndestroyedDependentObserverCanBeCollected() throws InterruptedException {
    LazyActivationDependentObserver observer =
        app.beanManager.lookupBean(LazyActivationDependentObserver.class).getInstance();
    fire("while-alive");
    assertTrue(observer.receivedEvents.stream().anyMatch(e -> "while-alive".equals(e.getPayload())));
    WeakReference<Object> reference = new WeakReference<>(observer);
    observer = null;

    for (int i = 0; i < 50 && reference.get() != null; i++) {
      System.gc();
      Thread.sleep(10);
    }

    assertNull("the event registry keeps the dropped bean alive", reference.get());
    fire("after-collection");
  }

  @Test
  public void testDestroyedApplicationScopedObserverIsCreatedAgainByNextEvent() {
    LazyActivationAppScopedObserver first =
        app.beanManager.lookupBean(LazyActivationAppScopedObserver.class).getInstance();
    app.beanManager.destroyBean(first);

    fire("after-destroy");

    LazyActivationAppScopedObserver second =
        app.beanManager.lookupBean(LazyActivationAppScopedObserver.class).getInstance();
    assertNotSame(first, second);
    assertTrue(second.receivedEvents.stream()
        .anyMatch(e -> "after-destroy".equals(e.getPayload())));
  }
}
