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
package io.crysknife.platform;

import java.util.List;

import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.TypeMirror;

import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.stmt.Statement;
import io.crysknife.generator.context.IOCContext;
import io.crysknife.util.GenerationUtils;

/**
 * How generated code reaches the members of a bean that is held in the variable {@code instance}:
 * the private ones and those its factory cannot see are reached differently on each platform.
 */
public abstract class MemberAccess {

  protected final IOCContext iocContext;
  protected final GenerationUtils generationUtils;

  protected MemberAccess(IOCContext iocContext) {
    this.iocContext = iocContext;
    this.generationUtils = new GenerationUtils(iocContext);
  }

  /** A statement that calls {@code method} of {@code instance}, declared in {@code parent}. */
  public abstract Statement methodCall(TypeMirror parent, ExecutableElement method,
      Expression... args);

  /** The source of a statement that calls {@code method} of {@code instance}. */
  public abstract String methodCallSource(TypeMirror parent, ExecutableElement method,
      List<String> args);

  /** The source of an expression that reads {@code field} of the bean held in {@code instance}. */
  public abstract String fieldGetSource(VariableElement field, String instance);

  /**
   * The source of an expression that writes {@code value} into {@code field} of the bean held in
   * {@code instance}.
   */
  public abstract String fieldSetSource(VariableElement field, String instance, String value);
}
