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

package io.crysknife.tests.templates.events;

import jakarta.annotation.PostConstruct;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;

import elemental2.dom.HTMLDivElement;
import io.crysknife.client.BeanManager;
import io.crysknife.client.IsElement;
import io.crysknife.ui.navigation.client.annotation.Page;
import io.crysknife.ui.templates.client.annotation.DataField;
import io.crysknife.ui.templates.client.annotation.Templated;

/** Creates two equal() components, destroys the first, keeps the second. */
@Singleton
@Page(path = "EqualHandlers")
@Templated
public class EqualHandlersPage implements IsElement<HTMLDivElement> {

  @Inject
  @DataField
  HTMLDivElement root;

  @Inject
  BeanManager beanManager;

  @PostConstruct
  void init() {
    EqualComponent first = beanManager.lookupBean(EqualComponent.class).getInstance();
    first.name = "first";
    first.btn.id = "equal-first";
    EqualComponent second = beanManager.lookupBean(EqualComponent.class).getInstance();
    second.name = "second";
    second.btn.id = "equal-second";
    root.appendChild(first.getElement());
    root.appendChild(second.getElement());
    beanManager.destroyBean(first);
  }

  @Override
  public HTMLDivElement getElement() {
    return root;
  }
}
