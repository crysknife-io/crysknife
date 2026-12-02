/*
 * Copyright © 2021 Treblereel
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

package io.crysknife.client.internal.event;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;

public class ObserverRegistry {

  public static final ObserverRegistry INSTANCE = new ObserverRegistry();

  // observed type -> (ownerInstance -> subscriptions), in registration order
  private final Map<Class<?>, Map<OwnerIdentity, List<Subscription>>> observers =
      new LinkedHashMap<>();

  /**
   * Subscribes to events whose runtime class is {@code eventType} or one of its subclasses.
   * Interfaces cannot be matched this way, since J2CL has no {@code Class.getInterfaces()}: use
   * {@link #subscribe(Class, Object, Predicate, Consumer)} for them.
   */
  public void subscribe(Class<?> eventType, Object ownerInstance, Consumer<Object> callback) {
    subscribe(eventType, ownerInstance, null, callback);
  }

  /**
   * Subscribes to events of type {@code eventType}, where {@code accepts} tells whether an event
   * object is an instance of it, typically {@code event -> event instanceof EventType}. This
   * matches interfaces as well, without reflection.
   */
  public void subscribe(Class<?> eventType, Object ownerInstance, Predicate<Object> accepts,
      Consumer<Object> callback) {
    observers.computeIfAbsent(eventType, k -> new LinkedHashMap<>())
        .computeIfAbsent(new OwnerIdentity(ownerInstance), k -> new ArrayList<>())
        .add(new Subscription(accepts, callback));
  }

  public void unsubscribe(Class<?> eventType, Object ownerInstance) {
    Map<OwnerIdentity, List<Subscription>> byOwner = observers.get(eventType);
    if (byOwner != null) {
      byOwner.remove(new OwnerIdentity(ownerInstance));
      if (byOwner.isEmpty()) {
        observers.remove(eventType);
      }
    }
  }

  public void unsubscribeAll(Object ownerInstance) {
    OwnerIdentity owner = new OwnerIdentity(ownerInstance);
    for (Map<OwnerIdentity, List<Subscription>> byOwner : observers.values()) {
      byOwner.remove(owner);
    }
    observers.values().removeIf(Map::isEmpty);
  }

  /**
   * Notifies the observers of every event type of the event (CDI 2.0, section 10.1): the runtime
   * class of the event object and its superclasses first, most specific first, then any other
   * observed type (an interface) whose subscription accepts the event.
   *
   * @param eventType the type the event was fired with; used only if the event is null
   */
  public void fire(Class<?> eventType, Object event) {
    List<Class<?>> hierarchy = getTypeHierarchy(event != null ? event.getClass() : eventType);
    List<Consumer<Object>> snapshot = new ArrayList<>();
    for (Class<?> type : hierarchy) {
      Map<OwnerIdentity, List<Subscription>> byOwner = observers.get(type);
      if (byOwner != null) {
        byOwner.values().forEach(subscriptions -> subscriptions
            .forEach(subscription -> snapshot.add(subscription.callback)));
      }
    }
    for (Map.Entry<Class<?>, Map<OwnerIdentity, List<Subscription>>> entry : observers
        .entrySet()) {
      if (hierarchy.contains(entry.getKey())) {
        continue;
      }
      entry.getValue().values()
          .forEach(subscriptions -> subscriptions.stream()
              .filter(subscription -> subscription.accepts(event))
              .forEach(subscription -> snapshot.add(subscription.callback)));
    }
    for (Consumer<Object> callback : snapshot) {
      callback.accept(event);
    }
  }

  private List<Class<?>> getTypeHierarchy(Class<?> type) {
    List<Class<?>> hierarchy = new ArrayList<>();
    Class<?> current = type;
    while (current != null && current != Object.class) {
      hierarchy.add(current);
      current = current.getSuperclass();
    }
    return hierarchy;
  }

  private static final class Subscription {
    private final Predicate<Object> accepts;
    private final Consumer<Object> callback;

    private Subscription(Predicate<Object> accepts, Consumer<Object> callback) {
      this.accepts = accepts;
      this.callback = callback;
    }

    private boolean accepts(Object event) {
      return accepts != null && event != null && accepts.test(event);
    }
  }

  // Keep insertion order without using the owner's equals/hashCode implementations.
  private static final class OwnerIdentity {

    private final Object owner;

    private OwnerIdentity(Object owner) {
      this.owner = owner;
    }

    @Override
    public boolean equals(Object other) {
      return other instanceof OwnerIdentity && owner == ((OwnerIdentity) other).owner;
    }

    @Override
    public int hashCode() {
      return System.identityHashCode(owner);
    }
  }
}
