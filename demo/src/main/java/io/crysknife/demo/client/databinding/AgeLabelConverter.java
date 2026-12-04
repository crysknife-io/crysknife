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

import io.crysknife.ui.databinding.api.Converter;

/**
 * Shows the age as a sentence in a read-only label.
 */
public class AgeLabelConverter implements Converter<Integer, String> {

  @Override
  public Integer toModelValue(String widgetValue) {
    throw new UnsupportedOperationException("read-only label");
  }

  @Override
  public String toWidgetValue(Integer modelValue) {
    return modelValue == null || modelValue == 0 ? "age not set" : modelValue + " years old";
  }
}
