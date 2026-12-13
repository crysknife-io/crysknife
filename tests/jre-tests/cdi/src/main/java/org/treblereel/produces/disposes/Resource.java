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

/**
 * Created by producers only: it has no no-arg or {@code @Inject} constructor, so it is not a bean
 * of its own.
 */
public class Resource {

  public final String kind;
  public int closeCalls;
  public String closedBy;

  public Resource(String kind) {
    this.kind = kind;
  }

  void close(String by) {
    closeCalls++;
    closedBy = by;
  }
}
