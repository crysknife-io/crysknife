/*
 * Copyright © 2020 Treblereel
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

package io.crysknife.demo.client;

/**
 * The platform a launcher builds the showcase for. The masthead says which one it is and links to
 * the other version; Get Started shows the platform's note.
 */
public interface DemoPlatform {

  /** The platform this version runs on, as shown in the masthead. */
  String name();

  /** The platform of the other version. */
  String otherName();

  /** The other version's host page, relative to this version's host page. */
  String otherHref();

  /** A sentence shown above the Get Started steps; empty for none. */
  String gettingStartedNote();
}
