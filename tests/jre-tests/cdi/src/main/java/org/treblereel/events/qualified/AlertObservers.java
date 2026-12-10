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

package org.treblereel.events.qualified;

import java.util.ArrayList;
import java.util.List;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.enterprise.inject.Any;
import jakarta.enterprise.inject.Default;

/**
 * Observers of the same event type with different qualifiers.
 */
@ApplicationScoped
public class AlertObservers {

  public final List<String> log = new ArrayList<>();

  public void onAll(@Observes Alert alert) {
    log.add("all:" + alert.text);
  }

  public void onAny(@Observes @Any Alert alert) {
    log.add("any:" + alert.text);
  }

  public void onDefault(@Observes @Default Alert alert) {
    log.add("default:" + alert.text);
  }

  public void onUrgent(@Observes @Urgent Alert alert) {
    log.add("urgent:" + alert.text);
  }

  public void onSms(@Observes @Channel("sms") Alert alert) {
    log.add("sms:" + alert.text);
  }

  public void onEmail(@Observes @Channel("email") Alert alert) {
    log.add("email:" + alert.text);
  }
}
