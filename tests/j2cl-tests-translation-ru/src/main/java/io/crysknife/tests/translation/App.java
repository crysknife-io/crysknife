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

package io.crysknife.tests.translation;

import jakarta.annotation.PostConstruct;
import jakarta.inject.Inject;

import elemental2.dom.DomGlobal;
import io.crysknife.annotation.Application;
import org.treblereel.j2cl.processors.annotations.GWT3EntryPoint;

@Application
public class App {

  @Inject
  TestMessages messages;

  @Inject
  io.crysknife.tests.translation.other.TestMessages otherMessages;

  @Inject
  Screens.ScreenMessages screenMessages;

  @Inject
  TranslatedComponent translatedComponent;

  @GWT3EntryPoint
  public void onModuleLoad() {
    new AppBootstrap(this).initialize();
  }

  @PostConstruct
  public void init() {
    DomGlobal.document.body.appendChild(translatedComponent.getElement());
  }
}
