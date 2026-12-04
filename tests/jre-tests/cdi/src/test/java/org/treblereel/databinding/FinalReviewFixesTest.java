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
import elemental2.dom.HTMLInputElement;
import io.crysknife.ui.databinding.api.DataBinder;
import io.crysknife.ui.databinding.api.ListComponent;
import org.junit.Test;
import org.treblereel.AbstractTest;

import static org.junit.Assert.assertEquals;

/**
 * Regressions found by the final review of the shared-proxy and keyed-list work.
 */
public class FinalReviewFixesTest extends AbstractTest {

  private final FakeInputAccessor accessor = new FakeInputAccessor();

  // --- non-bindable subclasses behind declared @Bindable types ---

  @Test
  public void testNestedGetterAcceptsNonBindableSubclass() {
    Company company = new Company();
    SpecialAddress address = new SpecialAddress();
    address.setCity("Sub");
    company.setAddress(address);
    DataBinder<Company> binder = DataBinder.forModel(company);
    HTMLInputElement city = new HTMLInputElement();
    binder.getAgent().bind(city, "address.city", null, accessor);

    assertEquals("Sub", binder.getModel().getAddress().getCity());
    assertEquals("Sub", city.value);
  }

  @Test
  public void testListElementsAcceptNonBindableSubclass() {
    Team team = new Team();
    SpecialPerson person = new SpecialPerson();
    person.setFirst("Sub");
    team.getMembers().add(person);
    DataBinder<Team> binder = DataBinder.forModel(team);

    assertEquals("Sub", binder.getModel().getMembers().get(0).getFirst());
  }

  // --- listeners removed while a change is published ---

  /** Records rendered items instead of touching the native DOM. */
  private static final class TestListComponent extends ListComponent<Person> {
    final List<HTMLElement> elements = new ArrayList<>();

    TestListComponent() {
      super(new HTMLElement(), "li", (item, el) -> {
      });
    }

    @Override
    protected HTMLElement createItemElement() {
      return new HTMLElement();
    }

    @Override
    protected void insertItemElement(HTMLElement element, HTMLElement before) {
      elements.remove(element);
      elements.add(before == null ? elements.size() : elements.indexOf(before), element);
    }

    @Override
    protected void removeItemElement(HTMLElement element) {
      elements.remove(element);
    }

    @Override
    protected void replaceItemElement(HTMLElement oldElement, HTMLElement newElement) {
      elements.set(elements.indexOf(oldElement), newElement);
    }
  }

  @Test
  public void testRowRemovedByEarlierListenerIsNotRenderedAgain() {
    Person person = new Person();
    TestListComponent list = new TestListComponent();
    DataBinder<Person> personBinder = DataBinder.forModel(person);
    personBinder.addPropertyChangeHandler(event -> list.setItems(new ArrayList<>()));
    list.setItems(Arrays.asList(person));

    personBinder.getModel().setFirst("Done");

    assertEquals(0, list.elements.size());
  }

  @Test
  public void testBinderSwitchedDuringPublishIgnoresOldModelChange() {
    UserModel first = new UserModel();
    UserModel second = new UserModel();
    second.setName("Second");
    DataBinder<UserModel> other = DataBinder.forModel(first);
    DataBinder<UserModel> binder = DataBinder.forModel(first);
    HTMLInputElement input = new HTMLInputElement();
    binder.getAgent().bind(input, "name", null, accessor);
    other.addPropertyChangeHandler(event -> binder.setModel(second));

    other.getModel().setName("Stale");

    assertEquals("Second", input.value);
  }

  // --- proxyFor of a non-bindable subclass does not depend on earlier calls ---

  @Test(expected = IllegalArgumentException.class)
  public void testForModelOfNonBindableSubclassThrowsEvenIfProxyWasCreatedBefore() {
    SpecialUser user = new SpecialUser();
    DataBinder.forType(UserModel.class).setModel(user);

    DataBinder.forModel(user);
  }

  // --- several list components on one property ---

  @Test
  public void testTwoListComponentsOnSamePropertyBothFollowTheList() {
    Team team = new Team();
    DataBinder<Team> binder = DataBinder.forModel(team);
    TestListComponent first = new TestListComponent();
    TestListComponent second = new TestListComponent();
    binder.getAgent().bindList(first, "members");
    binder.getAgent().bindList(second, "members");

    binder.getModel().getMembers().add(new Person());

    assertEquals(1, first.elements.size());
    assertEquals(1, second.elements.size());
  }

  @Test
  public void testUnbindReleasesEveryListComponentOfTheProperty() {
    Person person = new Person();
    Team team = new Team();
    team.getMembers().add(person);
    DataBinder<Team> binder = DataBinder.forModel(team);
    TestListComponent first = new TestListComponent();
    TestListComponent second = new TestListComponent();
    binder.getAgent().bindList(first, "members");
    binder.getAgent().bindList(second, "members");

    binder.unbind("members");

    assertEquals(0, first.elements.size());
    assertEquals(0, second.elements.size());
  }

  @Test
  public void testSetModelFromUiShowsTheNewModelsList() {
    DataBinder<Team> binder = DataBinder.forModel(new Team());
    TestListComponent list = new TestListComponent();
    binder.getAgent().bindList(list, "members");
    Team other = new Team();
    other.getMembers().add(new Person());
    other.getMembers().add(new Person());

    binder.setModel(other, io.crysknife.ui.databinding.api.StateSync.FROM_UI);

    assertEquals(2, list.elements.size());
  }
}
