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

import java.lang.annotation.Annotation;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Predicate;

import jakarta.inject.Named;

import io.crysknife.client.internal.BeanManagerUtil;
import io.crysknife.client.internal.QualifierUtil;
import io.crysknife.client.internal.weak.WeakReference;

public class ObserverRegistry {

  public static final ObserverRegistry INSTANCE = new ObserverRegistry();

  /** Priority of an observer without {@code @Priority}: {@code APPLICATION + 500}. */
  public static final int DEFAULT_PRIORITY = 2500;

  private static final Annotation[] NO_QUALIFIERS = new Annotation[0];
  private static final String ANY =
      BeanManagerUtil.qualifierToString(QualifierUtil.ANY_ANNOTATION);
  private static final String DEFAULT =
      BeanManagerUtil.qualifierToString(QualifierUtil.DEFAULT_ANNOTATION);

  // observed type -> subscriptions, in registration order
  private final Map<Class<?>, List<Subscription>> observers = new LinkedHashMap<>();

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
    subscribe(eventType, ownerInstance, accepts, NO_QUALIFIERS, callback);
  }

  /**
   * Subscribes like {@link #subscribe(Class, Object, Predicate, Consumer)}, notified only for
   * events that have all the given observer qualifiers (CDI 2.0, section 10.2); no qualifiers, or
   * only {@code @Any}, observes every event of the type.
   */
  public void subscribe(Class<?> eventType, Object ownerInstance, Predicate<Object> accepts,
      Annotation[] qualifiers, Consumer<Object> callback) {
    subscribe(eventType, ownerInstance, accepts, qualifiers, DEFAULT_PRIORITY, callback);
  }

  /**
   * Subscribes like {@link #subscribe(Class, Object, Predicate, Annotation[], Consumer)} with the
   * given priority: observers are notified by ascending priority (CDI 2.0, section 10.5.2).
   */
  public void subscribe(Class<?> eventType, Object ownerInstance, Predicate<Object> accepts,
      Annotation[] qualifiers, int priority, Consumer<Object> callback) {
    add(eventType, new Subscription(ownerInstance, null, accepts, qualifiers, priority,
        (owner, event) -> callback.accept(event)));
  }

  /**
   * Subscribes like {@link #subscribe(Class, Object, Predicate, Annotation[], int, Consumer)}, but
   * holds the owner weakly: a bean dropped without {@code destroyBean} can be garbage-collected,
   * and its subscription goes with it. The callback receives the owner, so that it need not hold
   * it.
   */
  public void subscribeWeakly(Class<?> eventType, Object ownerInstance, Predicate<Object> accepts,
      Annotation[] qualifiers, int priority, BiConsumer<Object, Object> callback) {
    add(eventType, new Subscription(null, new WeakReference<>(ownerInstance), accepts,
        qualifiers, priority, callback));
  }

  /**
   * Adds a subscription after the last one of the same owner, so that the subscriptions of an
   * owner stay together, in the order of the owner's first subscription.
   */
  private void add(Class<?> eventType, Subscription subscription) {
    List<Subscription> subscriptions = observers.computeIfAbsent(eventType, k -> new ArrayList<>());
    Object owner = subscription.owner();
    for (int i = subscriptions.size() - 1; i >= 0; i--) {
      if (subscriptions.get(i).isOwnedBy(owner)) {
        subscriptions.add(i + 1, subscription);
        return;
      }
    }
    subscriptions.add(subscription);
  }

  public void unsubscribe(Class<?> eventType, Object ownerInstance) {
    List<Subscription> subscriptions = observers.get(eventType);
    if (subscriptions != null) {
      subscriptions.removeIf(subscription -> subscription.isOwnedBy(ownerInstance));
      if (subscriptions.isEmpty()) {
        observers.remove(eventType);
      }
    }
  }

  public void unsubscribeAll(Object ownerInstance) {
    for (List<Subscription> subscriptions : observers.values()) {
      subscriptions.removeIf(subscription -> subscription.isOwnedBy(ownerInstance));
    }
    observers.values().removeIf(List::isEmpty);
  }

  /**
   * Notifies the observers of every event type of the event (CDI 2.0, section 10.1) by ascending
   * priority; among equal priorities, observers of the runtime class of the event object and its
   * superclasses come first, most specific first, then those of any other observed type (an
   * interface) whose subscription accepts the event.
   *
   * @param eventType the type the event was fired with; used only if the event is null
   */
  public void fire(Class<?> eventType, Object event) {
    fire(eventType, event, NO_QUALIFIERS);
  }

  /**
   * Fires like {@link #fire(Class, Object)} an event with the given qualifiers: only observers
   * whose qualifiers the event has are notified. The event also has {@code @Any}, and
   * {@code @Default} unless it has a qualifier other than {@code @Named}.
   */
  public void fire(Class<?> eventType, Object event, Annotation[] qualifiers) {
    Set<String> eventQualifiers = getEventQualifiers(qualifiers);
    List<Class<?>> hierarchy = getTypeHierarchy(event != null ? event.getClass() : eventType);
    // one pass: drops the subscriptions of collected owners and picks the notified ones, the
    // observers of the event's classes by position in the hierarchy, the others after them
    List<List<Subscription>> byClass = new ArrayList<>(hierarchy.size());
    for (int i = 0; i < hierarchy.size(); i++) {
      byClass.add(null);
    }
    List<Subscription> others = new ArrayList<>();
    Iterator<Map.Entry<Class<?>, List<Subscription>>> entries = observers.entrySet().iterator();
    while (entries.hasNext()) {
      Map.Entry<Class<?>, List<Subscription>> entry = entries.next();
      int position = hierarchy.indexOf(entry.getKey());
      List<Subscription> picked = position >= 0 ? new ArrayList<>() : others;
      Iterator<Subscription> subscriptions = entry.getValue().iterator();
      while (subscriptions.hasNext()) {
        Subscription subscription = subscriptions.next();
        if (subscription.owner() == null) {
          subscriptions.remove();
        } else if ((position >= 0 || subscription.accepts(event))
            && subscription.observes(eventQualifiers)) {
          picked.add(subscription);
        }
      }
      if (entry.getValue().isEmpty()) {
        entries.remove();
      }
      if (position >= 0) {
        byClass.set(position, picked);
      }
    }
    List<Subscription> snapshot = new ArrayList<>();
    for (List<Subscription> picked : byClass) {
      if (picked != null) {
        snapshot.addAll(picked);
      }
    }
    snapshot.addAll(others);
    // stable: observers with equal priority keep the type order above
    snapshot.sort((first, second) -> Integer.compare(first.priority, second.priority));
    for (Subscription subscription : snapshot) {
      Object owner = subscription.owner();
      // a weakly held owner may have been collected meanwhile
      if (owner != null) {
        subscription.callback.accept(owner, event);
      }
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

  private static Set<String> getEventQualifiers(Annotation[] qualifiers) {
    Set<String> keys = new HashSet<>();
    boolean onlyNamed = true;
    for (Annotation qualifier : qualifiers) {
      String key = BeanManagerUtil.qualifierToString(qualifier);
      if (!key.equals(ANY) && !key.equals(DEFAULT)) {
        keys.add(key);
        onlyNamed &= qualifier instanceof Named;
      }
    }
    keys.add(ANY);
    if (onlyNamed) {
      keys.add(DEFAULT);
    }
    return keys;
  }

  private static final class Subscription {
    // one of the two: the owner, or a weak reference to it
    private final Object owner;
    private final WeakReference<Object> weakOwner;
    private final Predicate<Object> accepts;
    private final Annotation[] qualifiers;
    // the qualifier keys, computed on the first fire
    private String[] qualifierKeys;
    private final int priority;
    private final BiConsumer<Object, Object> callback;

    private Subscription(Object owner, WeakReference<Object> weakOwner, Predicate<Object> accepts,
        Annotation[] qualifiers, int priority, BiConsumer<Object, Object> callback) {
      this.owner = owner;
      this.weakOwner = weakOwner;
      this.accepts = accepts;
      this.qualifiers = qualifiers;
      this.priority = priority;
      this.callback = callback;
    }

    /** The owner, or null once a weakly held owner was garbage-collected. */
    private Object owner() {
      return weakOwner != null ? weakOwner.get() : owner;
    }

    private boolean isOwnedBy(Object candidate) {
      return owner() == candidate;
    }

    private boolean accepts(Object event) {
      return accepts != null && event != null && accepts.test(event);
    }

    // keys are computed on fire, once the qualifier member renderers are registered
    private boolean observes(Set<String> eventQualifiers) {
      if (qualifierKeys == null) {
        String[] keys = new String[qualifiers.length];
        for (int i = 0; i < qualifiers.length; i++) {
          keys[i] = BeanManagerUtil.qualifierToString(qualifiers[i]);
        }
        qualifierKeys = keys;
      }
      for (String key : qualifierKeys) {
        if (!eventQualifiers.contains(key)) {
          return false;
        }
      }
      return true;
    }
  }
}
