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

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.Dependent;
import jakarta.enterprise.inject.Disposes;
import jakarta.enterprise.inject.Produces;

@ApplicationScoped
public class ResourceProducer {

  public final List<Resource> disposed = new ArrayList<>();

  @Produces
  @Dependent
  public Resource resource() {
    return new Resource("default");
  }

  @Produces
  @Dependent
  @Special
  public Resource special() {
    return new Resource("special");
  }

  public void close(@Disposes Resource resource) {
    resource.close("close");
    disposed.add(resource);
  }

  public void closeSpecial(@Disposes @Special Resource resource) {
    resource.close("closeSpecial");
    disposed.add(resource);
  }
}
