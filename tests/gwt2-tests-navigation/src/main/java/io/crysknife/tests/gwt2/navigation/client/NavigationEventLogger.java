/*
 * Copyright © 2025 Treblereel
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
package io.crysknife.tests.gwt2.navigation.client;

import java.util.Map;
import java.util.TreeMap;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;

import io.crysknife.ui.navigation.client.NavigationEvent;

/** Logs every NavigationEvent with the name and the state of the page. */
@ApplicationScoped
public class NavigationEventLogger {

  void onNavigation(@Observes NavigationEvent event) {
    Map<String, Object> state = new TreeMap<>(event.getPageRequest().getState());
    NavigationTestLogger.log("[Event] " + event.getPageRequest().getPageName() + " " + state);
  }
}
