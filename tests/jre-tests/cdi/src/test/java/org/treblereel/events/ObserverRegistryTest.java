/*
 * Copyright © 2021 Treblereel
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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.lang.annotation.Annotation;
import java.util.ArrayList;
import java.util.List;

import org.junit.Before;
import org.junit.Test;

import io.crysknife.client.internal.event.ObserverRegistry;

public class ObserverRegistryTest {

  private ObserverRegistry registry;

  @Before
  public void setUp() {
    registry = new ObserverRegistry();
  }

  @Test
  public void testSubscribeAndFire() {
    List<SimpleEvent> received = new ArrayList<>();
    Object owner = new Object();

    registry.subscribe(SimpleEvent.class, owner, e -> received.add((SimpleEvent) e));
    registry.fire(SimpleEvent.class, new SimpleEvent());

    assertEquals(1, received.size());
  }

  @Test
  public void testUnsubscribe() {
    List<SimpleEvent> received = new ArrayList<>();
    Object owner = new Object();

    registry.subscribe(SimpleEvent.class, owner, e -> received.add((SimpleEvent) e));
    registry.fire(SimpleEvent.class, new SimpleEvent());
    assertEquals(1, received.size());

    registry.unsubscribe(SimpleEvent.class, owner);
    registry.fire(SimpleEvent.class, new SimpleEvent());
    assertEquals(1, received.size());
  }

  @Test
  public void testMultipleObserversSameType() {
    List<String> log = new ArrayList<>();
    Object owner1 = new Object();
    Object owner2 = new Object();

    registry.subscribe(SimpleEvent.class, owner1, e -> log.add("first"));
    registry.subscribe(SimpleEvent.class, owner2, e -> log.add("second"));
    registry.fire(SimpleEvent.class, new SimpleEvent());

    assertEquals(2, log.size());
    assertTrue(log.contains("first"));
    assertTrue(log.contains("second"));
  }

  @Test
  public void testTypeHierarchyDispatch() {
    List<String> log = new ArrayList<>();
    Object owner = new Object();

    // Observer for parent type
    registry.subscribe(SimpleEvent.class, owner, e -> log.add("parent"));

    // Fire a child event type — the parent observer should also be notified
    // (This test uses SimpleEvent directly; Task 5 will add a full hierarchy test)
    registry.fire(SimpleEvent.class, new SimpleEvent());

    assertEquals(1, log.size());
  }

  @Test
  public void testNoSubscribers() {
    // Should not throw
    registry.fire(SimpleEvent.class, new SimpleEvent());
  }

  @Test
  public void testMultipleCallbacksSameOwner() {
    List<String> log = new ArrayList<>();
    Object owner = new Object();

    registry.subscribe(SimpleEvent.class, owner, e -> log.add("cb1"));
    registry.subscribe(SimpleEvent.class, owner, e -> log.add("cb2"));
    registry.fire(SimpleEvent.class, new SimpleEvent());

    assertEquals(2, log.size());
  }

  @Test
  public void testUnsubscribeRemovesAllCallbacksForOwner() {
    List<String> log = new ArrayList<>();
    Object owner = new Object();

    registry.subscribe(SimpleEvent.class, owner, e -> log.add("cb1"));
    registry.subscribe(SimpleEvent.class, owner, e -> log.add("cb2"));
    registry.unsubscribe(SimpleEvent.class, owner);
    registry.fire(SimpleEvent.class, new SimpleEvent());

    assertEquals(0, log.size());
  }

  @Test
  public void testUnsubscribeAllRemovesAcrossEventTypes() {
    List<String> log = new ArrayList<>();
    Object owner = new Object();

    registry.subscribe(SimpleEvent.class, owner, e -> log.add("simple"));
    registry.subscribe(ChildEvent.class, owner, e -> log.add("child"));

    registry.unsubscribeAll(owner);

    registry.fire(SimpleEvent.class, new SimpleEvent());
    registry.fire(ChildEvent.class, new ChildEvent());

    assertEquals(0, log.size());
  }

  @Test
  public void testUnsubscribeAllLeavesOtherOwners() {
    List<String> log = new ArrayList<>();
    Object owner1 = new Object();
    Object owner2 = new Object();

    registry.subscribe(SimpleEvent.class, owner1, e -> log.add("owner1"));
    registry.subscribe(SimpleEvent.class, owner2, e -> log.add("owner2"));

    registry.unsubscribeAll(owner1);
    registry.fire(SimpleEvent.class, new SimpleEvent());

    assertEquals(1, log.size());
    assertEquals("owner2", log.get(0));
  }

  @Test
  public void testFireDoesNotThrowWhenCallbackUnsubscribes() {
    List<String> log = new ArrayList<>();
    Object owner = new Object();

    registry.subscribe(SimpleEvent.class, owner, e -> {
      log.add("first");
      registry.unsubscribe(SimpleEvent.class, owner);
    });

    registry.fire(SimpleEvent.class, new SimpleEvent());
    assertEquals(1, log.size());

    log.clear();
    registry.fire(SimpleEvent.class, new SimpleEvent());
    assertEquals(0, log.size());
  }

  @Test
  public void testFireDoesNotThrowWhenCallbackSubscribes() {
    List<String> log = new ArrayList<>();
    Object owner1 = new Object();
    Object owner2 = new Object();

    registry.subscribe(SimpleEvent.class, owner1, e -> {
      log.add("first");
      registry.subscribe(SimpleEvent.class, owner2, e2 -> log.add("added"));
    });

    registry.fire(SimpleEvent.class, new SimpleEvent());
    assertEquals(1, log.size());
    assertEquals("first", log.get(0));
  }

  @Test
  public void testEqualOwnersHaveSeparateSubscriptions() {
    List<String> log = new ArrayList<>();
    EqualOwner first = new EqualOwner();
    EqualOwner second = new EqualOwner();

    registry.subscribe(SimpleEvent.class, first, e -> log.add("first"));
    registry.subscribe(SimpleEvent.class, second, e -> log.add("second"));
    registry.unsubscribe(SimpleEvent.class, first);
    registry.fire(SimpleEvent.class, new SimpleEvent());

    assertEquals(List.of("second"), log);
  }

  @Test
  public void testUnsubscribeAllKeepsEqualOwnerAcrossEventTypes() {
    List<String> log = new ArrayList<>();
    EqualOwner first = new EqualOwner();
    EqualOwner second = new EqualOwner();

    registry.subscribe(SimpleEvent.class, first, e -> log.add("first"));
    registry.subscribe(SimpleEvent.class, second, e -> log.add("second"));
    registry.subscribe(ChildEvent.class, second, e -> log.add("child"));
    registry.unsubscribeAll(first);
    registry.fire(ChildEvent.class, new ChildEvent());

    assertEquals(List.of("child", "second"), log);
  }

  @Test
  public void testUnsubscribeAfterOwnerHashCodeChanges() {
    List<String> log = new ArrayList<>();
    EqualOwner owner = new EqualOwner();
    registry.subscribe(SimpleEvent.class, owner, e -> log.add("event"));

    owner.key++;
    registry.unsubscribe(SimpleEvent.class, owner);
    registry.fire(SimpleEvent.class, new SimpleEvent());

    assertTrue(log.isEmpty());
  }

  @Test
  public void testEqualOwnersPreserveOwnerAndCallbackOrder() {
    List<String> log = new ArrayList<>();
    EqualOwner first = new EqualOwner();
    EqualOwner second = new EqualOwner();

    registry.subscribe(SimpleEvent.class, first, e -> log.add("first-1"));
    registry.subscribe(SimpleEvent.class, second, e -> log.add("second"));
    registry.subscribe(SimpleEvent.class, first, e -> log.add("first-2"));
    registry.fire(SimpleEvent.class, new SimpleEvent());

    assertEquals(List.of("first-1", "first-2", "second"), log);
  }

  @Test
  public void testRuntimeTypeOfEventIsDispatched() {
    List<String> log = new ArrayList<>();
    Object owner = new Object();

    registry.subscribe(ChildEvent.class, owner, e -> log.add("child"));
    registry.fire(SimpleEvent.class, new ChildEvent());

    assertEquals(List.of("child"), log);
  }

  @Test
  public void testPredicateSubscriptionReceivesInterfaceEvents() {
    List<String> log = new ArrayList<>();
    Object owner = new Object();

    registry.subscribe(Marker.class, owner, e -> e instanceof Marker, e -> log.add("marker"));
    registry.fire(MarkedEvent.class, new MarkedEvent());
    registry.fire(SimpleEvent.class, new SimpleEvent());

    assertEquals(List.of("marker"), log);
  }

  @Test
  public void testSuperclassObserversRunBeforeInterfaceObservers() {
    List<String> log = new ArrayList<>();
    Object owner = new Object();

    registry.subscribe(Marker.class, owner, e -> e instanceof Marker, e -> log.add("marker"));
    registry.subscribe(SimpleEvent.class, owner, e -> log.add("simple"));
    registry.subscribe(MarkedEvent.class, owner, e -> log.add("marked"));
    registry.fire(MarkedEvent.class, new MarkedEvent());

    assertEquals(List.of("marked", "simple", "marker"), log);
  }

  @Test
  public void testUnsubscribeRemovesPredicateSubscription() {
    List<String> log = new ArrayList<>();
    Object owner = new Object();

    registry.subscribe(Marker.class, owner, e -> e instanceof Marker, e -> log.add("marker"));
    registry.unsubscribe(Marker.class, owner);
    registry.fire(MarkedEvent.class, new MarkedEvent());

    assertTrue(log.isEmpty());
  }

  @Test
  public void testObserversAreNotifiedByAscendingPriority() {
    List<String> log = new ArrayList<>();
    Object owner = new Object();
    Annotation[] none = new Annotation[0];

    registry.subscribe(ChildEvent.class, owner, null, none, 3000, e -> log.add("child:3000"));
    registry.subscribe(SimpleEvent.class, owner, null, none, 10, e -> log.add("simple:10"));
    registry.subscribe(ChildEvent.class, owner, e -> log.add("child:default"));
    registry.subscribe(Marker.class, owner, e -> e instanceof Marker, none, 1,
        e -> log.add("marker:1"));
    registry.fire(SimpleEvent.class, new MarkedChildEvent());

    assertEquals(List.of("marker:1", "simple:10", "child:default", "child:3000"), log);
  }

  @Test
  public void testEqualPrioritiesKeepTypeOrder() {
    List<String> log = new ArrayList<>();
    Object owner = new Object();
    Annotation[] none = new Annotation[0];

    registry.subscribe(SimpleEvent.class, owner, null, none, 5, e -> log.add("simple"));
    registry.subscribe(ChildEvent.class, owner, null, none, 5, e -> log.add("child"));
    registry.fire(ChildEvent.class, new ChildEvent());

    assertEquals(List.of("child", "simple"), log);
  }

  static class MarkedChildEvent extends ChildEvent implements Marker {
  }

  @Test
  public void testObserverQualifierIsRenderedOnce() {
    List<String> log = new ArrayList<>();
    CountingTag observed = new CountingTag();
    registry.subscribe(SimpleEvent.class, new Object(), null, new Annotation[] {observed},
        e -> log.add("tagged"));

    registry.fire(SimpleEvent.class, new SimpleEvent(), new Annotation[] {new CountingTag()});
    int rendered = observed.renders;
    registry.fire(SimpleEvent.class, new SimpleEvent(), new Annotation[] {new CountingTag()});
    registry.fire(SimpleEvent.class, new SimpleEvent());

    assertEquals(2, log.size());
    assertEquals(rendered, observed.renders);
  }

  @interface Tag {
  }

  /** A qualifier that counts how often it is turned into a key. */
  private static class CountingTag implements Tag {

    private int renders;

    @Override
    public Class<? extends Annotation> annotationType() {
      renders++;
      return Tag.class;
    }
  }

  interface Marker {
  }

  static class MarkedEvent extends SimpleEvent implements Marker {
  }

  private static class EqualOwner {

    private int key = 1;

    @Override
    public boolean equals(Object other) {
      return other instanceof EqualOwner && key == ((EqualOwner) other).key;
    }

    @Override
    public int hashCode() {
      return key;
    }
  }

  static class ChildEvent extends SimpleEvent {
  }
}
