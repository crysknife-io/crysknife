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

import elemental2.dom.HTMLInputElement;
import io.crysknife.ui.databinding.api.DataBinder;
import io.crysknife.ui.databinding.internal.BindableProxy;
import io.crysknife.ui.databinding.internal.BindableProxyRegistry;
import org.junit.Test;
import org.treblereel.AbstractTest;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * Proxies publish changes to property listeners; each DataBinder owns the agent that listens.
 */
public class SharedProxyTest extends AbstractTest {

  private final FakeInputAccessor accessor = new FakeInputAccessor();

  @Test
  public void testUnbindAllDetachesAgentFromProxy() {
    BindableProxy<?> proxy = (BindableProxy<?>) app.userBinder.getModel();
    app.userBinder.getAgent().bind(new HTMLInputElement(), "name", null, accessor);
    int bound = proxy.propertyListenerCount();
    assertTrue(bound >= 1);

    app.userBinder.unbind();

    assertEquals(bound - 1, proxy.propertyListenerCount());
  }

  private HTMLInputElement bindInput(DataBinder<?> binder, String property) {
    HTMLInputElement input = new HTMLInputElement();
    binder.getAgent().bind(input, property, null, accessor);
    return input;
  }

  @Test
  public void testTwoBindersOnSameObjectSeeEachOther() {
    UserModel raw = new UserModel();
    DataBinder<UserModel> first = DataBinder.forModel(raw);
    DataBinder<UserModel> second = DataBinder.forModel(raw);
    assertSame(first.getModel(), second.getModel());
    HTMLInputElement input = bindInput(first, "name");

    second.getModel().setName("x");

    assertEquals("x", input.value);
  }

  @Test
  public void testNestedObjectReachedThroughTwoParentsIsShared() {
    Address address = new Address();
    Company one = new Company();
    one.setAddress(address);
    Company two = new Company();
    two.setAddress(address);
    DataBinder<Company> b1 = DataBinder.forModel(one);
    DataBinder<Company> b2 = DataBinder.forModel(two);
    assertSame(b1.getModel().getAddress(), b2.getModel().getAddress());
    HTMLInputElement city = bindInput(b1, "address.city");

    b2.getModel().getAddress().setCity("Shared");

    assertEquals("Shared", city.value);
  }

  @Test
  public void testGetModelReturnsNewProxyAfterSetModel() {
    UserModel before = app.userBinder.getModel();
    UserModel next = new UserModel();

    app.userBinder.setModel(next);

    assertNotSame(before, app.userBinder.getModel());
    assertSame(app.userBinder.getModel(), BindableProxyRegistry.proxyFor(next));
  }

  @Test
  public void testOldModelNoLongerUpdatesElementsAfterSetModel() {
    HTMLInputElement input = bindInput(app.userBinder, "name");
    UserModel before = app.userBinder.getModel();
    app.userBinder.setModel(new UserModel());

    before.setName("stale");

    assertNotEquals("stale", input.value);
  }

  @Test
  public void testDestroyingBeanDetachesItsBinder() {
    UserModel raw = new UserModel();
    BindableProxy<UserModel> proxy = BindableProxyRegistry.proxyFor(raw);
    int before = proxy.propertyListenerCount();
    ProgrammaticRowBean bean =
        app.beanManager.lookupBean(ProgrammaticRowBean.class).getInstance();
    bean.binder.setModel(raw);
    bean.binder.addPropertyChangeHandler(event -> {
    });
    assertEquals(before + 1, proxy.propertyListenerCount());

    app.beanManager.destroyBean(bean);

    assertEquals(before, proxy.propertyListenerCount());
  }
}
