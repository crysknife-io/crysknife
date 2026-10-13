/*
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The ASF licenses this file
 * to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.  You may obtain a copy of the License at
 *
 *   http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied.  See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */

package io.crysknife.client.internal.weak;

import java.lang.ref.ReferenceQueue;
import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.Map;

import io.crysknife.client.internal.GwtIncompatible;

/** JRE counterpart of JavaScript weak collections, whose keys are compared by identity. */
@GwtIncompatible
final class WeakIdentityMap<K, V> {

  private static final Object NULL_KEY = new Object();

  private final ReferenceQueue<Object> queue = new ReferenceQueue<>();
  private final Map<IdentityReference, V> entries = new HashMap<>();

  void clear() {
    entries.clear();
    removeCollectedKeys();
  }

  boolean delete(K key) {
    removeCollectedKeys();
    IdentityReference reference = new IdentityReference(key, null);
    boolean present = entries.containsKey(reference);
    entries.remove(reference);
    return present;
  }

  V get(K key) {
    removeCollectedKeys();
    return entries.get(new IdentityReference(key, null));
  }

  boolean has(K key) {
    removeCollectedKeys();
    return entries.containsKey(new IdentityReference(key, null));
  }

  void set(K key, V value) {
    removeCollectedKeys();
    entries.put(new IdentityReference(key, queue), value);
  }

  private void removeCollectedKeys() {
    Object reference;
    while ((reference = queue.poll()) != null) {
      entries.remove(reference);
    }
  }

  private static final class IdentityReference extends WeakReference<Object> {

    private final int hashCode;

    private IdentityReference(Object key, ReferenceQueue<Object> queue) {
      super(key == null ? NULL_KEY : key, queue);
      hashCode = System.identityHashCode(key == null ? NULL_KEY : key);
    }

    @Override
    public int hashCode() {
      return hashCode;
    }

    @Override
    public boolean equals(Object other) {
      if (this == other) {
        return true;
      }
      if (!(other instanceof IdentityReference)) {
        return false;
      }
      Object key = get();
      return key != null && key == ((IdentityReference) other).get();
    }
  }
}
