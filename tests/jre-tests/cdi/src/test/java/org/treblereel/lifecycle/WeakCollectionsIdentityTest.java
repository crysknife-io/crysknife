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

package org.treblereel.lifecycle;

import io.crysknife.client.internal.weak.WeakMap;
import io.crysknife.client.internal.weak.WeakSet;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class WeakCollectionsIdentityTest {

  @Test
  public void testWeakMapKeepsEqualKeysSeparate() {
    WeakMap<EqualKey, String> map = new WeakMap<>();
    EqualKey first = new EqualKey();
    EqualKey second = new EqualKey();
    map.set(first, "first");
    map.set(second, "second");

    assertEquals("first", map.get(first));
    assertEquals("second", map.get(second));
    assertTrue(map.delete(first));
    assertFalse(map.has(first));
    assertTrue(map.has(second));
    assertEquals("second", map.get(second));
  }

  @Test
  public void testWeakMapLookupSurvivesKeyHashCodeChanges() {
    WeakMap<EqualKey, String> map = new WeakMap<>();
    EqualKey key = new EqualKey();
    map.set(key, "value");
    key.value++;

    assertTrue(map.has(key));
    assertEquals("value", map.get(key));
    assertTrue(map.delete(key));
    assertFalse(map.has(key));
  }

  @Test
  public void testWeakMapDeleteReportsKeysWithNullValues() {
    WeakMap<EqualKey, String> map = new WeakMap<>();
    EqualKey key = new EqualKey();
    map.set(key, null);

    assertTrue(map.has(key));
    assertTrue(map.delete(key));
    assertFalse(map.delete(key));
  }

  @Test
  public void testWeakMapClearRemovesAllKeys() {
    WeakMap<EqualKey, String> map = new WeakMap<>();
    EqualKey first = new EqualKey();
    EqualKey second = new EqualKey();
    map.set(first, "first");
    map.set(second, "second");
    map.clear();

    assertFalse(map.has(first));
    assertFalse(map.has(second));
  }

  @Test
  public void testWeakSetKeepsEqualInstancesSeparate() {
    WeakSet<EqualKey> set = new WeakSet<>();
    EqualKey first = new EqualKey();
    EqualKey second = new EqualKey();
    set.add(first);
    set.add(second);

    assertTrue(set.delete(first));
    assertFalse(set.has(first));
    assertTrue(set.has(second));
    second.value++;
    assertTrue(set.has(second));
    assertTrue(set.delete(second));
    assertFalse(set.has(second));
  }

  private static class EqualKey {

    private int value = 1;

    @Override
    public boolean equals(Object other) {
      return other instanceof EqualKey && value == ((EqualKey) other).value;
    }

    @Override
    public int hashCode() {
      return value;
    }
  }
}
