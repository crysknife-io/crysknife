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
package org.treblereel.databinding;

import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;

import elemental2.dom.HTMLDivElement;
import io.crysknife.client.IsElement;
import io.crysknife.ui.databinding.annotation.Bound;
import io.crysknife.ui.databinding.api.DataBinder;
import io.crysknife.ui.databinding.api.TakesValue;

/**
 * A row component of a {@code ComponentList<Person, PersonRow>}: binds its item with its own
 * binder and counts how many rows were destroyed.
 */
@Dependent
public class PersonRow implements TakesValue<Person>, IsElement<HTMLDivElement> {

  public static int destroyed;

  @Inject
  public DataBinder<Person> binder;

  @Bound
  public TextComponent first = new TextComponent();

  private final HTMLDivElement root = new HTMLDivElement();

  @Override
  public Person getValue() {
    return binder.getModel();
  }

  @Override
  public void setValue(Person value) {
    binder.setModel(value);
  }

  @Override
  public HTMLDivElement getElement() {
    return root;
  }

  @PreDestroy
  void onDestroy() {
    destroyed++;
  }
}
