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
package org.treblereel.injection.nested;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import org.treblereel.injection.dependent.CountedDependent;

/** Holds a nested bean whose simple name is also used by a bean nested in NestedA. */
public class NestedB {

  @ApplicationScoped
  public static class Foo {

    @Inject
    CountedDependent dep;

    public CountedDependent dep() {
      return dep;
    }
  }
}
