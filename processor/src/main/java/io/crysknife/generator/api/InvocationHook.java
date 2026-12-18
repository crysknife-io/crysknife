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
package io.crysknife.generator.api;

import java.util.List;

import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.TypeElement;

/**
 * Code a generator puts around a business method of a bean: the method is overridden in the
 * generated subclass of the bean, which runs {@link #before} and {@link #after} around the call of
 * the bean's method. With interceptors, the hooks run in the last step of the chain, on the
 * arguments the interceptors passed on. Register it with
 * {@code IOCContext.addInvocationHook} from {@link IOCGenerator#register()}.
 */
public interface InvocationHook {

  /** Shown in compiler messages, e.g. "method validation". */
  String name();

  /** Whether the hook runs around {@code method}, a business method of {@code bean}. */
  boolean appliesTo(TypeElement bean, ExecutableElement method);

  /**
   * Statements run before the method; {@code this} is the bean. {@code ""} for none.
   *
   * @param arguments the expressions of the arguments of the call
   */
  String before(TypeElement bean, ExecutableElement method, List<String> arguments);

  /**
   * Statements run after the method returned. {@code ""} for none.
   *
   * @param arguments the expressions of the arguments of the call
   * @param result the variable holding the result, null for a void method
   */
  String after(TypeElement bean, ExecutableElement method, List<String> arguments, String result);
}
