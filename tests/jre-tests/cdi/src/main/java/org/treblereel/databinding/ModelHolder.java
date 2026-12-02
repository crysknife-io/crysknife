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

import jakarta.enterprise.context.Dependent;

import io.crysknife.ui.databinding.annotation.Bindable;

@Bindable
@Dependent
public class ModelHolder {

  private NestedModels.Inner inner;
  private EmptyModel empty;

  public NestedModels.Inner getInner() {
    return inner;
  }

  public void setInner(NestedModels.Inner inner) {
    this.inner = inner;
  }

  public EmptyModel getEmpty() {
    return empty;
  }

  public void setEmpty(EmptyModel empty) {
    this.empty = empty;
  }
}
