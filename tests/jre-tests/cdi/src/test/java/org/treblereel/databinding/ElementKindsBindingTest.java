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

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import elemental2.dom.HTMLElement;
import elemental2.dom.HTMLInputElement;
import io.crysknife.ui.databinding.internal.BindableProxy;
import io.crysknife.ui.databinding.internal.BindingAgent;
import org.junit.Test;
import org.treblereel.AbstractTest;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Binding of {@code HasValue} components, radio button groups and multi-value elements
 * ({@code <select multiple>}).
 */
public class ElementKindsBindingTest extends AbstractTest {

  private final FakeRadioAccessor radios = new FakeRadioAccessor();
  private final FakeMultiValueAccessor multi = new FakeMultiValueAccessor();

  private BindingAgent accountAgent() {
    return ((BindableProxy<?>) app.accountBinder.getModel()).getBindingAgent();
  }

  private HTMLInputElement radio(String value) {
    HTMLInputElement button = new HTMLInputElement();
    button.value = value;
    accountAgent().bind(button, "role", null, radios);
    return button;
  }

  private HTMLElement multiSelect(String property) {
    HTMLElement select = new HTMLElement();
    accountAgent().bind(select, property, null, multi);
    return select;
  }

  // --- @Bound HasValue components ---

  @Test
  public void testBoundComponentFollowsModel() {
    BoundComponentBean bean = app.boundComponentBean;
    bean.binder.getModel().setName("John");
    assertEquals("John", bean.name.getValue());
  }

  @Test
  public void testComponentInputUpdatesModel() {
    BoundComponentBean bean = app.boundComponentBean;
    bean.name.type("Jane");
    assertEquals("Jane", bean.binder.getModel().getName());
  }

  @Test
  public void testTypedComponentValueIsPassedAsIs() {
    BoundComponentBean bean = app.boundComponentBean;
    bean.ageCounter.change(41);
    assertEquals(41, bean.binder.getModel().getAge());

    bean.binder.getModel().setAge(7);
    assertEquals(Integer.valueOf(7), bean.ageCounter.getValue());
  }

  @Test
  public void testComponentConverterIsApplied() {
    BoundComponentBean bean = app.boundComponentBean;
    bean.binder.getModel().setEmail("a@b.c");
    assertEquals("A@B.C", bean.email.getValue());

    bean.email.type("Mail@Example.COM");
    assertEquals("mail@example.com", bean.binder.getModel().getEmail());
    // like an input element, the source keeps what the user entered
    assertEquals("Mail@Example.COM", bean.email.getValue());
  }

  @Test
  public void testComponentAndElementOfSamePropertyStayInSync() {
    BoundComponentBean bean = app.boundComponentBean;
    TextComponent second = new TextComponent();
    bean.binder.bind(second, "name");

    bean.name.type("Shared");

    assertEquals("Shared", second.getValue());
  }

  @Test
  public void testUnbindRemovesComponentListener() {
    TextComponent component = new TextComponent();
    app.userBinder.bind(component, "name");
    assertEquals(1, component.listenerCount());

    app.userBinder.unbind("name");

    assertEquals(0, component.listenerCount());
    component.type("ignored");
    assertNull(app.userBinder.getModel().getName());
  }

  @Test
  public void testSetModelUpdatesComponent() {
    TextComponent component = new TextComponent();
    app.userBinder.bind(component, "name");
    UserModel other = new UserModel();
    other.setName("Other");

    app.userBinder.setModel(other);

    assertEquals("Other", component.getValue());
  }

  // --- radio button groups ---

  @Test
  public void testRadioGroupShowsModelValue() {
    HTMLInputElement admin = radio("ADMIN");
    HTMLInputElement user = radio("USER");

    app.accountBinder.getModel().setRole(Role.USER);

    assertFalse(admin.checked);
    assertTrue(user.checked);
  }

  @Test
  public void testCheckingRadioSetsModelAndUnchecksOthers() {
    HTMLInputElement admin = radio("ADMIN");
    HTMLInputElement user = radio("USER");
    app.accountBinder.getModel().setRole(Role.USER);

    radios.check(admin, user);

    assertEquals(Role.ADMIN, app.accountBinder.getModel().getRole());
    assertTrue(admin.checked);
    assertFalse(user.checked);
  }

  @Test
  public void testNullModelValueUnchecksEveryRadio() {
    HTMLInputElement admin = radio("ADMIN");
    HTMLInputElement user = radio("USER");
    app.accountBinder.getModel().setRole(Role.ADMIN);

    app.accountBinder.getModel().setRole(null);

    assertFalse(admin.checked);
    assertFalse(user.checked);
  }

  @Test
  public void testRadioWithUnknownValueLeavesModelUnchanged() {
    HTMLInputElement admin = radio("ADMIN");
    HTMLInputElement bogus = radio("GUEST");
    app.accountBinder.getModel().setRole(Role.ADMIN);

    radios.check(bogus, admin);

    assertEquals(Role.ADMIN, app.accountBinder.getModel().getRole());
  }

  // --- multi-value elements ---

  @Test
  public void testMultiSelectToEnumSet() {
    HTMLElement select = multiSelect("roles");

    multi.select(select, "USER", "ADMIN");

    Set<Role> roles = app.accountBinder.getModel().getRoles();
    assertEquals(new LinkedHashSet<>(Arrays.asList(Role.USER, Role.ADMIN)), roles);
  }

  @Test
  public void testEnumSetShownByName() {
    HTMLElement select = multiSelect("roles");

    app.accountBinder.getModel().setRoles(new LinkedHashSet<>(Arrays.asList(Role.ADMIN)));

    assertEquals(Arrays.asList("ADMIN"), multi.selected(select));
  }

  @Test
  public void testMutatingBoundSetUpdatesElement() {
    HTMLElement select = multiSelect("roles");

    app.accountBinder.getModel().getRoles().add(Role.USER);

    assertEquals(Arrays.asList("USER"), multi.selected(select));
  }

  @Test
  public void testMultiSelectToIntegerList() {
    HTMLElement select = multiSelect("codes");

    multi.select(select, "1", " 2 ");

    assertEquals(Arrays.asList(1, 2), app.accountBinder.getModel().getCodes());
  }

  @Test
  public void testInvalidElementLeavesListUnchanged() {
    HTMLElement select = multiSelect("codes");
    multi.select(select, "3");

    multi.select(select, "3", "x");

    assertEquals(Arrays.asList(3), app.accountBinder.getModel().getCodes());
  }

  @Test
  public void testMultiSelectToStringList() {
    HTMLElement select = multiSelect("names");

    multi.select(select, "a", "b");

    List<String> names = app.accountBinder.getModel().getNames();
    assertEquals(Arrays.asList("a", "b"), names);
  }
}
