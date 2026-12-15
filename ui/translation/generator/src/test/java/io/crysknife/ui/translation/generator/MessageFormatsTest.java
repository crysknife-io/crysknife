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

import java.text.MessageFormat;
import java.util.function.ToIntFunction;

import io.crysknife.exception.GenerationException;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/** {@code goog.getMsg} messages ({@code {$name}}) turned into GWT MessageFormat ({@code {0}}). */
public class MessageFormatsTest {

  private static final ToIntFunction<String> AB =
      name -> name.equals("a") ? 0 : name.equals("b") ? 1 : -1;

  private static String convert(String message) {
    return MessageFormats.toMessageFormat(message, AB, false, false);
  }

  @Test
  public void plainPlaceholder() {
    assertEquals("Hello {0}", convert("Hello {$a}"));
  }

  @Test
  public void reorderedAndRepeated() {
    assertEquals("{1} / {0} / {1}", convert("{$b} / {$a} / {$b}"));
  }

  /** What GWT prints for a pattern (its MessageFormat quoting is java.text.MessageFormat's). */
  private static String format(String pattern, Object... args) {
    return new MessageFormat(pattern).format(args);
  }

  @Test
  public void quotesAndBraces() {
    assertEquals("It's x {braces}", format(convert("It's {$a} {braces}"), "x"));
  }

  @Test
  public void adjacentBraces() {
    assertEquals("{}", format(convert("{}")));
    assertEquals("{{x}}", format(convert("{{x}}")));
    assertEquals("a}{b", format(convert("a}{b")));
    assertEquals("'{}'", format(convert("'{}'")));
    assertEquals("'' x ''", format(convert("'' {$a} ''"), "x"));
  }

  @Test
  public void htmlEscapesLessThanInTemplateOnly() {
    assertEquals("&lt;b>{0}&lt;/b>",
        MessageFormats.toMessageFormat("<b>{$a}</b>", AB, true, false));
  }

  @Test
  public void unescapesEntitiesInTemplateOnly() {
    assertEquals("<b>{0}</b> &",
        MessageFormats.toMessageFormat("&lt;b&gt;{$a}&lt;/b&gt; &amp;", AB, false, true));
  }

  @Test
  public void unknownPlaceholderThrows() {
    try {
      convert("{$zzz}");
      fail("expected a GenerationException");
    } catch (GenerationException e) {
      assertTrue(e.getMessage(), e.getMessage().contains("{$zzz}"));
    }
  }
}
