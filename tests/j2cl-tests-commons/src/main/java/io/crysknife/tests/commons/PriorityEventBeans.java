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

import java.util.ArrayList;
import java.util.List;

import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Event;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;

/**
 * Observers with priorities declared out of order, to verify observer ordering in J2CL.
 */
public class PriorityEventBeans {

  public static class Pulse {
  }

  @ApplicationScoped
  public static class PulseObservers {

    public final List<String> log = new ArrayList<>();

    public void late(@Observes @Priority(3000) Pulse pulse) {
      log.add("3000");
    }

    public void unprioritized(@Observes Pulse pulse) {
      log.add("default");
    }

    public void early(@Observes @Priority(10) Pulse pulse) {
      log.add("10");
    }
  }

  @ApplicationScoped
  public static class PulseProducer {

    @Inject
    public Event<Pulse> pulse;
  }
}
