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
package io.crysknife.ui.translation.generator;

import java.util.function.ToIntFunction;

import com.google.javascript.jscomp.JsMessage;
import io.crysknife.exception.GenerationException;

/**
 * Turns a message as users write it for {@code goog.getMsg} ({@code Hello {$name}}) into GWT's
 * MessageFormat ({@code Hello {0}}), so that GWT2 returns the same string J2CL does.
 */
final class MessageFormats {

  private MessageFormats() {}

  /**
   * The MessageFormat pattern of {@code message}. As in {@code goog.getMsg}, {@code html} and
   * {@code unescapeHtmlEntities} apply to the message itself, before values are substituted, so
   * they never touch the arguments.
   *
   * @param parameterIndex the index of the parameter a placeholder stands for, or a negative
   *        number if there is none
   * @throws GenerationException for a placeholder that has no parameter
   */
  static String toMessageFormat(String message, ToIntFunction<String> parameterIndex,
      boolean html, boolean unescapeHtmlEntities) {
    String template = message;
    if (html) {
      template = template.replace("<", "&lt;");
    }
    if (unescapeHtmlEntities) {
      template = template.replace("&lt;", "<").replace("&gt;", ">").replace("&apos;", "'")
          .replace("&quot;", "\"").replace("&amp;", "&");
    }
    StringBuilder pattern = new StringBuilder();
    for (JsMessage.Part part : TranslationBackend.parseMessageParts(template)) {
      if (part.isPlaceholder()) {
        String name = part.getJsPlaceholderName();
        int index = parameterIndex.applyAsInt(name);
        if (index < 0) {
          throw new GenerationException("placeholder {$" + name + "} has no matching parameter");
        }
        pattern.append('{').append(index).append('}');
      } else {
        pattern.append(quote(part.getString()));
      }
    }
    return pattern.toString();
  }

  /**
   * Literal text for MessageFormat: quotes doubled and, if there are braces, the whole run quoted.
   * Quoting each brace on its own breaks adjacent ones: {@code '{''}'} reads as {@code {'}}.
   */
  private static String quote(String text) {
    String doubled = text.replace("'", "''");
    return text.indexOf('{') < 0 && text.indexOf('}') < 0 ? doubled : "'" + doubled + "'";
  }
}
