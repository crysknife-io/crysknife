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

import io.crysknife.client.internal.Assert;
import io.crysknife.client.internal.collections.ImmutableMultimap;
import io.crysknife.client.internal.collections.Multimap;

/**
 * Where a {@link NavigationFilter} sends a navigation instead. A redirect of a URL the user opened
 * replaces that URL in the browser history, so that going back does not land on it again.
 */
public final class Redirect {

  private static final Redirect STAY = new Redirect(null, null, ImmutableMultimap.of());

  final Class<?> page;
  final Class<? extends UniquePageRole> role;
  final Multimap<String, String> state;

  private Redirect(Class<?> page, Class<? extends UniquePageRole> role,
      Multimap<String, String> state) {
    this.page = page;
    this.role = role;
    this.state = state;
  }

  /** Goes to the given page instead. */
  public static Redirect to(Class<?> page) {
    return to(page, ImmutableMultimap.of());
  }

  /** Goes to the given page, with the given state, instead. */
  public static Redirect to(Class<?> page, Multimap<String, String> state) {
    return new Redirect(Assert.notNull(page), null, Assert.notNull(state));
  }

  /** Goes to the page with the given role instead. */
  public static Redirect toRole(Class<? extends UniquePageRole> role) {
    return new Redirect(null, Assert.notNull(role), ImmutableMultimap.of());
  }

  /**
   * Cancels the navigation: the current page stays, and the URL shows it again. If there is no
   * current page yet, nothing is shown.
   */
  public static Redirect stay() {
    return STAY;
  }

  boolean isStay() {
    return this == STAY;
  }
}
