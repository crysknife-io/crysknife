/*
 * Copyright (C) 2015 Red Hat, Inc. and/or its affiliates.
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

package io.crysknife.ui.navigation.client;

/**
 * Decides, before a page is created, whether a navigation goes on. Every bean that implements this
 * interface is asked, in the order of {@link #priority()}, after the page's own security check.
 * The first filter that returns a {@link Redirect} ends the round: the page is not created and the
 * current page is not hidden.
 */
public interface NavigationFilter {

  /** Filters with a lower priority are asked first. */
  default int priority() {
    return 0;
  }

  /**
   * @param request the page about to be shown and its state
   *
   * @return null to let the navigation go on, or where to go instead
   */
  Redirect filter(NavigationRequest request);
}
