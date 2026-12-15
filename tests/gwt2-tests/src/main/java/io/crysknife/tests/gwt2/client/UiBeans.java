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

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import elemental2.dom.HTMLDivElement;
import elemental2.dom.HTMLElement;
import elemental2.dom.MutationRecord;
import io.crysknife.client.IsElement;
import io.crysknife.tests.gwt2.client.Beans.Counted;
import io.crysknife.ui.mutationobserver.client.OnAttach;

/** Beans of the UI runtime scenarios: elemental2 injection, attach observers, IsElement roots. */
public class UiBeans {

  @Dependent
  public static class ElementHolder {
    @Inject
    HTMLDivElement div;

    @Inject
    @Named("section")
    HTMLElement section;
  }

  @ApplicationScoped
  public static class Observed {
    @Inject
    HTMLDivElement root;

    /** Arrives after the synchronous scenarios: writes its own result. */
    @OnAttach("root")
    void attached(MutationRecord record) {
      App.report("mutationObserverOnAttach", record != null ? "PASS" : "FAIL: no record");
    }
  }

  @Dependent
  public static class Rooted implements IsElement<HTMLDivElement> {
  }

  /** Has a lazily injected field, so on GWT2 it is reached through a JS Proxy. */
  @Dependent
  public static class ProxiedRooted implements IsElement<HTMLDivElement> {
    @Inject
    private Counted counted;
  }
}
