/*
 * Copyright © 2023 Treblereel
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

package io.crysknife.ui.templates.generator.dto;

public class Event {

  private final String[] eventTypes;
  private final String getter;
  private final String clazz;
  private final String call;
  private final boolean isElement;
  private final boolean elementoIsElement;
  private final boolean rootBound;

  /** @param getter the source reading the data field on {@code instance}, null if root-bound */
  public Event(String[] eventTypes, String getter, String clazz, String call,
      boolean isElement, boolean elementoIsElement, boolean rootBound) {
    this.eventTypes = eventTypes;
    this.getter = getter;
    this.clazz = clazz;
    this.call = call;
    this.isElement = isElement;
    this.elementoIsElement = elementoIsElement;
    this.rootBound = rootBound;
  }

  public String getGetter() {
    return getter;
  }

  public String getClazz() {
    return clazz;
  }

  public String getCall() {
    return call;
  }

  public String[] getEventTypes() {
    return eventTypes;
  }

  public boolean isIsElement() {
    return isElement;
  }

  public boolean isElementoIsElement() {
    return elementoIsElement;
  }

  public boolean isRootBound() {
    return rootBound;
  }
}
