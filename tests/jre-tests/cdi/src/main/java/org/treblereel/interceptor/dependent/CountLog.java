/*
 * Copyright © 2024 Treblereel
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
package org.treblereel.interceptor.dependent;

import java.util.ArrayList;
import java.util.List;

import jakarta.enterprise.context.ApplicationScoped;

/** What the {@code @Dependent} {@link CountingInterceptor} instances did. */
@ApplicationScoped
public class CountLog {

  public final List<CountingInterceptor> created = new ArrayList<>();
  public final List<CountingInterceptor> destroyed = new ArrayList<>();
  public final List<UnscopedCountingInterceptor> unscopedCreated = new ArrayList<>();
  public final List<UnscopedCountingInterceptor> unscopedDestroyed = new ArrayList<>();

  public void clear() {
    created.clear();
    destroyed.clear();
    unscopedCreated.clear();
    unscopedDestroyed.clear();
  }
}
