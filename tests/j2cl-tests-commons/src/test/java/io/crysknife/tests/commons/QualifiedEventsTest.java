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
import java.util.HashSet;
import java.util.Set;

import com.google.j2cl.junit.apt.J2clTestInput;
import io.crysknife.client.BeanManager;
import io.crysknife.client.BeanManagerImpl;
import io.crysknife.tests.commons.QualifiedEventBeans.Message;
import io.crysknife.tests.commons.QualifiedEventBeans.MessageObservers;
import io.crysknife.tests.commons.QualifiedEventBeans.MessageProducer;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

/**
 * Event qualifiers in J2CL: observers are notified only for events having their qualifiers,
 * member values included.
 */
@J2clTestInput(QualifiedEventsTest.class)
public class QualifiedEventsTest {

  private MessageObservers observers;
  private MessageProducer producer;

  @Before
  public void setUp() {
    new AppBootstrap(new App()).initialize();
    BeanManager beanManager = BeanManagerImpl.get();
    observers = beanManager.lookupBean(MessageObservers.class).getInstance();
    observers.log.clear();
    producer = beanManager.lookupBean(MessageProducer.class).getInstance();
  }

  @Test
  public void testUnqualifiedEvent() {
    producer.plain.fire(new Message());

    assertEquals(set("all", "default"), new HashSet<>(observers.log));
    assertEquals(2, observers.log.size());
  }

  @Test
  public void testQualifiedEventWithMemberValue() {
    producer.news.fire(new Message());

    assertEquals(set("all", "news"), new HashSet<>(observers.log));
    assertEquals(2, observers.log.size());
  }

  // observers of the same type have no defined order without @Priority
  private static Set<String> set(String... entries) {
    return new HashSet<>(Arrays.asList(entries));
  }
}
