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
package org.treblereel.databinding;

import java.util.Iterator;
import java.util.List;

import elemental2.dom.HTMLInputElement;
import io.crysknife.ui.databinding.api.DataBinder;
import io.crysknife.ui.databinding.internal.BindableProxyRegistry;
import org.junit.Test;
import org.treblereel.AbstractTest;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * Collections of {@code @Bindable} elements hand out the shared proxies of their elements and store
 * the raw objects.
 */
public class BindableElementsTest extends AbstractTest {

  private final FakeInputAccessor accessor = new FakeInputAccessor();

  private Team team(Person... members) {
    Team team = new Team();
    for (Person member : members) {
      team.getMembers().add(member);
    }
    return team;
  }

  @Test
  public void testGetReturnsSharedProxy() {
    Person person = new Person();
    DataBinder<Team> binder = DataBinder.forModel(team(person));

    assertSame(BindableProxyRegistry.proxyFor(person), binder.getModel().getMembers().get(0));
  }

  @Test
  public void testIteratorReturnsSharedProxies() {
    Person person = new Person();
    DataBinder<Team> binder = DataBinder.forModel(team(person));

    Iterator<Person> it = binder.getModel().getMembers().iterator();

    assertSame(BindableProxyRegistry.proxyFor(person), it.next());
  }

  @Test
  public void testItemChangeThroughListReachesItemBinder() {
    Person person = new Person();
    DataBinder<Team> binder = DataBinder.forModel(team(person));
    DataBinder<Person> personBinder = DataBinder.forModel(person);
    HTMLInputElement first = new HTMLInputElement();
    personBinder.getAgent().bind(first, "first", null, accessor);

    binder.getModel().getMembers().get(0).setFirst("Changed");

    assertEquals("Changed", first.value);
  }

  @Test
  public void testAddingProxyStoresRaw() {
    Team raw = team();
    DataBinder<Team> binder = DataBinder.forModel(raw);
    Person person = new Person();

    binder.getModel().getMembers().add((Person) BindableProxyRegistry.proxyFor(person));

    assertSame(person, raw.getMembers().get(0));
  }

  @Test
  public void testContainsAndIndexOfAcceptProxyAndRaw() {
    Person other = new Person();
    other.setFirst("Other");
    Person person = new Person();
    person.setFirst("Person");
    DataBinder<Team> binder = DataBinder.forModel(team(other, person));
    List<Person> members = binder.getModel().getMembers();
    Person proxy = (Person) BindableProxyRegistry.proxyFor(person);

    assertTrue(members.contains(person));
    assertTrue(members.contains(proxy));
    assertEquals(1, members.indexOf(person));
    assertEquals(1, members.indexOf(proxy));
    assertTrue(members.remove(proxy));
    assertEquals(1, members.size());
  }

  @Test
  public void testSetElementsAreSharedProxies() {
    Person lead = new Person();
    Team raw = team();
    raw.getLeads().add(lead);
    DataBinder<Team> binder = DataBinder.forModel(raw);

    assertSame(BindableProxyRegistry.proxyFor(lead), binder.getModel().getLeads().iterator().next());
    assertTrue(binder.getModel().getLeads().contains((Person) BindableProxyRegistry.proxyFor(lead)));
  }
}
