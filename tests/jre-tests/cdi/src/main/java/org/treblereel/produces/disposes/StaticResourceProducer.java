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
package org.treblereel.produces.disposes;

import java.util.ArrayList;
import java.util.List;

import jakarta.enterprise.context.Dependent;
import jakarta.enterprise.inject.Disposes;
import jakarta.enterprise.inject.Produces;

public class StaticResourceProducer {

  public static final List<StaticResource> DISPOSED = new ArrayList<>();

  @Produces
  @Dependent
  public static StaticResource staticResource() {
    return new StaticResource(0);
  }

  public static void close(@Disposes StaticResource resource) {
    resource.closeCalls++;
    DISPOSED.add(resource);
  }
}
