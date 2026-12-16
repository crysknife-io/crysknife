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

import jakarta.inject.Singleton;

/** The GWT 2 version: demo/target/site/gwt2/demo/index.html. */
@Singleton
public class Gwt2Platform implements DemoPlatform {

  @Override
  public String name() {
    return "GWT 2.13";
  }

  @Override
  public String otherName() {
    return "J2CL";
  }

  @Override
  public String otherHref() {
    return "../../j2cl/demo-j2cl/index.html";
  }

  @Override
  public String gettingStartedNote() {
    return "This version of the showcase runs on GWT 2.13. The steps below set up a J2CL project;"
        + " for GWT 2 see the ";
  }
}
