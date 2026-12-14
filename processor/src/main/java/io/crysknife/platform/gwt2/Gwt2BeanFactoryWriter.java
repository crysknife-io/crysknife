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
package io.crysknife.platform.gwt2;

import java.util.Map;

import io.crysknife.definition.BeanDefinition;
import io.crysknife.generator.api.ClassMetaInfo;
import io.crysknife.generator.context.IOCContext;
import io.crysknife.platform.AbstractBeanFactoryWriter;

/** Adds the lazy field traps of GWT2. */
public class Gwt2BeanFactoryWriter extends AbstractBeanFactoryWriter {

  private final Gwt2LazyFields lazyFields;

  Gwt2BeanFactoryWriter(IOCContext iocContext, Gwt2LazyFields lazyFields) {
    super(iocContext);
    this.lazyFields = lazyFields;
  }

  @Override
  protected void platformData(BeanDefinition beanDefinition, ClassMetaInfo classMetaInfo,
      Map<String, Object> root) {
    root.put("fieldInterceptors", lazyFields.fieldInterceptors(beanDefinition));
  }
}
