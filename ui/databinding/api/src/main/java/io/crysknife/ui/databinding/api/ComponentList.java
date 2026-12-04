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
import java.util.function.Consumer;
import java.util.function.Supplier;

import elemental2.dom.HTMLElement;
import io.crysknife.client.IsElement;
import io.crysknife.ui.databinding.internal.BindableProxyRegistry;
import io.crysknife.ui.databinding.internal.ListRows;
import io.crysknife.ui.databinding.internal.ListTarget;

/**
 * Shows a bound list with one row component per item:
 *
 * <pre>{@code
 * @Inject
 * @DataField
 * @Named("ul")                // the container element's tag, "div" by default
 * @Bound(property = "people")
 * ComponentList<Person, PersonRow> people;
 * }</pre>
 *
 * <p>The row component is a {@code @Dependent} bean that implements {@link IsElement} and
 * {@link TakesValue}: {@code setValue} receives its item (the shared proxy of a {@code @Bindable}
 * item), typically to bind it with the row's own {@link DataBinder}. Rows are kept by the identity
 * of their item, so a row keeps its element, focus and state while its item stays in the list;
 * rows of removed items are destroyed ({@code @PreDestroy} runs), and unbinding the list destroys
 * all rows.
 *
 * @param <M> the item type
 * @param <C> the row component type
 * @author Dmitrii Tikhomirov
 */
public class ComponentList<M, C extends IsElement<?> & TakesValue<M>>
    implements IsElement<HTMLElement>, ListTarget<M> {

  private final HTMLElement container;
  private final ListRows<M, C> rows;

  /**
   * @param container the element that receives the row elements
   * @param rowFactory creates a row component (a new {@code @Dependent} bean)
   * @param rowDestroyer destroys a row component that is no longer shown
   */
  public ComponentList(HTMLElement container, Supplier<C> rowFactory, Consumer<C> rowDestroyer) {
    this.container = container;
    this.rows = new ListRows<>(new ListRows.RowFactory<M, C>() {
      @Override
      @SuppressWarnings("unchecked")
      public C create(M item) {
        C row = rowFactory.get();
        row.setValue(BindableProxyRegistry.isBindable(item)
            ? (M) BindableProxyRegistry.proxyFor(item) : item);
        return row;
      }

      @Override
      public void destroy(C row) {
        rowDestroyer.accept(row);
      }
    }, new ListRows.Container<C>() {
      @Override
      public void insertBefore(C row, C before) {
        insertRowElement(row.getElement(), before == null ? null : before.getElement());
      }

      @Override
      public void remove(C row) {
        removeRowElement(row.getElement());
      }
    });
  }

  @Override
  public void setItems(List<M> items) {
    rows.setItems(items);
  }

  /** Destroys every row when the list is unbound. */
  @Override
  public void unbound() {
    rows.setItems(null);
  }

  /** The row components in display order. */
  public List<C> getRows() {
    return rows.rows();
  }

  /** Inserts or moves a row element before {@code before}, or at the end if it is null. */
  protected void insertRowElement(HTMLElement element, HTMLElement before) {
    container.insertBefore(element, before);
  }

  protected void removeRowElement(HTMLElement element) {
    container.removeChild(element);
  }

  @Override
  public HTMLElement getElement() {
    return container;
  }
}
