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
package io.crysknife.client.internal.event;

import java.lang.annotation.Annotation;

import jakarta.enterprise.event.Event;

public class EventImpl<T> implements Event<T> {

  private final Class<?> eventType;
  private final ObserverRegistry registry;
  private final Annotation[] qualifiers;

  public EventImpl(Class<?> eventType, ObserverRegistry registry) {
    this(eventType, registry, new Annotation[0]);
  }

  /**
   * @param qualifiers the qualifiers of the fired events, those of the {@code Event} injection
   *        point
   */
  public EventImpl(Class<?> eventType, ObserverRegistry registry, Annotation[] qualifiers) {
    this.eventType = eventType;
    this.registry = registry;
    this.qualifiers = qualifiers;
  }

  @Override
  public void fire(T event) {
    registry.fire(eventType, event, qualifiers);
  }
}
