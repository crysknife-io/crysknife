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
package io.crysknife.generator.helpers;

import javax.lang.model.element.VariableElement;

import io.crysknife.generator.context.IOCContext;

/**
 * The source of a read or write of a bean field on {@code instance}, as the target platform makes
 * it: on J2CL and the JRE through {@code Js.asPropertyMap} (the caller imports {@code Js} and
 * {@code io.crysknife.client.Reflect}), on GWT2 through JSNI accessors.
 */
public class FieldAccessGenerator {

  private final IOCContext iocContext;

  public FieldAccessGenerator(IOCContext iocContext) {
    this.iocContext = iocContext;
  }

  public String get(VariableElement field, String instance) {
    return iocContext.getGenerationContext().getPlatform().memberAccess(iocContext)
        .fieldGetSource(field, instance);
  }

  public String set(VariableElement field, String instance, String value) {
    return iocContext.getGenerationContext().getPlatform().memberAccess(iocContext)
        .fieldSetSource(field, instance, value);
  }
}
