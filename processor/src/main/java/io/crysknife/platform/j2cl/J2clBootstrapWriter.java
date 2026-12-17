/*
 * Copyright © 2020 Treblereel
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
package io.crysknife.platform.j2cl;

import java.util.Map;

import io.crysknife.definition.BeanDefinition;
import io.crysknife.generator.api.ClassMetaInfo;
import io.crysknife.generator.context.IOCContext;
import io.crysknife.platform.AbstractBootstrapWriter;

/** A J2CL bootstrap wraps the application in a JS {@code Proxy} for lazy field injection. */
public class J2clBootstrapWriter extends AbstractBootstrapWriter {

  private final J2clLazyFields lazyFields;

  public J2clBootstrapWriter(IOCContext iocContext) {
    super(iocContext);
    this.lazyFields = new J2clLazyFields(iocContext);
  }

  @Override
  protected void platformData(BeanDefinition beanDefinition, ClassMetaInfo classMetaInfo,
      Map<String, Object> root) {
    root.put("fieldInterceptors", lazyFields.fieldInterceptors(beanDefinition));
  }
}
