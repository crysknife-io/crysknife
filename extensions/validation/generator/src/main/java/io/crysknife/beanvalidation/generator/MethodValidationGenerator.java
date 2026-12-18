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

package io.crysknife.beanvalidation.generator;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.TypeElement;

import io.crysknife.definition.BeanDefinition;
import io.crysknife.generator.api.Generator;
import io.crysknife.generator.api.IOCGenerator;
import io.crysknife.generator.api.InvocationHook;
import io.crysknife.generator.context.IOCContext;
import io.crysknife.logger.TreeLogger;
import org.treblereel.gwt.jakarta.validation.processor.ExecutableValidation;
import org.treblereel.gwt.jakarta.validation.processor.MethodValidatorCalls;

/**
 * Validates the parameters and return values of bean methods: every method with a constraint or
 * {@code @Valid} on a parameter or its result (here or on the method it overrides) is called
 * through the bean's subclass, which runs the bean's generated {@code <Bean>ExecutableValidator}
 * before and after the call, after any interceptor. An invalid call throws a
 * {@code ConstraintViolationException}.
 */
@Generator(priority = 100002, platforms = {"j2cl", "jre", "gwt2"})
public class MethodValidationGenerator extends IOCGenerator<BeanDefinition> {

  private ExecutableValidation validation;

  public MethodValidationGenerator(TreeLogger treeLogger, IOCContext iocContext) {
    super(treeLogger, iocContext);
  }

  @Override
  public void register() {
    validation = new ExecutableValidation(
        iocContext.getGenerationContext().getProcessingEnvironment());
    iocContext.addInvocationHook(new Hook());
    // a context task runs once every factory, with its calls of the validators, is generated;
    // after() would not: it only runs for generators registered for an annotation
    iocContext.addTask(validation::writeValidators);
  }

  private final class Hook implements InvocationHook {

    /** Keyed by bean and method: an inherited method is validated per bean. */
    private final Map<List<Object>, Optional<MethodValidatorCalls>> calls = new HashMap<>();

    @Override
    public String name() {
      return "method validation";
    }

    @Override
    public boolean appliesTo(TypeElement bean, ExecutableElement method) {
      return validation.isValidated(bean, method);
    }

    @Override
    public String before(TypeElement bean, ExecutableElement method, List<String> arguments) {
      return orEmpty(callsOf(bean, method).map(c -> c.parametersCall("this", arguments)));
    }

    @Override
    public String after(TypeElement bean, ExecutableElement method, List<String> arguments,
        String result) {
      return orEmpty(callsOf(bean, method).map(c -> c.returnValueCall("this", result)));
    }

    /** One validator per method, recorded the first time its calls are asked for. */
    private Optional<MethodValidatorCalls> callsOf(TypeElement bean, ExecutableElement method) {
      return calls.computeIfAbsent(List.of(bean, method),
          key -> validation.validatorFor(bean, method));
    }

    private String orEmpty(Optional<String> statement) {
      return statement.orElse("");
    }
  }
}
