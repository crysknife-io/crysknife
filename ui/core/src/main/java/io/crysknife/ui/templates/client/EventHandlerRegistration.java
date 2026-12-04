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
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * DOM listeners and other subscriptions of the templated beans of one factory, released when a
 * bean is destroyed. Beans are told apart by identity, so beans that are {@code equals()} keep
 * separate registrations.
 */
public class EventHandlerRegistration {

  private final Map<Object, List<EventHandlerHolder>> handlers = new IdentityHashMap<>();
  private final Map<Object, List<Runnable>> cleanups = new IdentityHashMap<>();

  public void add(Object instance, EventHandlerHolder handler) {
    handlers.computeIfAbsent(instance, k -> new ArrayList<>()).add(handler.attach());
  }

  /** Runs {@code cleanup} when {@code instance} is destroyed. */
  public void onClear(Object instance, Runnable cleanup) {
    cleanups.computeIfAbsent(instance, k -> new ArrayList<>()).add(cleanup);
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
    List<EventHandlerHolder> list = handlers.remove(instance);
    if (list != null) {
      for (EventHandlerHolder eventHandlerHolder : list) {
        eventHandlerHolder.remove();
      }
    }
    List<Runnable> runs = cleanups.remove(instance);
    if (runs != null) {
      for (Runnable cleanup : runs) {
        cleanup.run();
      }
    }
  }
}
