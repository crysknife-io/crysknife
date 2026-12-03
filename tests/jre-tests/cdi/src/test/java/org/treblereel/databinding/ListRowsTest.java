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
import io.crysknife.ui.databinding.api.DataBinder;
import io.crysknife.ui.databinding.api.ListComponent;
import io.crysknife.ui.databinding.internal.BindableProxyRegistry;
import io.crysknife.ui.databinding.internal.ListRows;
import org.junit.Test;
import org.treblereel.AbstractTest;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * Rows are kept by the identity of their item: only new items get rows, only removed items lose
 * them, and only rows out of place are moved.
 */
public class ListRowsTest extends AbstractTest {

  /** A row is a holder of its item; the container records its children and every operation. */
  private static final class Row {
    final Object item;

    Row(Object item) {
      this.item = item;
    }
  }

  private final List<Row> children = new ArrayList<>();
  private final List<String> ops = new ArrayList<>();
  private final List<Row> destroyed = new ArrayList<>();

  private final ListRows<Object, Row> rows = new ListRows<>(
      new ListRows.RowFactory<Object, Row>() {
        @Override
        public Row create(Object item) {
          ops.add("create " + item);
          return new Row(item);
        }

        @Override
        public void destroy(Row row) {
          destroyed.add(row);
        }
      },
      new ListRows.Container<Row>() {
        @Override
        public void insertBefore(Row row, Row before) {
          children.remove(row);
          children.add(before == null ? children.size() : children.indexOf(before), row);
          ops.add("insert " + row.item);
        }

        @Override
        public void remove(Row row) {
          children.remove(row);
          ops.add("remove " + row.item);
        }
      });

  private List<Object> items() {
    List<Object> items = new ArrayList<>();
    for (Row row : children) {
      items.add(row.item);
    }
    return items;
  }

  @Test
  public void testAppendCreatesOnlyNewRow() {
    rows.setItems(Arrays.asList("a", "b"));
    ops.clear();

    rows.setItems(Arrays.asList("a", "b", "c"));

    assertEquals(Arrays.asList("create c", "insert c"), ops);
    assertEquals(Arrays.asList("a", "b", "c"), items());
  }

  @Test
  public void testRemoveDestroysOnlyThatRow() {
    rows.setItems(Arrays.asList("a", "b", "c"));
    Row b = children.get(1);
    ops.clear();

    rows.setItems(Arrays.asList("a", "c"));

    assertEquals(Arrays.asList("remove b"), ops);
    assertEquals(Arrays.asList(b), destroyed);
  }

  @Test
  public void testReorderMovesOnlyOutOfPlaceRows() {
    rows.setItems(Arrays.asList("a", "b", "c"));
    List<Row> before = new ArrayList<>(children);
    ops.clear();

    rows.setItems(Arrays.asList("c", "a", "b"));

    assertEquals(Arrays.asList("insert c"), ops);
    assertEquals(Arrays.asList("c", "a", "b"), items());
    assertTrue(children.containsAll(before));
  }

  @Test
  public void testRotationMovesOnlyOneRow() {
    rows.setItems(Arrays.asList("a", "b", "c"));
    ops.clear();

    rows.setItems(Arrays.asList("b", "c", "a"));

    assertEquals(Arrays.asList("insert a"), ops);
    assertEquals(Arrays.asList("b", "c", "a"), items());
  }

  @Test
  public void testMovingOneRowAcrossTheListMovesOnlyThatRow() {
    rows.setItems(Arrays.asList("a", "b", "c", "d", "e"));
    ops.clear();

    rows.setItems(Arrays.asList("b", "c", "d", "e", "a"));

    assertEquals(Arrays.asList("insert a"), ops);
    assertEquals(Arrays.asList("b", "c", "d", "e", "a"), items());
  }

  @Test
  public void testReverseKeepsOrderCorrect() {
    rows.setItems(Arrays.asList("a", "b", "c", "d"));

    rows.setItems(Arrays.asList("d", "c", "b", "a"));

    assertEquals(Arrays.asList("d", "c", "b", "a"), items());
  }

  @Test
  public void testDuplicateItemsGetOwnRows() {
    String shared = new String("x");
    rows.setItems(Arrays.asList(shared, shared));
    assertEquals(2, children.size());
    Row second = children.get(1);

    rows.setItems(Arrays.asList(shared));

    assertEquals(1, children.size());
    assertEquals(Arrays.asList(second), destroyed);
  }

  @Test
  public void testReplacingListWithSameObjectsKeepsRows() {
    List<Object> list = Arrays.asList("a", "b");
    rows.setItems(list);
    List<Row> before = new ArrayList<>(children);
    ops.clear();

    rows.setItems(new ArrayList<>(list));

    assertTrue(ops.isEmpty());
    assertEquals(before, children);
  }

  @Test
  public void testSetReplacesRowInPlace() {
    rows.setItems(Arrays.asList("a", "b", "c"));
    Row b = children.get(1);

    rows.setItems(Arrays.asList("a", "x", "c"));

    assertEquals(Arrays.asList("a", "x", "c"), items());
    assertEquals(Arrays.asList(b), destroyed);
  }

  @Test
  public void testNullListRemovesAllRows() {
    rows.setItems(Arrays.asList("a", "b"));

    rows.setItems(null);

    assertTrue(children.isEmpty());
    assertEquals(2, destroyed.size());
    assertTrue(rows.rows().isEmpty());
  }

  @Test
  public void testRowsAreKeyedByRawObjectOfProxies() {
    Person person = new Person();
    rows.setItems(Arrays.asList(person));
    Row row = children.get(0);
    ops.clear();

    rows.setItems(Arrays.asList(BindableProxyRegistry.proxyFor(person)));

    assertTrue(ops.isEmpty());
    assertSame(row, children.get(0));
  }

  // --- ListComponent on top of the engine ---

  /** Records rendered items instead of touching the native DOM. */
  private static final class TestListComponent extends ListComponent<Person> {
    final List<Object> rendered = new ArrayList<>();
    final List<HTMLElement> elements = new ArrayList<>();

    TestListComponent() {
      super(new HTMLElement(), "li", null);
      setRenderer((item, el) -> rendered.add(item));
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
  public void testRendererReceivesRawItem() {
    Person person = new Person();
    TestListComponent list = new TestListComponent();

    list.setItems(Arrays.asList((Person) BindableProxyRegistry.proxyFor(person)));

    assertSame(person, list.rendered.get(0));
  }

  @Test
  public void testRendererRowRedrawnWhenBindableItemChanges() {
    Person person = new Person();
    Person other = new Person();
    TestListComponent list = new TestListComponent();
    list.setItems(Arrays.asList(person, other));
    list.rendered.clear();

    DataBinder.forModel(person).getModel().setFirst("Changed");

    assertEquals(Arrays.asList(person), list.rendered);
    assertEquals(2, list.elements.size());
  }

  @Test
  public void testRemovedRendererRowStopsListening() {
    Person person = new Person();
    TestListComponent list = new TestListComponent();
    list.setItems(Arrays.asList(person));
    int listening = BindableProxyRegistry.proxyFor(person).propertyListenerCount();

    list.setItems(new ArrayList<>());

    assertEquals(listening - 1, BindableProxyRegistry.proxyFor(person).propertyListenerCount());
  }
}
