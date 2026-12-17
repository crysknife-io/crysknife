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

import elemental2.dom.HTMLElement;
import elemental2.dom.HTMLInputElement;
import io.crysknife.client.IsElement;
import io.crysknife.ui.databinding.annotation.Bound;
import io.crysknife.ui.databinding.api.DataBinder;
import io.crysknife.ui.databinding.api.TakesValue;
import io.crysknife.ui.templates.client.annotation.DataField;
import io.crysknife.ui.templates.client.annotation.Templated;

/**
 * One row of the friends list: a templated component that binds its friend with its own binder.
 */
@Dependent
@Templated("friendrow.html")
public class FriendRow implements TakesValue<Friend>, IsElement<HTMLElement> {

  @Inject
  @DataField
  @Named("li")
  HTMLElement root;

  @Inject
  DataBinder<Friend> binder;

  @Inject
  @DataField
  @Bound(property = "name")
  HTMLInputElement nameInput;

  @Inject
  @DataField
  @Bound(property = "email")
  HTMLInputElement emailInput;

  @Override
  public Friend getValue() {
    return binder.getModel();
  }

  @Override
  public void setValue(Friend friend) {
    binder.setModel(friend);
  }

  @Override
  public HTMLElement getElement() {
    return root;
  }
}
