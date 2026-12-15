/*
 * Copyright © 2026 Treblereel
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not
 * use this file except in compliance with the License. You may obtain a copy
 * of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
 * WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the
 * License for the specific language governing permissions and limitations under
 * the License.
 */
package io.crysknife.tests.gwt2.websocket.client;

import elemental2.dom.DomGlobal;
import elemental2.dom.HTMLDivElement;

/** Writes a scenario result into the page, as a div the Selenium tests read by id. */
final class Report {

    private Report() {}

    static void write(String id, String text) {
        HTMLDivElement div = (HTMLDivElement) DomGlobal.document.getElementById(id);
        if (div == null) {
            div = (HTMLDivElement) DomGlobal.document.createElement("div");
            div.id = id;
            DomGlobal.document.body.appendChild(div);
        }
        div.textContent = text;
    }
}
