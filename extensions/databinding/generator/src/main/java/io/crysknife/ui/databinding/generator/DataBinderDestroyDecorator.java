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
package io.crysknife.ui.databinding.generator;

import jakarta.inject.Inject;

import io.crysknife.definition.VariableDefinition;
import io.crysknife.generator.api.ClassMetaInfo;
import io.crysknife.generator.api.Generator;
import io.crysknife.generator.api.IOCGenerator;
import io.crysknife.generator.api.WiringElementType;
import io.crysknife.generator.context.IOCContext;
import io.crysknife.logger.TreeLogger;
import io.crysknife.util.TypeSource;

/**
 * Handles injected databinding fields: unbinds every injected {@code DataBinder} when the bean
 * that holds it is destroyed (binders listen to proxies shared by all binders of the same object,
 * so a binder left bound would keep listening, and stay reachable, after its owner is gone), and
 * checks the row type of every injected {@code ComponentList}.
 *
 * @author Dmitrii Tikhomirov
 */
@Generator(priority = 100, platforms = {"j2cl", "jre", "gwt2"})
public class DataBinderDestroyDecorator extends IOCGenerator<VariableDefinition> {

  private static final String DATA_BINDER = "io.crysknife.ui.databinding.api.DataBinder";

  public DataBinderDestroyDecorator(TreeLogger treeLogger, IOCContext iocContext) {
    super(treeLogger, iocContext);
  }

  @Override
  public void register() {
    iocContext.register(Inject.class, WiringElementType.FIELD_DECORATOR, this);
  }

  @Override
  public void generate(ClassMetaInfo classMetaInfo, VariableDefinition field) {
    if (!field.getVariableElement().getKind().isField()) {
      return;
    }
    String type = TypeSource.erasure(iocContext.getGenerationContext().getTypes(),
        field.getVariableElement().asType());
    if (ComponentListRows.COMPONENT_LIST.equals(type)) {
      ComponentListRows.validateRowType(iocContext.getGenerationContext().getTypes(),
          iocContext.getGenerationContext().getElements(), field.getVariableElement(),
          field.getEnclosingBeanDefinition().getQualifiedName());
    }
    if (DATA_BINDER.equals(type)) {
      String name = field.getVariableElement().getSimpleName().toString();
      classMetaInfo.addToOnDestroy(() -> "instance." + name + ".unbind();");
    }
  }
}
