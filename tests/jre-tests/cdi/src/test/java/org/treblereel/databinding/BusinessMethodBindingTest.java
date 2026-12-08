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
import java.util.List;

import elemental2.dom.HTMLInputElement;
import io.crysknife.ui.databinding.api.DataBinder;
import io.crysknife.ui.databinding.internal.BindableProxyRegistry;
import org.junit.Test;
import org.treblereel.AbstractTest;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

public class BusinessMethodBindingTest extends AbstractTest {

  private static Person john() {
    Person person = new Person();
    person.setFirst("John");
    person.setLast("Doe");
    return person;
  }

  private static List<String> recordEvents(DataBinder<?> binder) {
    List<String> events = new ArrayList<>();
    binder.addPropertyChangeHandler(e -> events.add(e.getPropertyName()));
    return events;
  }

  @Test
  public void testBusinessMethodReadsRealState() {
    Person proxy = DataBinder.forModel(john()).getModel();
    assertEquals("John Doe", proxy.fullName());
  }

  @Test
  public void testBusinessMethodMutationReachesModelUiAndHandlers() {
    Person raw = john();
    DataBinder<Person> binder = DataBinder.forModel(raw);
    FakeInputAccessor accessor = new FakeInputAccessor();
    HTMLInputElement input = new HTMLInputElement();
    binder.getAgent().bind(input, "first", null, accessor);
    List<String> events = recordEvents(binder);

    binder.getModel().rename("Jane", "Roe");

    assertEquals("Jane", raw.getFirst());
    assertEquals("Jane", binder.getModel().getFirst());
    assertEquals("Jane", input.value);
    assertEquals(List.of("first", "last"), events);
  }

  @Test
  public void testReadOnlyMethodFiresNothing() {
    DataBinder<Person> binder = DataBinder.forModel(john());
    List<String> events = recordEvents(binder);

    binder.getModel().fullName();

    assertEquals(List.of(), events);
  }

  @Test
  public void testBusinessMethodMutatingListRerendersListComponent() {
    DataBinder<Person> binder = DataBinder.forModel(john());
    RecordingListComponent list = new RecordingListComponent();
    binder.bindList(list, "tags");

    binder.getModel().addTag("vip");

    assertEquals(List.of("vip"), list.items);
  }

  @Test
  public void testChangesBeforeExceptionAreStillPublished() {
    DataBinder<Person> binder = DataBinder.forModel(john());
    List<String> events = recordEvents(binder);

    assertThrows(IllegalStateException.class, () -> binder.getModel().renameThenFail("Jim"));

    assertEquals(List.of("first"), events);
    assertEquals("Jim", binder.getModel().getFirst());
  }

  @Test
  public void testGenericVarargsMethodIsDelegated() {
    Person proxy = DataBinder.forModel(john()).getModel();
    assertEquals(5, proxy.countChars(List.of("ab", "c"), "x", "y"));
  }

  @Test
  public void testEqualsHashCodeAndToStringUseRealState() {
    Person raw = john();
    Person proxy = DataBinder.forModel(raw).getModel();
    Person otherProxy = DataBinder.forModel(john()).getModel();

    assertTrue(proxy.equals(raw));
    assertTrue(proxy.equals(otherProxy));
    assertEquals(raw.hashCode(), proxy.hashCode());
    assertEquals("Person(John Doe)", proxy.toString());

    proxy.setFirst("Other");
    assertNotEquals(otherProxy, proxy);
  }

  @Test
  public void testModelWithoutEqualsKeepsIdentitySemantics() {
    UserModel raw = new UserModel();
    UserModel proxy = DataBinder.forModel(raw).getModel();

    assertTrue(proxy.equals(proxy));
    assertTrue(!proxy.equals(raw));
  }

  @Test
  public void testModelConstructorCallingOverriddenMethodsWorks() {
    DataBinder<SelfInitModel> binder = DataBinder.forType(SelfInitModel.class);
    List<String> events = recordEvents(binder);
    assertEquals("INIT", binder.getModel().getName());

    binder.getModel().setName("abc");
    binder.getModel().normalize();

    assertEquals("ABC", binder.getModel().getName());
    assertEquals(List.of("name", "name"), events);
  }

  @Test
  public void testForModelConstructsOnlyTheProxyItself() {
    Person raw = john();
    int before = Person.constructed;

    DataBinder.forModel(raw);

    assertEquals(before + 1, Person.constructed);
  }

  @Test
  public void testForTypeConstructsModelAndProxy() {
    int before = Person.constructed;

    DataBinder.forType(Person.class);

    assertEquals(before + 2, Person.constructed);
  }

  @Test
  public void testMethodOfUnwatchedModelCopiesNoCollection() {
    Person raw = john();
    CountingList tags = new CountingList();
    raw.setTags(tags);
    Person proxy = (Person) BindableProxyRegistry.proxyFor(raw);

    proxy.addTag("vip");

    assertEquals(List.of("vip"), raw.getTags());
    assertEquals(0, tags.copies);
  }

  @Test
  public void testMethodOfWatchedModelCopiesCollectionOnce() {
    Person raw = john();
    CountingList tags = new CountingList();
    raw.setTags(tags);
    DataBinder<Person> binder = DataBinder.forModel(raw);
    List<String> events = recordEvents(binder);

    binder.getModel().addTag("vip");

    assertEquals(List.of("tags"), events);
    assertEquals(1, tags.copies);
  }

  /** A list that counts how often it is copied. */
  private static class CountingList extends ArrayList<String> {

    private int copies;

    @Override
    public Object[] toArray() {
      copies++;
      return super.toArray();
    }
  }
}
