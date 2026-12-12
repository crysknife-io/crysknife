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
package io.crysknife.samples.multi.shared.api;

/** Paths of the REST API, used by the server's resource and by the browser's client. */
public final class TodoApi {

  public static final String TODOS = "/api/todos";
  public static final String BY_ID = "/{id}";

  private TodoApi() {}

  /** Returns what is wrong with the title, or {@code null} if it is valid. */
  public static String checkTitle(String title) {
    return title == null || title.trim().isEmpty() ? "Enter a title" : null;
  }
}
