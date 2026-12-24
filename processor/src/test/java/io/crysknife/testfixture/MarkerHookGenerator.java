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

import java.util.List;

import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.TypeElement;

import io.crysknife.definition.BeanDefinition;
import io.crysknife.generator.api.Generator;
import io.crysknife.generator.api.IOCGenerator;
import io.crysknife.generator.api.InvocationHook;
import io.crysknife.generator.context.IOCContext;
import io.crysknife.logger.TreeLogger;

/**
 * Test-only {@link InvocationHook} for the methods annotated {@code test.hook.Hooked}: it logs
 * before and after the call.
 */
@Generator
public class MarkerHookGenerator extends IOCGenerator<BeanDefinition> {

  public MarkerHookGenerator(TreeLogger treeLogger, IOCContext iocContext) {
    super(treeLogger, iocContext);
  }

  @Override
  public void register() {
    iocContext.addInvocationHook(new InvocationHook() {
      @Override
      public String name() {
        return "marker hook";
      }

      @Override
      public boolean appliesTo(TypeElement bean, ExecutableElement method) {
        for (AnnotationMirror annotation : method.getAnnotationMirrors()) {
          if (annotation.getAnnotationType().toString().equals("test.hook.Hooked")) {
            return true;
          }
        }
        return false;
      }

      @Override
      public String before(TypeElement bean, ExecutableElement method, List<String> arguments) {
        return "test.hook.Log.add(\"before \" + " + arguments.get(0) + ");";
      }

      @Override
      public String after(TypeElement bean, ExecutableElement method, List<String> arguments,
          String result) {
        return "test.hook.Log.add(\"after\");";
      }
    });
  }
}
