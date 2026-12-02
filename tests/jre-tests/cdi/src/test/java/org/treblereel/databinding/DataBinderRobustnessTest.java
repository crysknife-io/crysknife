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

import java.lang.annotation.Annotation;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import elemental2.dom.HTMLInputElement;
import io.crysknife.ui.databinding.api.DataBinder;
import io.crysknife.ui.databinding.api.PropertyChangeEvent;
import io.crysknife.ui.databinding.internal.BindableProxy;
import io.crysknife.ui.databinding.provider.DataBinderContextualTypeProvider;
import org.junit.Test;
import org.treblereel.AbstractTest;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

public class DataBinderRobustnessTest extends AbstractTest {

  private static Object unwrap(Object model) {
    return ((BindableProxy<?>) model).unwrap();
  }

  // --- null models ---

  @Test
  public void testSetModelRejectsNull() {
    NullPointerException e =
        assertThrows(NullPointerException.class, () -> app.userBinder.setModel(null));
    assertTrue(e.getMessage(), e.getMessage().contains("model"));
  }

  @Test
  public void testForModelRejectsNull() {
    assertThrows(NullPointerException.class, () -> DataBinder.forModel(null));
  }

  // --- proxies and subclasses passed as models ---

  @Test
  public void testForModelUnwrapsProxy() {
    UserModel raw = new UserModel();
    DataBinder<UserModel> first = DataBinder.forModel(raw);

    DataBinder<UserModel> second = DataBinder.forModel(first.getModel());
    second.getModel().setName("B");

    assertSame(raw, unwrap(second.getModel()));
    assertEquals("B", raw.getName());
  }

  @Test
  public void testSetModelUnwrapsProxy() {
    UserModel raw = new UserModel();
    UserModel otherProxy = DataBinder.forModel(raw).getModel();

    app.userBinder.setModel(otherProxy);

    assertSame(raw, unwrap(app.userBinder.getModel()));
  }

  @Test
  public void testForModelOfNonBindableSubclassExplainsWorkaround() {
    IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
        () -> DataBinder.forModel(new SpecialUser()));
    assertTrue(e.getMessage(), e.getMessage().contains(UserModel.class.getName()));
    assertTrue(e.getMessage(), e.getMessage().contains("forType"));
  }

  @Test
  public void testForTypeOfSuperclassAcceptsSubclassModel() {
    DataBinder<UserModel> binder = DataBinder.forType(UserModel.class);
    SpecialUser special = new SpecialUser();
    special.setName("special");

    binder.setModel(special);

    assertEquals("special", binder.getModel().getName());
  }

  @Test
  public void testSettingProxyAsNestedBeanStoresRawBean() {
    Company raw = new Company();
    DataBinder<Company> binder = DataBinder.forModel(raw);
    Address address = DataBinder.forModel(new Address()).getModel();

    binder.getModel().setAddress(address);

    assertSame(unwrap(address), raw.getAddress());
  }

  // --- change events ---

  @Test
  public void testSettingSameValueFiresNoEvent() {
    UserModel model = app.userBinder.getModel();
    model.setName("A");
    List<PropertyChangeEvent<?>> events = new ArrayList<>();
    app.userBinder.addPropertyChangeHandler(events::add);

    model.setName("A");
    model.setAge(0);
    model.setEmail(null);

    assertEquals(0, events.size());
  }

  @Test
  public void testReplacingListWithEqualInstanceStillFires() {
    DataBinder<Address> binder = DataBinder.forType(Address.class);
    List<String> tags = new ArrayList<>(List.of("a"));
    binder.getModel().setTags(tags);
    List<PropertyChangeEvent<?>> events = new ArrayList<>();
    binder.addPropertyChangeHandler(events::add);

    binder.getModel().setTags(tags);
    assertEquals(0, events.size());

    binder.getModel().setTags(new ArrayList<>(List.of("a")));
    assertEquals(1, events.size());
  }

  // --- bound properties ---

  @Test
  public void testBoundPropertiesIncludeListsAndAreReadOnly() {
    Set<String> bound = app.companyListBean.binder.getBoundProperties();

    assertTrue(bound.toString(), bound.contains("address.tags"));
    assertThrows(UnsupportedOperationException.class, () -> bound.add("x"));
  }

  // --- raw DataBinder injection ---

  @Test
  public void testProviderRejectsMissingTypeArgument() {
    DataBinderContextualTypeProvider provider = new DataBinderContextualTypeProvider(null);

    IllegalStateException e = assertThrows(IllegalStateException.class,
        () -> provider.provide(new Class<?>[0], new Annotation[0]));
    assertTrue(e.getMessage(), e.getMessage().contains("DataBinder<"));
  }

  // --- generated proxies for special model shapes ---

  @Test
  public void testNestedStaticClassIsBindable() {
    NestedModels.Inner inner = new NestedModels.Inner();
    inner.setValue("v");
    ModelHolder holder = new ModelHolder();
    holder.setInner(inner);
    app.holderBinder.setModel(holder);
    FakeInputAccessor accessor = new FakeInputAccessor();
    HTMLInputElement input = new HTMLInputElement();

    ((BindableProxy<?>) app.holderBinder.getModel()).getBindingAgent()
        .bind(input, "inner.value", null, accessor);
    assertEquals("v", input.value);

    accessor.type(input, "w");
    assertEquals("w", inner.getValue());

    assertNotNull(DataBinder.forType(NestedModels.Inner.class).getModel());
  }

  @Test
  public void testBindableWithoutPropertiesHasProxy() {
    assertNotNull(DataBinder.forType(EmptyModel.class).getModel());
    app.holderBinder.getModel().setEmpty(new EmptyModel());
    assertTrue(app.holderBinder.getModel().getEmpty() instanceof BindableProxy);
  }
}
