/*
 * Copyright © 2025 Treblereel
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
package io.crysknife.ui.databinding.api;

import java.util.List;
import java.util.function.BiConsumer;

import elemental2.dom.DomGlobal;
import elemental2.dom.HTMLElement;
import io.crysknife.client.IsElement;
import io.crysknife.ui.databinding.internal.BindableProxy;
import io.crysknife.ui.databinding.internal.BindableProxyRegistry;
import io.crysknife.ui.databinding.internal.ListRows;
import io.crysknife.ui.databinding.internal.ListTarget;
import io.crysknife.ui.databinding.internal.PropertyListener;

/**
 * A container component that automatically renders list items as child DOM elements.
 *
 * <p>Usage with {@code @Bound}:
 * <pre>{@code
 * @DataField
 * @Bound(property = "tags")
 * ListComponent<String> tagsList = ListComponent.simple("ul", "li");
 * }</pre>
 *
 * <p>With custom renderer:
 * <pre>{@code
 * @DataField
 * @Bound(property = "tags")
 * ListComponent<String> tagsList = ListComponent.create("ul", "li",
 *     (tag, el) -> {
 *         el.textContent = tag;
 *         el.classList.add("badge");
 *     });
 * }</pre>
 *
 * <p>Rows are kept by the identity of their item: when the list changes, only rows of new items are
 * rendered and only rows of removed items are removed; rows of other items keep their element. The
 * renderer receives the raw item, and the row of a {@code @Bindable} item is rendered again when
 * the item changes.
 *
 * @param <M> the list element type
 * @author Dmitrii Tikhomirov
 */
public class ListComponent<M> implements IsElement<HTMLElement>, ListTarget<M> {

  private final HTMLElement container;
  private final String itemTag;
  private BiConsumer<M, HTMLElement> renderer;
  private final ListRows<M, Row> rows = new ListRows<>(new ListRows.RowFactory<M, Row>() {
    @Override
    public Row create(M item) {
      return createRow(item);
    }

    @Override
    public void destroy(Row row) {
      row.stopListening();
    }
  }, new ListRows.Container<Row>() {
    @Override
    public void insertBefore(Row row, Row before) {
      insertItemElement(row.element, before == null ? null : before.element);
    }

    @Override
    public void remove(Row row) {
      removeItemElement(row.element);
    }
  });

  /** The element of one item, and its subscription to the item's proxy if it is bindable. */
  private final class Row {
    private final Object item;
    private HTMLElement element;
    private BindableProxy<?> proxy;
    private PropertyListener listener;

    private Row(Object item) {
      this.item = item;
    }

    private void stopListening() {
      if (listener != null) {
        proxy.removePropertyListener(listener);
        listener = null;
      }
    }
  }

  private ListComponent(String containerTag, String itemTag, BiConsumer<M, HTMLElement> renderer) {
    this((HTMLElement) DomGlobal.document.createElement(containerTag), itemTag, renderer);
  }

  /**
   * Creates a ListComponent that renders into an existing container element, e.g. one taken from a
   * template. Intended for subclasses.
   *
   * @param container the element that receives the item elements
   * @param itemTag the tag for each item element
   * @param renderer a function that populates each item element from the model value
   */
  protected ListComponent(HTMLElement container, String itemTag,
      BiConsumer<M, HTMLElement> renderer) {
    this.container = container;
    this.itemTag = itemTag;
    this.renderer = renderer;
  }

  /**
   * Creates a ListComponent with the default renderer that sets {@code textContent}
   * to {@code item.toString()}.
   *
   * @param containerTag the container element tag (e.g. "ul", "ol", "div")
   * @param itemTag the tag for each item element (e.g. "li", "div")
   */
  public static <M> ListComponent<M> simple(String containerTag, String itemTag) {
    return new ListComponent<>(containerTag, itemTag,
        (item, el) -> el.textContent = String.valueOf(item));
  }

  /**
   * Creates a ListComponent with a custom renderer.
   *
   * @param containerTag the container element tag
   * @param itemTag the tag for each item element
   * @param renderer a function that populates each item element from the model value
   */
  public static <M> ListComponent<M> create(String containerTag, String itemTag,
      BiConsumer<M, HTMLElement> renderer) {
    return new ListComponent<>(containerTag, itemTag, renderer);
  }

  /**
   * Shows {@code items}: rows of items already shown are kept, rows of new items are rendered and
   * rows of removed items are removed. Called by the binding agent whenever the bound list changes.
   */
  @Override
  public void setItems(List<M> items) {
    rows.setItems(items);
  }

  /** Removes every row when the list is unbound, so rows stop listening to their items. */
  @Override
  public void unbound() {
    rows.setItems(null);
  }

  /** Replaces the renderer; rows rendered before keep their content until rendered again. */
  protected void setRenderer(BiConsumer<M, HTMLElement> renderer) {
    this.renderer = renderer;
  }

  /** Creates an empty item element. */
  protected HTMLElement createItemElement() {
    return (HTMLElement) DomGlobal.document.createElement(itemTag);
  }

  /** Inserts or moves an item element before {@code before}, or at the end if it is null. */
  protected void insertItemElement(HTMLElement element, HTMLElement before) {
    container.insertBefore(element, before);
  }

  protected void removeItemElement(HTMLElement element) {
    container.removeChild(element);
  }

  protected void replaceItemElement(HTMLElement oldElement, HTMLElement newElement) {
    container.replaceChild(newElement, oldElement);
  }

  private Row createRow(M item) {
    Object raw = item instanceof BindableProxy ? ((BindableProxy<?>) item).unwrap() : item;
    Row row = new Row(raw);
    row.element = render(raw);
    if (BindableProxyRegistry.isBindable(raw)) {
      row.proxy = BindableProxyRegistry.proxyFor(raw);
      row.listener = (source, property, oldValue, newValue) -> {
        if (row.listener == null) {
          // removed by an earlier listener of the same change
          return;
        }
        HTMLElement fresh = render(row.item);
        replaceItemElement(row.element, fresh);
        row.element = fresh;
      };
      row.proxy.addPropertyListener(row.listener);
    }
    return row;
  }

  @SuppressWarnings("unchecked")
  private HTMLElement render(Object item) {
    HTMLElement element = createItemElement();
    renderer.accept((M) item, element);
    return element;
  }

  @Override
  public HTMLElement getElement() {
    return container;
  }
}
