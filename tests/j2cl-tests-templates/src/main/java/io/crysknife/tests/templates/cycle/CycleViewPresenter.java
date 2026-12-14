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
package io.crysknife.tests.templates.cycle;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import io.crysknife.annotation.CircularDependency;
import io.crysknife.client.BeanManager;

@ApplicationScoped
@CircularDependency
public class CycleViewPresenter {

  private final CycleView view;

  private int saves;

  @Inject
  BeanManager beanManager;

  String note;

  @Inject
  public CycleViewPresenter(CycleView view) {
    this.view = view;
  }

  public CycleView view() {
    return view;
  }

  public String note() {
    return note;
  }

  public boolean fieldInjected() {
    return beanManager != null;
  }

  public String save() {
    return "saved " + (++saves);
  }
}
