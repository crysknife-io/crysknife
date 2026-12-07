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

/**
 * Generated proxy edge cases: an inherited generic property, getter and setter of different (boxed)
 * types, setter overloads and model methods that take another instance.
 */
@Bindable
@Dependent
public class Ticket extends Entity<Long> {

  private String title;
  private int count;

  public String getTitle() {
    return title;
  }

  public void setTitle(String title) {
    this.title = title;
  }

  /** An overload of the property setter: a model method, not the property's setter. */
  public void setTitle(int number) {
    this.title = "#" + number;
  }

  public int getCount() {
    return count;
  }

  public void setCount(Integer count) {
    this.count = count == null ? 0 : count;
  }

  /** Writes this ticket's title into another ticket. */
  public void copyTo(Ticket target) {
    target.title = title;
  }

  /** Reads another ticket's private state. */
  public void copyFrom(Ticket other) {
    this.title = other.title;
  }
}
