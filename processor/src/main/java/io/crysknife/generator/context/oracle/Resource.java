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
package io.crysknife.generator.context.oracle;

import java.nio.charset.StandardCharsets;

/** A resource found by the {@link ResourceOracle}, such as a template or a stylesheet. */
public final class Resource {

  private final String path;
  private final String location;
  private final byte[] content;

  Resource(String path, String location, byte[] content) {
    this.path = path;
    this.location = location;
    this.content = content;
  }

  /** The path of the resource, relative to the root of its location: {@code org/demo/App.html}. */
  public String getPath() {
    return path;
  }

  /** Where the resource was found: the processor class loader or a {@code Filer} location. */
  public String getLocation() {
    return location;
  }

  /** The text of the resource: always UTF-8, whatever the JVM's default charset. */
  public String readUtf8() {
    return new String(content, StandardCharsets.UTF_8);
  }

  @Override
  public String toString() {
    return path + " (" + location + ")";
  }
}
