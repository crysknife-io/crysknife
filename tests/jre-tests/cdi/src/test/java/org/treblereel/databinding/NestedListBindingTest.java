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

import io.crysknife.ui.databinding.api.DataBinder;
import org.junit.Test;
import org.treblereel.AbstractTest;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

public class NestedListBindingTest extends AbstractTest {

  private static Company companyWithTags(String... tags) {
    Address address = new Address();
    address.setTags(new ArrayList<>(Arrays.asList(tags)));
    Company company = new Company();
    company.setAddress(address);
    return company;
  }

  private RecordingListComponent list() {
    return (RecordingListComponent) app.companyListBean.tags;
  }

  private DataBinder<Company> binder() {
    return app.companyListBean.binder;
  }

  @Test
  public void testNullIntermediateRendersNothing() {
    assertNull(list().items);
  }

  @Test
  public void testSetModelRendersNestedList() {
    binder().setModel(companyWithTags("a", "b"));
    assertEquals(List.of("a", "b"), list().items);
  }

  @Test
  public void testMutatingNestedListRerendersOnce() {
    binder().setModel(companyWithTags("a"));
    int before = list().renders;

    binder().getModel().getAddress().getTags().add("b");

    assertEquals(List.of("a", "b"), list().items);
    assertEquals(before + 1, list().renders);
  }

  @Test
  public void testReplacingNestedListRerenders() {
    binder().setModel(companyWithTags("a"));

    binder().getModel().getAddress().setTags(new ArrayList<>(List.of("x", "y")));

    assertEquals(List.of("x", "y"), list().items);
  }

  @Test
  public void testReplacingIntermediateBeanRerendersAndDetachesOldList() {
    binder().setModel(companyWithTags("a"));
    List<String> oldTags = binder().getModel().getAddress().getTags();

    binder().getModel().setAddress(companyWithTags("new").getAddress());
    assertEquals(List.of("new"), list().items);

    oldTags.add("stale");
    assertEquals(List.of("new"), list().items);

    binder().getModel().getAddress().getTags().add("fresh");
    assertEquals(List.of("new", "fresh"), list().items);
  }

  @Test
  public void testIntermediateBecomingNullClearsList() {
    binder().setModel(companyWithTags("a"));

    binder().getModel().setAddress(null);

    assertNull(list().items);
  }

  @Test
  public void testUnbindNestedListStopsUpdates() {
    binder().setModel(companyWithTags("a"));
    int before = list().renders;

    binder().unbind("address.tags");
    binder().getModel().getAddress().getTags().add("b");

    assertEquals(before, list().renders);
  }

  @Test
  public void testProgrammaticNestedBindList() {
    app.companyBinder.setModel(companyWithTags("p"));
    RecordingListComponent component = new RecordingListComponent();

    app.companyBinder.bindList(component, "address.tags");
    assertEquals(List.of("p"), component.items);

    app.companyBinder.getModel().getAddress().getTags().remove("p");
    assertEquals(List.of(), component.items);
  }
}
