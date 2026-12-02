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
import io.crysknife.ui.databinding.api.PropertyChangeEvent;
import io.crysknife.ui.databinding.api.PropertyChangeUnsubscribeHandle;
import io.crysknife.ui.databinding.api.StateSync;
import io.crysknife.ui.databinding.internal.BindableProxy;
import io.crysknife.ui.databinding.internal.BindingAgent;
import org.junit.Test;
import org.treblereel.AbstractTest;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class DataBinderDomTest extends AbstractTest {

  private final FakeInputAccessor accessor = new FakeInputAccessor();

  private static BindingAgent agent(DataBinder<?> binder) {
    return ((BindableProxy<?>) binder.getModel()).getBindingAgent();
  }

  private HTMLInputElement bindInput(DataBinder<?> binder, String property) {
    HTMLInputElement input = new HTMLInputElement();
    agent(binder).bind(input, property, null, accessor);
    return input;
  }

  private Company companyWithStreet(String streetName) {
    Street street = new Street();
    street.setName(streetName);
    Address address = new Address();
    address.setCity("Springfield");
    address.setStreet(street);
    Company company = new Company();
    company.setName("ACME");
    company.setAddress(address);
    return company;
  }

  // --- two-way binding of a simple property ---

  @Test
  public void testModelToInputAndInputToModel() {
    HTMLInputElement input = bindInput(app.userBinder, "name");
    UserModel model = app.userBinder.getModel();

    model.setName("John");
    assertEquals("John", input.value);

    accessor.type(input, "Jane");
    assertEquals("Jane", model.getName());
  }

  @Test
  public void testTypingUpdatesOtherElementsBoundToSameProperty() {
    HTMLInputElement first = bindInput(app.userBinder, "name");
    HTMLInputElement second = bindInput(app.userBinder, "name");

    accessor.type(first, "Typed");

    assertEquals("Typed", app.userBinder.getModel().getName());
    assertEquals("Typed", second.value);
  }

  @Test
  public void testHandlerNormalizationReachesSourceElement() {
    HTMLInputElement input = bindInput(app.userBinder, "name");
    UserModel model = app.userBinder.getModel();
    app.userBinder.addPropertyChangeHandler("name", e -> {
      String value = (String) e.getNewValue();
      if (value != null && !value.equals(value.toUpperCase())) {
        model.setName(value.toUpperCase());
      }
    });

    accessor.type(input, "abc");

    assertEquals("ABC", model.getName());
    assertEquals("ABC", input.value);
  }

  // --- @Bound converter ---

  @Test
  public void testBoundConverterIsApplied() {
    BoundConverterBean bean = app.boundConverterBean;
    assertEquals("age: 0", bean.ageLabel.textContent);

    bean.binder.getModel().setAge(42);
    assertEquals("age: 42", bean.ageLabel.textContent);
  }

  @Test
  public void testBoundWithoutConverterStillWorks() {
    BoundConverterBean bean = app.boundConverterBean;
    bean.binder.getModel().setName("Label");
    assertEquals("Label", bean.nameLabel.textContent);
  }

  // --- default converters ---

  @Test
  public void testDefaultConverterForPrimitiveInt() {
    HTMLInputElement input = bindInput(app.userBinder, "age");
    UserModel model = app.userBinder.getModel();
    assertEquals("0", input.value);

    accessor.type(input, " 42 ");
    assertEquals(42, model.getAge());

    accessor.type(input, "");
    assertEquals(0, model.getAge());
  }

  @Test
  public void testInvalidNumberLeavesModelUnchanged() {
    HTMLInputElement input = bindInput(app.userBinder, "age");
    UserModel model = app.userBinder.getModel();
    accessor.type(input, "7");

    accessor.type(input, "abc");

    assertEquals(7, model.getAge());
  }

  @Test
  public void testDefaultConverterForBoxedIntegerInNestedPath() {
    app.companyBinder.setModel(companyWithStreet("Main"));
    HTMLInputElement input = bindInput(app.companyBinder, "address.street.number");
    Street street = app.companyBinder.getModel().getAddress().getStreet();

    accessor.type(input, "12");
    assertEquals(Integer.valueOf(12), street.getNumber());

    accessor.type(input, "");
    assertNull(street.getNumber());
  }

  // --- nested paths ---

  @Test
  public void testTwoLevelPath() {
    app.companyBinder.setModel(companyWithStreet("Main"));
    HTMLInputElement input = bindInput(app.companyBinder, "address.city");
    assertEquals("Springfield", input.value);

    app.companyBinder.getModel().getAddress().setCity("Shelbyville");
    assertEquals("Shelbyville", input.value);

    accessor.type(input, "Ogdenville");
    assertEquals("Ogdenville", app.companyBinder.getModel().getAddress().getCity());
  }

  @Test
  public void testThreeLevelPathModelToUi() {
    app.companyBinder.setModel(companyWithStreet("Main"));
    HTMLInputElement input = bindInput(app.companyBinder, "address.street.name");
    assertEquals("Main", input.value);

    app.companyBinder.getModel().getAddress().getStreet().setName("Elm");
    assertEquals("Elm", input.value);
  }

  @Test
  public void testThreeLevelPathUiToModel() {
    app.companyBinder.setModel(companyWithStreet("Main"));
    HTMLInputElement input = bindInput(app.companyBinder, "address.street.name");

    accessor.type(input, "Oak");

    assertEquals("Oak", app.companyBinder.getModel().getAddress().getStreet().getName());
  }

  @Test
  public void testThreeLevelPathFollowsReplacedIntermediate() {
    app.companyBinder.setModel(companyWithStreet("Main"));
    HTMLInputElement input = bindInput(app.companyBinder, "address.street.name");
    Address address = app.companyBinder.getModel().getAddress();
    Street oldStreet = address.getStreet();

    Street replacement = new Street();
    replacement.setName("Pine");
    address.setStreet(replacement);
    assertEquals("Pine", input.value);

    oldStreet.setName("Stale");
    assertEquals("Pine", input.value);

    address.getStreet().setName("Birch");
    assertEquals("Birch", input.value);
  }

  @Test
  public void testThreeLevelPathFollowsSetModel() {
    app.companyBinder.setModel(companyWithStreet("Main"));
    HTMLInputElement input = bindInput(app.companyBinder, "address.street.name");

    app.companyBinder.setModel(companyWithStreet("Second"));
    assertEquals("Second", input.value);

    app.companyBinder.getModel().getAddress().getStreet().setName("Third");
    assertEquals("Third", input.value);
  }

  @Test
  public void testThreeLevelPathFollowsSetModelFromUi() {
    app.companyBinder.setModel(companyWithStreet("Main"));
    HTMLInputElement first = bindInput(app.companyBinder, "address.street.name");
    HTMLInputElement second = bindInput(app.companyBinder, "address.street.name");
    Street oldStreet = app.companyBinder.getModel().getAddress().getStreet();

    app.companyBinder.setModel(companyWithStreet("Second"), StateSync.FROM_UI);

    app.companyBinder.getModel().getAddress().getStreet().setName("Third");
    assertEquals("Third", first.value);

    accessor.type(first, "Typed");
    assertEquals("Typed", second.value);

    oldStreet.setName("Stale");
    assertEquals("Typed", first.value);
  }

  @Test
  public void testNullIntermediateIsTolerated() {
    app.companyBinder.setModel(new Company());
    HTMLInputElement input = bindInput(app.companyBinder, "address.street.name");
    assertEquals("", input.value);

    accessor.type(input, "Nowhere");

    app.companyBinder.getModel().setAddress(companyWithStreet("Late").getAddress());
    assertEquals("Late", input.value);
  }

  @Test
  public void testNestedPathFiresHandlerWithFullPath() {
    app.companyBinder.setModel(companyWithStreet("Main"));
    bindInput(app.companyBinder, "address.street.name");
    List<PropertyChangeEvent<?>> events = new ArrayList<>();
    app.companyBinder.addPropertyChangeHandler("address.street.name", events::add);

    app.companyBinder.getModel().getAddress().getStreet().setName("Elm");

    assertEquals(1, events.size());
    assertEquals("Main", events.get(0).getOldValue());
    assertEquals("Elm", events.get(0).getNewValue());
  }

  // --- handlers ---

  @Test
  public void testHandlerMayUnsubscribeItselfDuringEvent() {
    List<String> calls = new ArrayList<>();
    PropertyChangeUnsubscribeHandle[] handle = new PropertyChangeUnsubscribeHandle[1];
    handle[0] = app.userBinder.addPropertyChangeHandler(e -> {
      calls.add("self");
      handle[0].unsubscribe();
    });
    app.userBinder.addPropertyChangeHandler(e -> calls.add("other"));
    app.userBinder.addPropertyChangeHandler("name", e -> calls.add("specific"));

    app.userBinder.getModel().setName("A");
    app.userBinder.getModel().setName("B");

    assertEquals(List.of("self", "other", "specific", "other", "specific"), calls);
  }

  // --- unbind ---

  @Test
  public void testUnbindRemovesDomListener() {
    HTMLInputElement input = bindInput(app.userBinder, "name");
    assertEquals(1, accessor.listenerCount(input));

    app.userBinder.unbind("name");

    assertEquals(0, accessor.listenerCount(input));
    app.userBinder.getModel().setName("After");
    assertEquals("", input.value);
  }

  @Test
  public void testUnbindNestedPathStopsUpdates() {
    app.companyBinder.setModel(companyWithStreet("Main"));
    HTMLInputElement input = bindInput(app.companyBinder, "address.street.name");
    List<PropertyChangeEvent<?>> events = new ArrayList<>();
    app.companyBinder.addPropertyChangeHandler(events::add);

    app.companyBinder.unbind("address.street.name");
    app.companyBinder.getModel().getAddress().getStreet().setName("Elm");

    assertEquals("Main", input.value);
    assertEquals(0, events.size());
  }

  @Test
  public void testUnbindAllStopsNestedUpdates() {
    app.companyBinder.setModel(companyWithStreet("Main"));
    HTMLInputElement input = bindInput(app.companyBinder, "address.street.name");

    app.companyBinder.unbind();
    app.companyBinder.getModel().getAddress().getStreet().setName("Elm");

    assertEquals("Main", input.value);
    assertEquals(0, accessor.listenerCount(input));
  }
}
