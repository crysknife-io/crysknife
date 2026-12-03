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

package io.crysknife.tests.templates.roots;

import jakarta.enterprise.context.Dependent;

import elemental2.dom.HTMLSelectElement;
import io.crysknife.client.IsElement;
import io.crysknife.ui.templates.client.annotation.Templated;

/** No getElement(): parsing the options inside a {@code <div>} drops the option tags. */
@Dependent
@Templated
public class SelectRootComponent implements IsElement<HTMLSelectElement> {
}
