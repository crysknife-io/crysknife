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
package io.crysknife.ui.databinding.internal;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;

/**
 * A wrapper around a {@link Map} that notifies the owning {@link BindingAgent} whenever the map is
 * mutated, directly, through the {@code Map} default methods ({@code merge}, {@code compute},
 * ...), through removals from its {@link #keySet()}, {@link #values()} and {@link #entrySet()}
 * views, or through {@code Map.Entry.setValue} on an entry of {@link #entrySet()}. Mutations that
 * leave the map unchanged notify nothing.
 *
 * @param <K> key type
 * @param <V> value type
 * @author Dmitrii Tikhomirov
 */
public class ObservableMap<K, V> implements Map<K, V> {

  private final Map<K, V> delegate;
  private final String propertyName;
  private final Consumer<String> changeNotifier;

  public ObservableMap(Map<K, V> delegate, String propertyName, Consumer<String> changeNotifier) {
    this.delegate = delegate;
    this.propertyName = propertyName;
    this.changeNotifier = changeNotifier;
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
  public boolean containsKey(Object key) {
    return delegate.containsKey(key);
  }

  @Override
  public boolean containsValue(Object value) {
    return delegate.containsValue(value);
  }

  @Override
  public V get(Object key) {
    return delegate.get(key);
  }

  @Override
  public V put(K key, V value) {
    boolean existed = delegate.containsKey(key);
    V old = delegate.put(key, value);
    if (!existed || !Objects.equals(old, value)) {
      fireChange();
    }
    return old;
  }

  @Override
  public V remove(Object key) {
    if (!delegate.containsKey(key)) {
      return null;
    }
    V old = delegate.remove(key);
    fireChange();
    return old;
  }

  @Override
  public void putAll(Map<? extends K, ? extends V> m) {
    boolean changed = false;
    for (Map.Entry<? extends K, ? extends V> entry : m.entrySet()) {
      K key = entry.getKey();
      V value = entry.getValue();
      boolean existed = delegate.containsKey(key);
      V old = delegate.put(key, value);
      changed |= !existed || !Objects.equals(old, value);
    }
    if (changed) {
      fireChange();
    }
  }

  @Override
  public void clear() {
    if (!delegate.isEmpty()) {
      delegate.clear();
      fireChange();
    }
  }

  @Override
  public Set<K> keySet() {
    return new ObservableSet<>(delegate.keySet(), propertyName, changeNotifier);
  }

  @Override
  public Collection<V> values() {
    return new ObservableCollection<>(delegate.values(), propertyName, changeNotifier);
  }

  @Override
  public Set<Map.Entry<K, V>> entrySet() {
    return new EntrySet();
  }

  public Map<K, V> unwrap() {
    return delegate;
  }

  @Override
  public boolean equals(Object o) {
    return delegate.equals(o);
  }

  @Override
  public int hashCode() {
    return delegate.hashCode();
  }

  @Override
  public String toString() {
    return delegate.toString();
  }

  /** Entry set whose entries publish {@code setValue}. */
  private final class EntrySet extends ObservableSet<Map.Entry<K, V>> {

    EntrySet() {
      super(delegate.entrySet(), propertyName, changeNotifier);
    }

    @Override
    public Iterator<Map.Entry<K, V>> iterator() {
      Iterator<Map.Entry<K, V>> it = super.iterator();
      return new Iterator<Map.Entry<K, V>>() {
        @Override
        public boolean hasNext() {
          return it.hasNext();
        }

        @Override
        public Map.Entry<K, V> next() {
          return new TrackedEntry(it.next());
        }

        @Override
        public void remove() {
          it.remove();
        }
      };
    }

    @Override
    public Object[] toArray() {
      return entries().toArray();
    }

    @Override
    public <T> T[] toArray(T[] a) {
      return entries().toArray(a);
    }

    private List<Map.Entry<K, V>> entries() {
      List<Map.Entry<K, V>> entries = new ArrayList<>();
      for (Map.Entry<K, V> entry : this) {
        entries.add(entry);
      }
      return entries;
    }
  }

  private final class TrackedEntry implements Map.Entry<K, V> {

    private final Map.Entry<K, V> entry;

    TrackedEntry(Map.Entry<K, V> entry) {
      this.entry = entry;
    }

    @Override
    public K getKey() {
      return entry.getKey();
    }

    @Override
    public V getValue() {
      return entry.getValue();
    }

    @Override
    public V setValue(V value) {
      V old = entry.setValue(value);
      if (!Objects.equals(old, value)) {
        fireChange();
      }
      return old;
    }

    @Override
    public boolean equals(Object o) {
      return entry.equals(o);
    }

    @Override
    public int hashCode() {
      return entry.hashCode();
    }

    @Override
    public String toString() {
      return entry.toString();
    }
  }
}
