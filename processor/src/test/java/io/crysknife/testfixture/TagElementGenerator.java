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
package io.crysknife.testfixture;

import jakarta.inject.Inject;

import io.crysknife.definition.BeanDefinition;
import io.crysknife.definition.InjectableVariableDefinition;
import io.crysknife.generator.api.Generator;
import io.crysknife.generator.api.IOCGenerator;
import io.crysknife.generator.api.WiringElementType;
import io.crysknife.generator.context.IOCContext;
import io.crysknife.logger.TreeLogger;

/**
 * Test-only built-in type generator for {@link TagElement}.
 */
@Generator
public class TagElementGenerator extends IOCGenerator<BeanDefinition> {

  public TagElementGenerator(TreeLogger treeLogger, IOCContext iocContext) {
    super(treeLogger, iocContext);
  }

  @Override
  public void register() {
    iocContext.register(Inject.class, TagElement.class, WiringElementType.FIELD_TYPE, this);
    iocContext.getBuildIn().add(TagElement.class.getCanonicalName());
  }

  @Override
  public String generateBeanLookupCall(InjectableVariableDefinition fieldPoint) {
    return "new " + TagElement.class.getCanonicalName() + "()";
  }
}
