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

package io.crysknife.tests.commons;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.ArrayList;
import java.util.List;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Event;
import jakarta.enterprise.event.Observes;
import jakarta.enterprise.inject.Default;
import jakarta.inject.Inject;
import jakarta.inject.Qualifier;

/**
 * Qualified events and observers, to verify qualifier matching of event delivery in J2CL.
 */
public class QualifiedEventBeans {

  @Qualifier
  @Retention(RetentionPolicy.RUNTIME)
  @Target({ElementType.TYPE, ElementType.METHOD, ElementType.FIELD, ElementType.PARAMETER})
  public @interface Topic {

    String value();
  }

  public static class Message {
  }

  @ApplicationScoped
  public static class MessageProducer {

    @Inject
    public Event<Message> plain;

    @Inject
    @Topic("news")
    public Event<Message> news;
  }

  @ApplicationScoped
  public static class MessageObservers {

    public final List<String> log = new ArrayList<>();

    public void onAll(@Observes Message message) {
      log.add("all");
    }

    public void onDefault(@Observes @Default Message message) {
      log.add("default");
    }

    public void onNews(@Observes @Topic("news") Message message) {
      log.add("news");
    }

    // @Topic("sport") appears on no injection point, only on this observer
    public void onSport(@Observes @Topic("sport") Message message) {
      log.add("sport");
    }
  }
}
