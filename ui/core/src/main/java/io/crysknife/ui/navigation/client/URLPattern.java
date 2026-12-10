/*
 * Copyright (C) 2015 Red Hat, Inc. and/or its affiliates.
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

package io.crysknife.ui.navigation.client;

import java.util.Iterator;
import java.util.List;
import java.util.Map.Entry;

import elemental2.core.Global;
import elemental2.core.JsRegExp;
import elemental2.core.RegExpResult;
import io.crysknife.client.internal.collections.ImmutableMultimap;

/**
 * Used to extract page state values from the URL path. This class generates a URL where the page
 * state values are appropriately encoded for parsing. Thus the URL must be appropriately decoded.
 * See @see URLPattern#decodeParsingCharacters() below.
 *
 * @author Max Barkley <mbarkley@redhat.com>
 * @author Divya Dadlani <ddadlani@redhat.com>
 *
 */

public class URLPattern {
  private final List<String> paramList;

  private final JsRegExp regex;
  private final String urlTemplate;

  /**
   * A regular expression that checks for parameters declared in a URL template. For example, in the
   * URL {@code}/pageName/{id}/info{@code}, paramRegex would match 'id'.
   */
  static final String paramRegex = "\\{([^}]+)\\}";

  /**
   * A regular expression that we use to match a path parameter value. Since the value can contain
   * any characters, this regex matches everything. Any characters that we use for parsing will
   * later be encoded.
   */
  public static final String urlSafe = "([^/]+)";

  public URLPattern(JsRegExp regex, List<String> paramList, String urlTemplate) {
    this.regex = regex;
    this.paramList = paramList;
    this.urlTemplate = urlTemplate;
  }

  /**
   * @return A list of path parameter key names. Never null.
   */
  public List<String> getParamList() {
    return paramList;
  }

  /**
   * @return The regular expression used to match URLs.
   */
  public JsRegExp getRegex() {
    return regex;
  }

  /**
   * @param url This URL path should not contain the application context and should not contain a
   *        leading slash.
   *
   * @return True if this pattern matches the given URL path
   */
  public boolean matches(String url) {
    return regex.test(url);
  }

  /**
   * Uses the state map to construct the encoded URL for this pattern. Values in state that are not
   * predefined path parameters (see {@link #getParamList()}) will be appended as key-value pairs.
   * Note that this method only encodes the URL in a format that can be parsed by
   * {@see URLPatternMatcher#parseURL() parseURL()}.
   *
   * @param state
   *
   * @throws IllegalStateException If a path parameter is missing from the given state map.
   *
   * @return The constructed URL path without the application context.
   */
  public String printURL(ImmutableMultimap<String, String> state) {
    JsRegExp nativeRegExp = new JsRegExp(paramRegex, "g");

    // RegExp re = RegExp.compile(paramRegex, "g");
    String url = this.urlTemplate;

    // MatchResult mr;
    RegExpResult nativemr;

    while ((nativemr = nativeRegExp.exec(this.urlTemplate)) != null) {
      String toReplace = nativemr.getAt(0);
      String key = nativemr.getAt(1);
      if (toReplace.contains(key)) {
        // Encode all the characters we use to parse URLs.
        String encodedValue = URLPattern.encodeParsingCharacters(state.get(key).iterator().next());
        url = url.replace(toReplace, encodedValue);
      } else {
        throw new IllegalStateException(
            "Path parameter list did not contain required parameter " + nativemr.getAt(1));
      }
    }


    if (state.keySet().size() == paramList.size()) {
      return url;
    }

    StringBuilder urlBuilder = new StringBuilder(url);
    urlBuilder.append('?');

    Iterator<Entry<String, String>> itr = state.entries().iterator();

    boolean first = true;
    while (itr.hasNext()) {
      Entry<String, String> pageStateField = itr.next();
      if (!paramList.contains(pageStateField.getKey())) {
        if (!first) {
          urlBuilder.append('&');
        }
        first = false;
        urlBuilder.append(URLPattern.encodeParsingCharacters(pageStateField.getKey()));
        urlBuilder.append('=');
        urlBuilder.append(URLPattern.encodeParsingCharacters(pageStateField.getValue()));
      }
    }
    return urlBuilder.toString();
  }

  @Override
  public String toString() {
    return urlTemplate;
  }

  /**
   * Percent-encodes a state key or value the way {@code encodeURIComponent} does: the characters
   * used for parsing ("?", "/", "&amp;", "=", "%") as well as spaces and non-ASCII characters. The
   * browser keeps such a hash as it is, so the URL read back on {@code hashchange} is the one that
   * was written.
   *
   * @param plainValue The string that may contain any characters.
   *
   * @return The encoded value.
   */
  static String encodeParsingCharacters(String plainValue) {
    return Global.encodeURIComponent(plainValue);
  }

  /**
   * This method is the converse of {@link URLPattern#encodeParsingCharacters}. It also decodes a
   * URL typed by the user, which the browser percent-encodes. A malformed escape sequence is kept
   * as it is.
   *
   * @param escapedValue The percent-encoded string.
   *
   * @return The decoded string.
   */
  static String decodeParsingCharacters(String escapedValue) {
    try {
      return Global.decodeURIComponent(escapedValue);
    } catch (Throwable e) {
      return escapedValue;
    }
  }
}
