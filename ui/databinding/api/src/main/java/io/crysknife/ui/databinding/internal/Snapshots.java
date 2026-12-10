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
import java.util.Map;
import java.util.Objects;

/**
 * Compares a copy of a collection or map, taken before a delegated method of a bindable proxy ran,
 * with the live one after it, without copying the live one again.
 */
public final class Snapshots {

  private Snapshots() {}

  /** Whether {@code now} has the items of {@code before}, equal and in the same order. */
  public static boolean same(List<?> before, Collection<?> now) {
    if (before.size() != now.size()) {
      return false;
    }
    Iterator<?> items = now.iterator();
    for (Object item : before) {
      if (!items.hasNext() || !Objects.equals(item, items.next())) {
        return false;
      }
    }
    return !items.hasNext();
  }

  /** Whether {@code now} has the entries of {@code before}, keys found as a hash map finds them. */
  public static boolean same(Map<?, ?> before, Map<?, ?> now) {
    if (before.size() != now.size()) {
      return false;
    }
    for (Map.Entry<?, ?> entry : now.entrySet()) {
      Object key = entry.getKey();
      if (!before.containsKey(key) || !Objects.equals(before.get(key), entry.getValue())) {
        return false;
      }
    }
    return true;
  }
}
