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
 * <li>{@code createScriptURL} accepts http(s) URLs of the page's own origin and URLs under one of
 * the entries of the {@code crysknife.trustedtype.script.url.allowlist} define (comma-separated
 * absolute URLs). A URL is under an entry if it has the entry's origin and its path is the entry's
 * path or below it.</li>
 * </ul>
 * The policy name is {@code crysknife}, or the value of the {@code crysknife.trustedtype.policy.name}
 * define.
 *
 * <p>
 * Pages that do not enforce Trusted Types need nothing: when the policy cannot be created (a
 * {@code trusted-types} directive that lists other names only), values are assigned as plain
 * strings, which the browser accepts unless {@code require-trusted-types-for 'script'} is set.
 * Under enforcement the directive must list the policy name, otherwise rendering a template throws
 * an {@link IllegalStateException} that says so.
 */
public final class SafeHtmlUtils {

  private static final String POLICY_NAME =
      System.getProperty("crysknife.trustedtype.policy.name", "crysknife");
  private static final String SCRIPT_URL_ALLOWLIST =
      System.getProperty("crysknife.trustedtype.script.url.allowlist", "");

  private static TrustedTypePolicy policy;
  private static boolean initialized;
  /** Why the policy could not be created, reported if the browser then rejects a plain value. */
  private static String policyError;

  /** The template HTML {@link #setTemplateInnerHTML(Element, String)} is blessing right now. */
  private static String pendingTemplate;

  private SafeHtmlUtils() {}

  /** The crysknife policy, or null without Trusted Types support or if the CSP rejected it. */
  private static TrustedTypePolicy policy() {
    if (!initialized) {
      initialized = true;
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
                    + input + "'; add its origin to crysknife.trustedtype.script.url.allowlist");
          }
          return input;
        });
        try {
          policy = factory.createPolicy(POLICY_NAME, opts);
        } catch (Throwable e) {
          // a trusted-types directive without this name, or another application on the page
          // already created a policy with it; fine as long as nothing is enforced
          policyError = "the Trusted Types policy '" + POLICY_NAME + "' could not be created ("
              + e.getMessage() + "). Either the Content-Security-Policy does not list it (add it: "
              + "trusted-types " + POLICY_NAME + "), or another application on the page has "
              + "already created a policy with this name (add 'allow-duplicates' to the "
              + "trusted-types directive, or give each application its own name with the "
              + "crysknife.trustedtype.policy.name define)";
        }
      }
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
      try {
        element.innerHTML = html;
      } catch (Throwable e) {
        throw new IllegalStateException("Unable to render a @Templated bean: "
            + (policyError != null ? policyError : e.getMessage()), e);
      }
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
   * http(s) URLs and URLs under an entry of the
   * {@code crysknife.trustedtype.script.url.allowlist} define are accepted; without enforcement
   * any URL is assigned.
   */
  public static void setScriptSrc(HTMLScriptElement element, String url) {
    TrustedTypePolicy policy = policy();
    if (policy != null && isAllowedScriptUrl(url)) {
      element.src = Js.uncheckedCast(policy.createScriptURL(url));
      return;
    }
    try {
      element.src = url;
    } catch (Throwable e) {
      throw new IllegalArgumentException("Trusted Types rejected the script URL '" + url + "': "
          + (policyError != null ? policyError
              : "add its origin to crysknife.trustedtype.script.url.allowlist"),
          e);
    }
  }

  static boolean isAllowedScriptUrl(String url) {
    URL parsed;
    try {
      parsed = new URL(url, DomGlobal.document.baseURI);
    } catch (Throwable e) {
      return false;
    }
    if (!SCRIPT_URL_ALLOWLIST.isEmpty()) {
      for (String entry : SCRIPT_URL_ALLOWLIST.split(",")) {
        if (matchesAllowlistEntry(parsed, entry.trim())) {
          return true;
        }
      }
    }
    boolean http = "http:".equals(parsed.protocol) || "https:".equals(parsed.protocol);
    return http && parsed.origin.equals(DomGlobal.location.origin);
  }

  /**
   * Whether {@code url} is under the allowlist entry: the same origin (scheme, host and port), and
   * a path that is the entry's path or below it. Both are compared as parsed URLs and the path by
   * whole segments, so {@code https://cdn.example.com} covers neither
   * {@code https://cdn.example.com.evil.example/} nor {@code https://cdn.example.com@evil.example/},
   * and {@code https://cdn.example.com/v1} does not cover {@code /v1-other/}.
   */
  private static boolean matchesAllowlistEntry(URL url, String entry) {
    if (entry.isEmpty()) {
      return false;
    }
    URL allowed;
    try {
      allowed = new URL(entry);
    } catch (Throwable e) {
      // not an absolute URL
      return false;
    }
    // "null" is the origin of data:, blob: and other schemes without one: never a match
    if ("null".equals(allowed.origin) || !allowed.origin.equals(url.origin)) {
      return false;
    }
    String allowedPath = allowed.pathname;
    String path = url.pathname;
    if (path.equals(allowedPath)) {
      return true;
    }
    return path.startsWith(allowedPath.endsWith("/") ? allowedPath : allowedPath + "/");
  }
}
