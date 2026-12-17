/*
 * Copyright © 2025 Treblereel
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
package io.crysknife.demo.client.databinding;

import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import elemental2.dom.HTMLDivElement;
import elemental2.dom.HTMLElement;
import io.crysknife.client.IsElement;
import io.crysknife.ui.databinding.annotation.Bound;
import io.crysknife.ui.databinding.api.DataBinder;
import io.crysknife.ui.templates.client.annotation.DataField;
import io.crysknife.ui.templates.client.annotation.Templated;

/**
 * A read-only card with its own DataBinder. Shown with the page's model, it shares that model's
 * proxy, so it follows every change made through the page's binder, and the other way round.
 */
@Dependent
@Templated("contactcard.html")
public class ContactCard implements IsElement<HTMLDivElement> {

  @Inject
  @DataField
  HTMLDivElement root;

  @Inject
  DataBinder<Contact> binder;

  @Inject
  @DataField
  @Named("span")
  @Bound(property = "name")
  HTMLElement cardName;

  @Inject
  @DataField
  @Named("span")
  @Bound(property = "email")
  HTMLElement cardEmail;

  @Inject
  @DataField
  @Named("span")
  @Bound(property = "level")
  HTMLElement cardLevel;

  @Inject
  @DataField
  @Named("span")
  @Bound(property = "address.city")
  HTMLElement cardCity;

  /** Binds the card to {@code contact}; given the page's model, both binders share its proxy. */
  public void show(Contact contact) {
    binder.setModel(contact);
  }

  @Override
  public HTMLDivElement getElement() {
    return root;
  }
}
