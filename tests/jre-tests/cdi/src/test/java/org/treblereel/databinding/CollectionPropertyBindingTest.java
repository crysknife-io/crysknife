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
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import io.crysknife.ui.databinding.api.DataBinder;
import org.junit.Before;
import org.junit.Test;
import org.treblereel.AbstractTest;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

public class CollectionPropertyBindingTest extends AbstractTest {

  private final List<String> events = new ArrayList<>();
  private DataBinder<Group> binder;

  @Before
  public void createBinder() {
    binder = DataBinder.forType(Group.class);
  }

  private Group model() {
    return binder.getModel();
  }

  private void record() {
    binder.addPropertyChangeHandler(e -> events.add(e.getPropertyName()));
  }

  // --- mutations through the getter ---

  @Test
  public void testSetMutationThroughGetterFires() {
    record();
    model().getRoles().add("admin");
    assertEquals(List.of("roles"), events);
  }

  @Test
  public void testMapPutThroughGetterFires() {
    record();
    model().getScores().put("a", 1);
    assertEquals(List.of("scores"), events);
  }

  @Test
  public void testMapViewRemovalThroughGetterFires() {
    model().getScores().put("a", 1);
    record();
    model().getScores().keySet().remove("a");
    assertEquals(List.of("scores"), events);
  }

  @Test
  public void testMapDefaultMethodThroughGetterFires() {
    record();
    model().getScores().merge("a", 5, Integer::sum);
    assertEquals(List.of("scores"), events);
  }

  @Test
  public void testMapEntrySetValueThroughGetterFires() {
    model().getScores().put("a", 1);
    record();

    for (java.util.Map.Entry<String, Integer> entry : model().getScores().entrySet()) {
      entry.setValue(2);
      entry.setValue(2);
    }

    assertEquals(Integer.valueOf(2), model().getScores().get("a"));
    assertEquals(List.of("scores"), events);
  }

  @Test
  public void testCollectionMutationThroughGetterFires() {
    record();
    model().getNotes().add("n");
    assertEquals(List.of("notes"), events);
  }

  @Test
  public void testUnchangedMutationFiresNothing() {
    model().getRoles().add("admin");
    record();
    model().getRoles().add("admin");
    assertEquals(List.of(), events);
  }

  // --- mutations made by business methods ---

  @Test
  public void testBusinessMethodMutatingSetFires() {
    record();
    model().addRole("admin");
    assertEquals(List.of("roles"), events);
  }

  @Test
  public void testBusinessMethodMutatingMapFires() {
    record();
    model().putScore("a", 1);
    assertEquals(List.of("scores"), events);
  }

  @Test
  public void testBusinessMethodMutatingCollectionFires() {
    record();
    model().addNote("n");
    assertEquals(List.of("notes"), events);
  }

  @Test
  public void testBusinessMethodLeavingMapUnchangedFiresNothing() {
    model().putScore("a", 1);
    record();
    model().putScore("a", 1);
    assertEquals(List.of(), events);
  }

  @Test
  public void testBusinessMethodLeavingSetUnchangedFiresNothing() {
    model().addRole("admin");
    model().addRole("user");
    record();
    model().addRole("admin");
    assertEquals(List.of(), events);
  }

  // --- replacement ---

  @Test
  public void testReplacingSetWithEqualCopyFires() {
    record();
    model().setRoles(new HashSet<>(model().getRoles()));
    assertEquals(List.of("roles"), events);
  }

  @Test
  public void testMutationOfReplacedSetIsTracked() {
    Set<String> fresh = new HashSet<>();
    model().setRoles(fresh);
    record();
    model().getRoles().add("x");
    assertEquals(List.of("roles"), events);
  }

  // --- arrays in business methods ---

  @Test
  public void testArrayParameterAndResultAreDelegated() {
    model().addRole("admin");
    assertEquals(3, model().sum(new int[] {1, 2}));
    assertArrayEquals(new String[] {"admin"}, model().rolesArray());
  }
}
