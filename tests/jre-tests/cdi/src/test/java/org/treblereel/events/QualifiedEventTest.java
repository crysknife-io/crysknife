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
import java.util.stream.Collectors;

import org.junit.Before;
import org.junit.Test;
import org.treblereel.AbstractTest;
import org.treblereel.events.qualified.Alert;
import org.treblereel.events.qualified.AlertObservers;
import org.treblereel.events.qualified.AlertProducer;
import org.treblereel.events.qualified.DependentUrgentObserver;

import static org.junit.Assert.assertEquals;

/**
 * Jakarta CDI event qualifiers (CDI 2.0, section 10.2): an event has the qualifiers of the
 * injected {@code Event} plus {@code @Any}, and {@code @Default} if it has no other qualifier; an
 * observer is notified only if the event has all the observer's qualifiers, member values
 * included. An observer without qualifiers observes every event of its type.
 */
public class QualifiedEventTest extends AbstractTest {

  private AlertObservers observers;
  private AlertProducer producer;

  @Before
  public void lookup() {
    observers = app.beanManager.lookupBean(AlertObservers.class).getInstance();
    observers.log.clear();
    producer = app.beanManager.lookupBean(AlertProducer.class).getInstance();
  }

  @Test
  public void testUnqualifiedEventReachesDefaultObservers() {
    producer.plain.fire(new Alert("a"));

    assertEquals(List.of("a"), filter("all"));
    assertEquals(List.of("a"), filter("any"));
    assertEquals(List.of("a"), filter("default"));
    assertEquals(List.of(), filter("urgent"));
    assertEquals(List.of(), filter("sms"));
  }

  @Test
  public void testQualifiedEventReachesMatchingObserversOnly() {
    producer.urgent.fire(new Alert("b"));

    assertEquals(List.of("b"), filter("all"));
    assertEquals(List.of("b"), filter("any"));
    assertEquals(List.of("b"), filter("urgent"));
    assertEquals(List.of(), filter("default"));
    assertEquals(List.of(), filter("sms"));
  }

  @Test
  public void testQualifierMemberValuesAreCompared() {
    producer.sms.fire(new Alert("c"));

    assertEquals(List.of("c"), filter("sms"));
    assertEquals(List.of(), filter("email"));
    assertEquals(List.of("c"), filter("all"));
    assertEquals(List.of(), filter("default"));
  }

  @Test
  public void testDependentQualifiedObserver() {
    DependentUrgentObserver observer =
        app.beanManager.lookupBean(DependentUrgentObserver.class).getInstance();

    producer.plain.fire(new Alert("d"));
    producer.urgent.fire(new Alert("e"));

    assertEquals(List.of("urgent:e"), observer.log);
  }

  private List<String> filter(String observer) {
    return observers.log.stream().filter(entry -> entry.startsWith(observer + ":"))
        .map(entry -> entry.substring(observer.length() + 1)).collect(Collectors.toList());
  }
}
