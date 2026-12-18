/*
 * Copyright © 2023 Treblereel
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

package io.crysknife.ui.templates.client;

import java.util.ArrayList;
import java.util.List;

import io.crysknife.client.internal.weak.WeakMap;

/**
 * DOM listeners and other subscriptions of the templated beans of one factory, released when a
 * bean is destroyed. Beans are told apart by identity, so beans that are {@code equals()} keep
 * separate registrations. The registrations are weak in the bean: a {@code @Dependent} bean that is
 * never destroyed is not kept alive by its factory.
 */
public class EventHandlerRegistration {

  private final WeakMap<Object, List<EventHandlerHolder>> handlers = new WeakMap<>();
  private final WeakMap<Object, List<Runnable>> cleanups = new WeakMap<>();

  public void add(Object instance, EventHandlerHolder handler) {
    listOf(handlers, instance).add(handler.attach());
  }

  /** Runs {@code cleanup} when {@code instance} is destroyed. */
  public void onClear(Object instance, Runnable cleanup) {
    listOf(cleanups, instance).add(cleanup);
  }

  public void remove(Object key, EventHandlerHolder handler) {
    List<EventHandlerHolder> list = handlers.get(key);
    if (list != null) {
      list.remove(handler.remove());
    }
  }

  public void clear(Object instance) {
    if (instance == null) {
      return;
    }
    List<EventHandlerHolder> list = handlers.get(instance);
    handlers.delete(instance);
    if (list != null) {
      for (EventHandlerHolder eventHandlerHolder : list) {
        eventHandlerHolder.remove();
      }
    }
    List<Runnable> runs = cleanups.get(instance);
    cleanups.delete(instance);
    if (runs != null) {
      for (Runnable cleanup : runs) {
        cleanup.run();
      }
    }
  }

  private static <V> List<V> listOf(WeakMap<Object, List<V>> map, Object instance) {
    List<V> list = map.get(instance);
    if (list == null) {
      list = new ArrayList<>();
      map.set(instance, list);
    }
    return list;
  }
}
