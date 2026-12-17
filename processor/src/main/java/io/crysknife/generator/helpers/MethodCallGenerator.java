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

import java.util.Collections;
import java.util.List;

import javax.lang.model.element.ExecutableElement;
import javax.lang.model.type.TypeMirror;

import io.crysknife.generator.context.IOCContext;

/** The source of a call of a bean method on {@code instance}, as the target platform makes it. */
public class MethodCallGenerator {

  private final IOCContext iocContext;

  public MethodCallGenerator(IOCContext iocContext) {
    this.iocContext = iocContext;
  }

  public String generate(TypeMirror parent, ExecutableElement method) {
    return generate(parent, method, Collections.emptyList());
  }

  public String generate(TypeMirror parent, ExecutableElement method, List<String> args) {
    return iocContext.getGenerationContext().getPlatform().memberAccess(iocContext)
        .methodCallSource(parent, method, args);
  }
}
