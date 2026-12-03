/*
 * Copyright © 2023 Treblereel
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

package io.crysknife.ui.common.client;

import elemental2.dom.DomGlobal;
import elemental2.dom.Element;
import elemental2.dom.HTMLScriptElement;
import elemental2.dom.TrustedTypePolicy;
import elemental2.dom.TrustedTypePolicyFactory;
import elemental2.dom.TrustedTypePolicyOptions;
import elemental2.dom.URL;
import jsinterop.base.Js;

/**
 * Owner of the crysknife Trusted Types policy.
 *
 * <p>
 * The policy is not a pass-through:
 * <ul>
 * <li>{@code createHTML} accepts only the HTML of a {@code @Templated} bean while
 * {@link CompiledTemplate#compile(String)} parses it. Any other string is rejected.</li>
 * <li>{@code createScript} is not defined, so the policy never blesses script text.</li>
 * <li>{@code createScriptURL} accepts http(s) URLs of the page's own origin and URLs starting with
 * one of the prefixes in the {@code crysknife.trustedtype.script.url.allowlist} define
 * (comma-separated).</li>
 * </ul>
 * The policy name is {@code crysknife}, or the value of the {@code crysknife.trustedtype.policy.name}
 * define. A page that restricts policies with the {@code trusted-types} CSP directive must list it.
 */
public final class SafeHtmlUtils {

  private static final String POLICY_NAME =
      System.getProperty("crysknife.trustedtype.policy.name", "crysknife");
  private static final String SCRIPT_URL_ALLOWLIST =
      System.getProperty("crysknife.trustedtype.script.url.allowlist", "");

  private static TrustedTypePolicy policy;
  private static boolean initialized;
  private static String policyError;

  /** The template HTML {@link #createTemplateHtml(String)} is blessing right now. */
  private static String pendingTemplate;

  private SafeHtmlUtils() {}

  private static TrustedTypePolicy policy() {
    if (policyError != null) {
      throw new IllegalStateException(policyError);
    }
    if (!initialized) {
      Object maybeTrustedTypes = Js.asPropertyMap(DomGlobal.window).get("trustedTypes");
      if (maybeTrustedTypes != null) {
        TrustedTypePolicyFactory factory = Js.uncheckedCast(maybeTrustedTypes);
        TrustedTypePolicyOptions opts = TrustedTypePolicyOptions.create();
        opts.setCreateHTML((input, args) -> {
          if (pendingTemplate == null || !pendingTemplate.equals(input)) {
            throw new IllegalArgumentException("Trusted Types policy '" + POLICY_NAME
                + "' accepts only the HTML of @Templated beans");
          }
          return input;
        });
        opts.setCreateScriptURL((input, args) -> {
          if (!isAllowedScriptUrl(input)) {
            throw new IllegalArgumentException(
                "Trusted Types policy '" + POLICY_NAME + "' does not allow the script URL '"
                    + input + "'; add its prefix to crysknife.trustedtype.script.url.allowlist");
          }
          return input;
        });
        try {
          policy = factory.createPolicy(POLICY_NAME, opts);
        } catch (Throwable e) {
          policyError = "Unable to create the Trusted Types policy '" + POLICY_NAME
              + "'; the Content-Security-Policy 'trusted-types' directive must list it: "
              + e.getMessage();
          throw new IllegalStateException(policyError, e);
        }
      }
      initialized = true;
    }
    return policy;
  }

  /**
   * Sets the HTML of a {@code <template>} element. Package-private: the only caller is
   * {@link CompiledTemplate}, which receives the template HTML from generated factories.
   */
  static void setTemplateInnerHTML(Element element, String html) {
    TrustedTypePolicy policy = policy();
    if (policy == null) {
      element.innerHTML = html;
      return;
    }
    pendingTemplate = html;
    try {
      element.innerHTML = Js.uncheckedCast(policy.createHTML(html));
    } finally {
      pendingTemplate = null;
    }
  }

  /**
   * Sets the {@code src} of a script element. Under Trusted Types enforcement only same-origin
   * http(s) URLs and URLs that start with a prefix listed in the
   * {@code crysknife.trustedtype.script.url.allowlist} define are accepted.
   */
  public static void setScriptSrc(HTMLScriptElement element, String url) {
    try {
      // without Trusted Types enforcement the plain assignment succeeds and the policy is not used
      element.src = url;
      return;
    } catch (Throwable e) {
      // enforced: the URL has to pass the policy
    }
    TrustedTypePolicy policy = policy();
    if (policy == null) {
      throw new IllegalStateException("Script URL '" + url + "' was rejected");
    }
    element.src = Js.uncheckedCast(policy.createScriptURL(url));
  }

  static boolean isAllowedScriptUrl(String url) {
    URL parsed;
    try {
      parsed = new URL(url, DomGlobal.document.baseURI);
    } catch (Throwable e) {
      return false;
    }
    String href = parsed.href;
    if (!SCRIPT_URL_ALLOWLIST.isEmpty()) {
      for (String prefix : SCRIPT_URL_ALLOWLIST.split(",")) {
        String trimmed = prefix.trim();
        if (!trimmed.isEmpty() && href.startsWith(trimmed)) {
          return true;
        }
      }
    }
    boolean http = "http:".equals(parsed.protocol) || "https:".equals(parsed.protocol);
    return http && parsed.origin.equals(DomGlobal.location.origin);
  }
}
