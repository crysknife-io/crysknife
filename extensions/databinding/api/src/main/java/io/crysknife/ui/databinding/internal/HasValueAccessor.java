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
package io.crysknife.ui.databinding.internal;

import elemental2.dom.EventListener;
import elemental2.dom.HTMLElement;
import io.crysknife.ui.databinding.api.HasValue;

/**
 * Adapts a {@link HasValue} component to {@link ElementAccessor}, so that it is bound like a DOM
 * element. One instance serves one binding: it ignores the element argument and remembers the
 * component's listener registration.
 *
 * @author Dmitrii Tikhomirov
 */
public final class HasValueAccessor implements ElementAccessor {

  private final HasValue<Object> component;
  private HasValue.Registration registration;

  @SuppressWarnings("unchecked")
  public HasValueAccessor(HasValue<?> component) {
    this.component = (HasValue<Object>) component;
  }

  @Override
  public Object getValue(HTMLElement element) {
    return component.getValue();
  }

  @Override
  public void setValue(HTMLElement element, Object value) {
    component.setValue(value);
  }

  @Override
  public String getChangeEventType() {
    return null;
  }

  @Override
  public boolean readsUserInput() {
    return true;
  }

  @Override
  public void addChangeListener(HTMLElement element, EventListener listener) {
    removeChangeListener(element, listener);
    registration = component.addValueChangeListener(value -> listener.handleEvent(null));
  }

  @Override
  public void removeChangeListener(HTMLElement element, EventListener listener) {
    if (registration != null) {
      registration.remove();
      registration = null;
    }
  }
}
