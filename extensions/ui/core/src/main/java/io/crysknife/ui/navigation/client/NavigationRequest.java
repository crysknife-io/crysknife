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

import io.crysknife.client.internal.collections.ImmutableMultimap;

/** The page a navigation is about to show, as a {@link NavigationFilter} sees it. */
public final class NavigationRequest {

  private final String pageName;
  private final Class<?> pageType;
  private final ImmutableMultimap<String, String> state;
  private final String currentPageName;

  NavigationRequest(String pageName, Class<?> pageType, ImmutableMultimap<String, String> state,
      String currentPageName) {
    this.pageName = pageName;
    this.pageType = pageType;
    this.state = state;
    this.currentPageName = currentPageName;
  }

  /** The name of the page about to be shown. */
  public String getPageName() {
    return pageName;
  }

  /** The class of the page about to be shown. */
  public Class<?> getPageType() {
    return pageType;
  }

  /** The state of the page about to be shown: its path and query parameters. */
  public ImmutableMultimap<String, String> getState() {
    return state;
  }

  /** The name of the page shown now, or null if there is none yet. */
  public String getCurrentPageName() {
    return currentPageName;
  }
}
