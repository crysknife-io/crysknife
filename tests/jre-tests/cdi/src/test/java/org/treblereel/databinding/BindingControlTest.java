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
import java.util.Date;
import java.util.List;

import elemental2.dom.HTMLInputElement;
import io.crysknife.ui.databinding.api.DataBinder;
import io.crysknife.ui.databinding.api.StateSync;
import io.crysknife.ui.databinding.internal.BindableProxy;
import io.crysknife.ui.databinding.internal.BindingAgent;
import io.crysknife.ui.databinding.internal.CheckboxAccessor;
import io.crysknife.ui.databinding.internal.ElementAccessors;
import io.crysknife.ui.databinding.internal.InputTextAccessor;
import io.crysknife.ui.databinding.internal.TextAreaAccessor;
import org.junit.Test;
import org.treblereel.AbstractTest;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * Update on {@code change} ({@code @Bound(onKeyUp = false)}), {@code pause()}/{@code resume()},
 * {@code StateSync.FROM_UI} and the {@code java.util.Date} converter.
 */
public class BindingControlTest extends AbstractTest {

  private final FakeInputAccessor accessor = new FakeInputAccessor();
  private final List<String> events = new ArrayList<>();

  private static BindingAgent agent(DataBinder<?> binder) {
    return ((BindableProxy<?>) binder.getModel()).getBindingAgent();
  }

  private HTMLInputElement bindInput(DataBinder<?> binder, String property) {
    HTMLInputElement input = new HTMLInputElement();
    agent(binder).bind(input, property, null, accessor);
    return input;
  }

  private void recordEvents(DataBinder<?> binder) {
    binder.addPropertyChangeHandler(e -> events.add(e.getPropertyName() + "=" + e.getNewValue()));
  }

  // --- update on change ---

  @Test
  public void testUpdateOnChangeSwitchesTextElementsToChangeEvent() {
    assertEquals("change",
        ElementAccessors.updateOnChange(InputTextAccessor.INSTANCE).getChangeEventType());
    assertEquals("change",
        ElementAccessors.updateOnChange(TextAreaAccessor.INSTANCE).getChangeEventType());
  }

  @Test
  public void testUpdateOnChangeKeepsOtherElements() {
    assertSame(CheckboxAccessor.INSTANCE, ElementAccessors.updateOnChange(CheckboxAccessor.INSTANCE));
  }

  // --- pause / resume ---

  @Test
  public void testPausedModelChangesReachNeitherElementsNorHandlers() {
    HTMLInputElement input = bindInput(app.userBinder, "name");
    recordEvents(app.userBinder);
    String shown = input.value;

    app.userBinder.pause();
    app.userBinder.getModel().setName("Paused");

    assertTrue(app.userBinder.isPaused());
    assertEquals(shown, input.value);
    assertTrue(events.isEmpty());
  }

  @Test
  public void testResumeUpdatesElementsWithoutReplayingEvents() {
    HTMLInputElement input = bindInput(app.userBinder, "name");
    recordEvents(app.userBinder);
    app.userBinder.pause();
    app.userBinder.getModel().setName("First");
    app.userBinder.getModel().setName("Second");

    app.userBinder.resume();

    assertFalse(app.userBinder.isPaused());
    assertEquals("Second", input.value);
    assertTrue(events.isEmpty());

    app.userBinder.getModel().setName("Live");
    assertEquals("Live", input.value);
    assertEquals(List.of("name=Live"), events);
  }

  @Test
  public void testPausedInputDoesNotReachModel() {
    HTMLInputElement input = bindInput(app.userBinder, "name");
    app.userBinder.pause();

    accessor.type(input, "Typed");

    assertNull(app.userBinder.getModel().getName());
  }

  @Test
  public void testResumeFromUiCopiesElementValuesIntoModel() {
    HTMLInputElement input = bindInput(app.userBinder, "name");
    HTMLInputElement age = bindInput(app.userBinder, "age");
    recordEvents(app.userBinder);
    app.userBinder.pause();
    accessor.type(input, "Typed");
    accessor.type(age, "33");

    app.userBinder.resume(StateSync.FROM_UI);

    assertEquals("Typed", app.userBinder.getModel().getName());
    assertEquals(33, app.userBinder.getModel().getAge());
    assertTrue(events.contains("name=Typed"));
    assertTrue(events.contains("age=33"));
  }

  @Test
  public void testResumeFromUiSkipsInvalidInput() {
    HTMLInputElement age = bindInput(app.userBinder, "age");
    app.userBinder.getModel().setAge(5);
    app.userBinder.pause();
    accessor.type(age, "abc");

    app.userBinder.resume(StateSync.FROM_UI);

    assertEquals(5, app.userBinder.getModel().getAge());
  }

  @Test
  public void testResumeFromUiSkipsUncheckedRadioButtons() {
    FakeRadioAccessor radios = new FakeRadioAccessor();
    HTMLInputElement admin = new HTMLInputElement();
    admin.value = "ADMIN";
    HTMLInputElement user = new HTMLInputElement();
    user.value = "USER";
    agent(app.accountBinder).bind(admin, "role", null, radios);
    agent(app.accountBinder).bind(user, "role", null, radios);
    app.accountBinder.pause();
    radios.check(admin, user);

    app.accountBinder.resume(StateSync.FROM_UI);

    assertEquals(Role.ADMIN, app.accountBinder.getModel().getRole());
  }

  @Test
  public void testNestedBeanReplacedWhilePausedIsFollowedAfterResume() {
    HTMLInputElement city = bindInput(app.companyBinder, "address.city");
    app.companyBinder.pause();
    Address replacement = new Address();
    replacement.setCity("Replaced");
    app.companyBinder.getModel().setAddress(replacement);

    app.companyBinder.resume();

    assertEquals("Replaced", city.value);
    app.companyBinder.getModel().getAddress().setCity("Later");
    assertEquals("Later", city.value);
  }

  @Test
  public void testSetModelWhilePausedWaitsForResume() {
    HTMLInputElement input = bindInput(app.userBinder, "name");
    String shown = input.value;
    app.userBinder.pause();
    UserModel other = new UserModel();
    other.setName("Other");

    app.userBinder.setModel(other);
    assertEquals(shown, input.value);

    app.userBinder.resume();
    assertEquals("Other", input.value);
  }

  // --- setModel(..., FROM_UI) ---

  @Test
  public void testSetModelFromUiKeepsElementValuesInNewModel() {
    HTMLInputElement input = bindInput(app.userBinder, "name");
    accessor.type(input, "Entered");
    UserModel other = new UserModel();
    other.setName("Other");

    app.userBinder.setModel(other, StateSync.FROM_UI);

    assertEquals("Entered", input.value);
    assertEquals("Entered", app.userBinder.getModel().getName());
  }

  // --- java.util.Date ---

  @Test
  @SuppressWarnings("deprecation")
  public void testDateConvertedFromIsoLocalDate() {
    HTMLInputElement since = bindInput(app.accountBinder, "since");

    accessor.type(since, "2026-03-07");

    Date date = app.accountBinder.getModel().getSince();
    assertEquals(126, date.getYear());
    assertEquals(2, date.getMonth());
    assertEquals(7, date.getDate());
  }

  @Test
  @SuppressWarnings("deprecation")
  public void testDateShownAsIsoLocalDate() {
    HTMLInputElement since = bindInput(app.accountBinder, "since");

    app.accountBinder.getModel().setSince(new Date(99, 0, 5, 13, 45));

    assertEquals("1999-01-05", since.value);
  }

  @Test
  public void testInvalidDateLeavesModelUnchanged() {
    HTMLInputElement since = bindInput(app.accountBinder, "since");
    accessor.type(since, "2026-03-07");
    Date valid = app.accountBinder.getModel().getSince();

    accessor.type(since, "2026-02-30");
    assertEquals(valid, app.accountBinder.getModel().getSince());

    accessor.type(since, "07.03.2026");
    assertEquals(valid, app.accountBinder.getModel().getSince());

    accessor.type(since, "");
    assertNull(app.accountBinder.getModel().getSince());
  }
}
