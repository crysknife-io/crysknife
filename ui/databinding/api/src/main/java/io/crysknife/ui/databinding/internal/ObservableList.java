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
package io.crysknife.ui.databinding.internal;

import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.ListIterator;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;

/**
 * A wrapper around a {@link List} that fires property change notifications on the owning
 * {@link BindingAgent} whenever the list is mutated.
 *
 * @param <E> element type
 * @author Dmitrii Tikhomirov
 */
public class ObservableList<E> implements List<E> {

  private final List<E> delegate;
  private final String propertyName;
  private final Consumer<String> changeNotifier;
  /** Hands out elements as shared proxies; {@code null} for non-bindable elements. */
  private final UnaryOperator<Object> elementProxies;

  public ObservableList(List<E> delegate, String propertyName, Consumer<String> changeNotifier) {
    this(delegate, propertyName, changeNotifier, null);
  }

  /**
   * @param elementProxies converts each element handed out (the shared proxy of a
   *     {@code @Bindable} element), or {@code null}; proxies passed in are stored raw
   */
  public ObservableList(List<E> delegate, String propertyName, Consumer<String> changeNotifier,
      UnaryOperator<Object> elementProxies) {
    this.delegate = delegate;
    this.propertyName = propertyName;
    this.changeNotifier = changeNotifier;
    this.elementProxies = elementProxies;
  }

  @SuppressWarnings("unchecked")
  private <T> T in(T value) {
    return elementProxies == null ? value : (T) ElementProxies.in(value);
  }

  private <T> Collection<T> inAll(Collection<T> values) {
    return elementProxies == null ? values : ElementProxies.inAll(values);
  }

  private E out(E element) {
    return ElementProxies.out(elementProxies, element);
  }

  private void fireChange() {
    changeNotifier.accept(propertyName);
  }

  @Override
  public int size() {
    return delegate.size();
  }

  @Override
  public boolean isEmpty() {
    return delegate.isEmpty();
  }

  @Override
  public boolean contains(Object o) {
    return delegate.contains(in(o));
  }

  @Override
  public Iterator<E> iterator() {
    return listIterator();
  }

  @Override
  public Object[] toArray() {
    return ElementProxies.outAll(elementProxies, delegate.toArray());
  }

  @Override
  @SuppressWarnings("unchecked")
  public <T> T[] toArray(T[] a) {
    return (T[]) ElementProxies.outAll(elementProxies, delegate.toArray(a));
  }

  @Override
  public boolean add(E e) {
    boolean result = delegate.add(in(e));
    if (result) {
      fireChange();
    }
    return result;
  }

  @Override
  public boolean remove(Object o) {
    boolean result = delegate.remove(in(o));
    if (result) {
      fireChange();
    }
    return result;
  }

  @Override
  public boolean containsAll(Collection<?> c) {
    return delegate.containsAll(inAll(c));
  }

  @Override
  public boolean addAll(Collection<? extends E> c) {
    boolean result = delegate.addAll(inAll(c));
    if (result) {
      fireChange();
    }
    return result;
  }

  @Override
  public boolean addAll(int index, Collection<? extends E> c) {
    boolean result = delegate.addAll(index, inAll(c));
    if (result) {
      fireChange();
    }
    return result;
  }

  @Override
  public boolean removeAll(Collection<?> c) {
    boolean result = delegate.removeAll(inAll(c));
    if (result) {
      fireChange();
    }
    return result;
  }

  @Override
  public boolean retainAll(Collection<?> c) {
    boolean result = delegate.retainAll(inAll(c));
    if (result) {
      fireChange();
    }
    return result;
  }

  @Override
  public void clear() {
    if (!delegate.isEmpty()) {
      delegate.clear();
      fireChange();
    }
  }

  @Override
  public E get(int index) {
    return out(delegate.get(index));
  }

  @Override
  public E set(int index, E element) {
    E old = delegate.set(index, in(element));
    fireChange();
    return out(old);
  }

  @Override
  public void add(int index, E element) {
    delegate.add(index, in(element));
    fireChange();
  }

  @Override
  public E remove(int index) {
    E removed = delegate.remove(index);
    fireChange();
    return out(removed);
  }

  @Override
  public int indexOf(Object o) {
    return delegate.indexOf(in(o));
  }

  @Override
  public int lastIndexOf(Object o) {
    return delegate.lastIndexOf(in(o));
  }

  @Override
  public ListIterator<E> listIterator() {
    return listIterator(0);
  }

  @Override
  public ListIterator<E> listIterator(int index) {
    ListIterator<E> it = delegate.listIterator(index);
    return new ListIterator<E>() {
      @Override
      public boolean hasNext() {
        return it.hasNext();
      }

      @Override
      public E next() {
        return out(it.next());
      }

      @Override
      public boolean hasPrevious() {
        return it.hasPrevious();
      }

      @Override
      public E previous() {
        return out(it.previous());
      }

      @Override
      public int nextIndex() {
        return it.nextIndex();
      }

      @Override
      public int previousIndex() {
        return it.previousIndex();
      }

      @Override
      public void remove() {
        it.remove();
        fireChange();
      }

      @Override
      public void set(E e) {
        it.set(in(e));
        fireChange();
      }

      @Override
      public void add(E e) {
        it.add(in(e));
        fireChange();
      }
    };
  }

  @Override
  public List<E> subList(int fromIndex, int toIndex) {
    return new ObservableList<>(delegate.subList(fromIndex, toIndex), propertyName, changeNotifier,
        elementProxies);
  }

  public List<E> unwrap() {
    return delegate;
  }

  @Override
  public String toString() {
    return delegate.toString();
  }

  @Override
  public boolean equals(Object o) {
    return delegate.equals(o);
  }

  @Override
  public int hashCode() {
    return delegate.hashCode();
  }
}
