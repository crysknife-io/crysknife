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

import io.crysknife.ui.databinding.api.DataBinder;
import io.crysknife.ui.databinding.internal.BindableProxyRegistry;
import org.junit.Test;
import org.treblereel.AbstractTest;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;

/**
 * Models whose generated proxies used to misbehave or not compile.
 */
public class GeneratedProxyEdgeCasesTest extends AbstractTest {

  private static List<String> recordEvents(DataBinder<?> binder) {
    List<String> events = new ArrayList<>();
    binder.addPropertyChangeHandler(e -> events.add(e.getPropertyName()));
    return events;
  }

  @Test
  public void testPropertyOfGenericSuperclass() {
    DataBinder<Ticket> binder = DataBinder.forType(Ticket.class);
    List<String> events = recordEvents(binder);

    binder.getModel().setId(42L);

    assertEquals(Long.valueOf(42L), binder.getModel().getId());
    assertEquals(Long.class,
        BindableProxyRegistry.wrap(binder.getModel()).getPropertyType("id"));
    assertEquals(List.of("id"), events);
  }

  @Test
  public void testGetterAndSetterOfDifferentBoxing() {
    DataBinder<Ticket> binder = DataBinder.forType(Ticket.class);
    List<String> events = recordEvents(binder);

    binder.getModel().setCount(3);

    assertEquals(3, binder.getModel().getCount());
    assertEquals(List.of("count"), events);
  }

  @Test
  public void testSetterOverloadIsDelegatedModelMethod() {
    DataBinder<Ticket> binder = DataBinder.forType(Ticket.class);
    List<String> events = recordEvents(binder);

    binder.getModel().setTitle(7);

    assertEquals("#7", binder.getModel().getTitle());
    assertEquals(List.of("title"), events);
  }

  @Test
  public void testParameterNamedTargetIsNotTheProxyTarget() {
    Ticket source = new Ticket();
    source.setTitle("from");
    Ticket other = new Ticket();
    DataBinder<Ticket> binder = DataBinder.forModel(source);

    binder.getModel().copyTo(other);

    assertEquals("from", other.getTitle());
    assertEquals("from", source.getTitle());
  }

  @Test
  public void testModelMethodGivenAProxyReadsTheRealState() {
    Ticket source = new Ticket();
    source.setTitle("real");
    Ticket sourceProxy = DataBinder.forModel(source).getModel();
    DataBinder<Ticket> binder = DataBinder.forType(Ticket.class);
    List<String> events = recordEvents(binder);

    binder.getModel().copyFrom(sourceProxy);

    assertEquals("real", binder.getModel().getTitle());
    assertEquals(List.of("title"), events);
  }

  @Test
  public void testModelMethodWritingIntoAProxyReachesTheRealState() {
    Ticket target = new Ticket();
    DataBinder<Ticket> targetBinder = DataBinder.forModel(target);
    Ticket source = new Ticket();
    source.setTitle("copied");

    DataBinder.forModel(source).getModel().copyTo(targetBinder.getModel());

    assertEquals("copied", target.getTitle());
  }

  @Test
  public void testSubclassProxyAfterSuperclassGetter() {
    HomeAddress home = new HomeAddress();
    Company company = new Company();
    company.setAddress(home);
    Address viaGetter = DataBinder.forModel(company).getModel().getAddress();

    HomeAddress proxy = DataBinder.forModel(home).getModel();
    proxy.setFlat("12");

    assertSame(viaGetter, proxy);
    assertEquals("12", home.getFlat());
  }
}
