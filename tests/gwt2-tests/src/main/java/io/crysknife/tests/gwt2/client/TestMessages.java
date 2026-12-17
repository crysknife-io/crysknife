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
package io.crysknife.tests.gwt2.client;

import io.crysknife.ui.translation.client.annotation.TranslationBundle;
import io.crysknife.ui.translation.client.annotation.TranslationKey;

/**
 * The messages of the J2CL translation tests, so that both platforms are held to the same
 * strings; translated for {@code ru} in {@code TestMessages_ru.properties}.
 */
@TranslationBundle
public interface TestMessages {

  @TranslationKey(defaultValue = "Hello {$name}, you have {$count} messages")
  String greeting(String name, String count);

  @TranslationKey(defaultValue = "{$second} / {$first} / {$second}")
  String reordered(String first, String second);

  @TranslationKey(defaultValue = "<b>{$arg}</b>", html = true)
  String escapedHtml(String arg);

  @TranslationKey(defaultValue = "&lt;b&gt;{$arg}&lt;/b&gt; &amp;", unescapeHtmlEntities = true)
  String unescapedHtml(String arg);

  @TranslationKey(defaultValue = "It's {$n} {braces}")
  String apostrophe(String n);

  /** Braces next to each other and next to a placeholder. */
  @TranslationKey(defaultValue = "{{$n}} {}")
  String braces(String n);

  /** Set by a template through data-i18n-key. */
  @TranslationKey(defaultValue = "Hello template")
  String templateHello();

  /** The ru translation leaves the placeholder out. */
  @TranslationKey(defaultValue = "{$n} new messages")
  String dropped(String n);
}
