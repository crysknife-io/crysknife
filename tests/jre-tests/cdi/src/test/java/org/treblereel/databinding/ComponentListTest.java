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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import elemental2.dom.HTMLElement;
import io.crysknife.client.BeanManager;
import io.crysknife.ui.databinding.api.ComponentList;
import io.crysknife.ui.databinding.api.DataBinder;
import io.crysknife.ui.databinding.internal.BindableProxyRegistry;
import org.junit.Test;
import org.treblereel.AbstractTest;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;

/**
 * A ComponentList renders each item with a CDI row component, keeps rows by item identity and
 * destroys the rows of removed items.
 */
public class ComponentListTest extends AbstractTest {

  /** Records row elements instead of touching the native DOM. */
  private static final class TestComponentList extends ComponentList<Person, PersonRow> {
    final List<HTMLElement> elements = new ArrayList<>();

    TestComponentList(BeanManager beanManager) {
      super(new HTMLElement(), () -> beanManager.lookupBean(PersonRow.class).getInstance(),
          beanManager::destroyBean);
    }

    @Override
    protected void insertRowElement(HTMLElement element, HTMLElement before) {
      elements.remove(element);
      elements.add(before == null ? elements.size() : elements.indexOf(before), element);
    }

    @Override
    protected void removeRowElement(HTMLElement element) {
      elements.remove(element);
    }
  }

  private Person person(String first) {
    Person person = new Person();
    person.setFirst(first);
    return person;
  }

  private DataBinder<Team> teamBinder(TestComponentList list, Person... members) {
    Team team = new Team();
    team.getMembers().addAll(Arrays.asList(members));
    DataBinder<Team> binder = DataBinder.forModel(team);
    binder.bindList(list, "members");
    return binder;
  }

  @Test
  public void testRowPerItemWithValue() {
    Person ann = person("Ann");
    Person bob = person("Bob");
    TestComponentList list = new TestComponentList(app.beanManager);

    teamBinder(list, ann, bob);

    assertEquals(2, list.getRows().size());
    assertEquals(2, list.elements.size());
    assertSame(BindableProxyRegistry.proxyFor(ann), list.getRows().get(0).getValue());
    assertEquals("Bob", list.getRows().get(1).first.getValue());
  }

  @Test
  public void testRowEditUpdatesItemInOuterModel() {
    TestComponentList list = new TestComponentList(app.beanManager);
    DataBinder<Team> binder = teamBinder(list, person("Ann"));

    list.getRows().get(0).first.type("Anna");

    assertEquals("Anna", binder.getModel().getMembers().get(0).getFirst());
  }

  @Test
  public void testOuterItemChangeUpdatesRow() {
    TestComponentList list = new TestComponentList(app.beanManager);
    DataBinder<Team> binder = teamBinder(list, person("Ann"));

    binder.getModel().getMembers().get(0).setFirst("Changed");

    assertEquals("Changed", list.getRows().get(0).first.getValue());
  }

  @Test
  public void testAddKeepsExistingRowInstances() {
    TestComponentList list = new TestComponentList(app.beanManager);
    DataBinder<Team> binder = teamBinder(list, person("Ann"), person("Bob"));
    List<PersonRow> before = new ArrayList<>(list.getRows());

    binder.getModel().getMembers().add(1, person("Cid"));

    assertEquals(3, list.getRows().size());
    assertSame(before.get(0), list.getRows().get(0));
    assertSame(before.get(1), list.getRows().get(2));
    assertEquals("Cid", list.getRows().get(1).first.getValue());
  }

  @Test
  public void testRemovedRowIsDestroyedAndDetached() {
    Person ann = person("Ann");
    int listenersBefore = BindableProxyRegistry.proxyFor(ann).propertyListenerCount();
    TestComponentList list = new TestComponentList(app.beanManager);
    DataBinder<Team> binder = teamBinder(list, ann, person("Bob"));
    int destroyedBefore = PersonRow.destroyed;

    binder.getModel().getMembers().remove(0);

    assertEquals(destroyedBefore + 1, PersonRow.destroyed);
    assertEquals(1, list.getRows().size());
    assertEquals(listenersBefore, BindableProxyRegistry.proxyFor(ann).propertyListenerCount());
  }

  @Test
  public void testUnbindDestroysAllRows() {
    TestComponentList list = new TestComponentList(app.beanManager);
    DataBinder<Team> binder = teamBinder(list, person("Ann"), person("Bob"));
    int destroyedBefore = PersonRow.destroyed;

    binder.unbind();

    assertEquals(destroyedBefore + 2, PersonRow.destroyed);
    assertEquals(0, list.getRows().size());
  }
}
