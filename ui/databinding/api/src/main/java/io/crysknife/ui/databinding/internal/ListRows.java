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

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Keeps one row per list item, by the identity of the item's raw object (proxies are unwrapped).
 * On every {@link #setItems} call it reuses the rows of items still in the list, creates rows for
 * new items, destroys rows of removed items, and moves only the rows that are out of place, so
 * untouched rows keep their DOM node, focus and state.
 *
 * @param <M> the item type
 * @param <R> the row type
 * @author Dmitrii Tikhomirov
 */
public final class ListRows<M, R> {

  /** Creates the row of a new item and destroys the row of a removed one. */
  public interface RowFactory<M, R> {

    /** @param item the item as the list hands it out (the shared proxy of a bindable item) */
    R create(M item);

    void destroy(R row);
  }

  /** The element that holds the rows, in order. */
  public interface Container<R> {

    /** Inserts {@code row}, or moves it if present, before {@code before}; at the end if null. */
    void insertBefore(R row, R before);

    void remove(R row);
  }

  private static final class Entry<R> {
    final Object key;
    final R row;

    Entry(Object key, R row) {
      this.key = key;
      this.row = row;
    }
  }

  private final RowFactory<M, R> factory;
  private final Container<R> container;
  /** The rows in container order. */
  private final List<Entry<R>> entries = new ArrayList<>();

  public ListRows(RowFactory<M, R> factory, Container<R> container) {
    this.factory = factory;
    this.container = container;
  }

  @SuppressWarnings("unchecked")
  public void setItems(List<?> items) {
    // 1. the current rows by item identity; the same object listed twice has two rows
    Map<Object, ArrayDeque<Entry<R>>> reusable = new IdentityHashMap<>();
    for (Entry<R> entry : entries) {
      reusable.computeIfAbsent(entry.key, k -> new ArrayDeque<>()).add(entry);
    }

    // 2. the target order: a reused row for each item still present, a new row otherwise
    List<Entry<R>> target = new ArrayList<>();
    if (items != null) {
      for (Object item : items) {
        Object key = ElementProxies.in(item);
        ArrayDeque<Entry<R>> candidates = reusable.get(key);
        Entry<R> entry = candidates == null ? null : candidates.poll();
        target.add(entry != null ? entry : new Entry<>(key, factory.create((M) item)));
      }
    }

    // 3. rows of removed items
    for (ArrayDeque<Entry<R>> left : reusable.values()) {
      for (Entry<R> entry : left) {
        container.remove(entry.row);
        entries.remove(entry);
        factory.destroy(entry.row);
      }
    }

    // 4. keep the longest run of rows already in target order, move or insert only the others
    Map<Entry<R>, Integer> position = new IdentityHashMap<>();
    for (int i = 0; i < entries.size(); i++) {
      position.put(entries.get(i), i);
    }
    boolean[] stable = stableRows(target, position);
    Entry<R> anchor = null;
    for (int i = target.size() - 1; i >= 0; i--) {
      Entry<R> entry = target.get(i);
      if (!stable[i]) {
        container.insertBefore(entry.row, anchor == null ? null : anchor.row);
      }
      anchor = entry;
    }
    entries.clear();
    entries.addAll(target);
  }

  /**
   * Marks the target rows that form a longest increasing subsequence of current positions: they are
   * already in the right relative order and need not move. New rows (no position) are never stable.
   */
  private static <R> boolean[] stableRows(List<Entry<R>> target, Map<Entry<R>, Integer> position) {
    int n = target.size();
    int[] tails = new int[n];
    int[] previous = new int[n];
    int length = 0;
    for (int i = 0; i < n; i++) {
      Integer pos = position.get(target.get(i));
      previous[i] = -1;
      if (pos == null) {
        continue;
      }
      int low = 0;
      int high = length;
      while (low < high) {
        int mid = (low + high) >>> 1;
        if (position.get(target.get(tails[mid])) < pos) {
          low = mid + 1;
        } else {
          high = mid;
        }
      }
      previous[i] = low > 0 ? tails[low - 1] : -1;
      tails[low] = i;
      if (low == length) {
        length++;
      }
    }
    boolean[] stable = new boolean[n];
    for (int i = length > 0 ? tails[length - 1] : -1; i >= 0; i = previous[i]) {
      stable[i] = true;
    }
    return stable;
  }

  /** The rows in container order. */
  public List<R> rows() {
    List<R> rows = new ArrayList<>(entries.size());
    for (Entry<R> entry : entries) {
      rows.add(entry.row);
    }
    return Collections.unmodifiableList(rows);
  }
}
