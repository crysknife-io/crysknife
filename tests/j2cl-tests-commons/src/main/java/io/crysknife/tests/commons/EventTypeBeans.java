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

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.Dependent;
import jakarta.enterprise.event.Event;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;

/**
 * Observers of an interface event type and of a subtype of the declared event type, to verify in
 * J2CL (no {@code Class.getInterfaces()}) that every event type of the event object is notified.
 */
public class EventTypeBeans {

  public interface Signal {
  }

  public static class BaseSignal {
  }

  public static class ChildSignal extends BaseSignal implements Signal {
  }

  @ApplicationScoped
  public static class SignalObserver {

    public final List<Signal> signals = new ArrayList<>();

    public void onSignal(@Observes Signal signal) {
      signals.add(signal);
    }
  }

  @Dependent
  public static class DependentSignalObserver {

    public final List<Signal> signals = new ArrayList<>();

    public void onSignal(@Observes Signal signal) {
      signals.add(signal);
    }
  }

  @ApplicationScoped
  public static class ChildSignalObserver {

    public final List<ChildSignal> signals = new ArrayList<>();

    public void onChildSignal(@Observes ChildSignal signal) {
      signals.add(signal);
    }
  }

  @ApplicationScoped
  public static class SignalProducer {

    @Inject
    public Event<BaseSignal> baseSignal;
  }
}
