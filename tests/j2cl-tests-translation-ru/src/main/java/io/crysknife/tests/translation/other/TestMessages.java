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
package io.crysknife.tests.translation.other;

import io.crysknife.ui.translation.client.annotation.TranslationBundle;
import io.crysknife.ui.translation.client.annotation.TranslationKey;

/** A bundle with the same name as one in another package, and its own translations. */
@TranslationBundle
public interface TestMessages {

  // the key of TestMessages.welcome in the other package; the method name differs so that
  // data-i18n-key='TestMessages.welcome' in templates stays unambiguous
  @TranslationKey(defaultValue = "Welcome (other)", key = "welcome")
  String otherWelcome();
}
