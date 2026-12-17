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

import java.util.Collections;
import java.util.List;

public class Element {

  private final String name;
  private final String getter;
  private final String setter;
  private final String element;

  private final boolean elementoIsElement;
  private final boolean isElement;
  private final boolean useBean;
  private final List<String> roles;

  /**
   * @param getter the source reading the field on {@code instance}
   * @param setter the source writing its template element into the field on {@code instance}
   */
  public Element(String name, String getter, String setter, String element,
      boolean elementoIsElement, boolean isElement, boolean useBean, List<String> roles) {
    this.name = name;
    this.getter = getter;
    this.setter = setter;
    this.element = element;
    this.elementoIsElement = elementoIsElement;
    this.isElement = isElement;
    this.useBean = useBean;
    this.roles = roles != null ? roles : Collections.emptyList();
  }

  public String getName() {
    return name;
  }

  public String getGetter() {
    return getter;
  }

  public String getSetter() {
    return setter;
  }

  public String getElement() {
    return element;
  }

  public boolean isElementoIsElement() {
    return elementoIsElement;
  }

  public boolean isIsElement() {
    return isElement;
  }

  public boolean isUseBean() {
    return useBean;
  }

  public List<String> getRoles() {
    return roles;
  }
}
