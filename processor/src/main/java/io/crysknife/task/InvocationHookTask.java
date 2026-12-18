/*
 * Copyright © 2021 Treblereel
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
package io.crysknife.task;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import jakarta.interceptor.Interceptor;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.TypeElement;
import javax.lang.model.type.TypeMirror;
import javax.tools.Diagnostic;

import com.google.auto.common.MoreTypes;
import io.crysknife.definition.BeanDefinition;
import io.crysknife.definition.ProducesBeanDefinition;
import io.crysknife.generator.api.InvocationHook;
import io.crysknife.generator.context.IOCContext;
import io.crysknife.logger.TreeLogger;

/**
 * Finds the business methods each {@link InvocationHook} applies to. The generated subclass of
 * the bean runs the hooks around them, as it runs interceptors.
 */
public class InvocationHookTask implements Task {

  private final IOCContext iocContext;
  private final TreeLogger logger;
  private final BusinessMethods businessMethods;

  public InvocationHookTask(IOCContext iocContext, TreeLogger logger) {
    this.iocContext = iocContext;
    this.logger = logger;
    this.businessMethods = new BusinessMethods(iocContext);
  }

  @Override
  public void execute() {
    List<InvocationHook> hooks = iocContext.getInvocationHooks();
    if (hooks.isEmpty()) {
      return;
    }
    for (Map.Entry<TypeMirror, BeanDefinition> entry : iocContext.getBeans().entrySet()) {
      TypeElement type = MoreTypes.asTypeElement(entry.getKey());
      if (type.getKind() != ElementKind.CLASS || type.getAnnotation(Interceptor.class) != null
          || type.getModifiers().contains(Modifier.ABSTRACT)) {
        continue;
      }
      resolve(type, entry.getValue(), hooks);
    }
  }

  private void resolve(TypeElement type, BeanDefinition bean, List<InvocationHook> hooks) {
    Set<InvocationHook> notApplied = new HashSet<>();
    for (ExecutableElement method : businessMethods.of(type)) {
      List<InvocationHook> applying = hooks.stream()
          .filter(hook -> hook.appliesTo(type, method)).collect(Collectors.toList());
      if (applying.isEmpty()) {
        continue;
      }
      // the factory of a produced bean does not create it: there is no subclass to run hooks
      if (bean instanceof ProducesBeanDefinition) {
        notApplied.addAll(applying);
        continue;
      }
      if (!businessMethods.isInterceptable(method, type)) {
        checkNotHooked(type, method, applying.get(0));
        continue;
      }
      bean.getInvocationHooks().put(method, applying);
    }
    for (InvocationHook hook : notApplied) {
      iocContext.getGenerationContext().getProcessingEnvironment().getMessager().printMessage(
          Diagnostic.Kind.WARNING, hook.name() + " is not applied to produced bean "
              + type.getQualifiedName() + ": a produced bean is not subclassed",
          type);
    }
    if (!bean.getInvocationHooks().isEmpty()) {
      businessMethods.checkSubclassable(type);
      logger.log(TreeLogger.INFO, "hooked methods of " + type.getQualifiedName() + ": "
          + bean.getInvocationHooks().size());
    }
  }

  /** A hook on a method the subclass cannot override would never run, which is reported. */
  private void checkNotHooked(TypeElement type, ExecutableElement method, InvocationHook hook) {
    for (Modifier modifier : List.of(Modifier.PRIVATE, Modifier.STATIC, Modifier.FINAL)) {
      if (method.getModifiers().contains(modifier)) {
        throw businessMethods.error(method, "Method " + method.getSimpleName() + " of "
            + type.getQualifiedName() + " is hooked by " + hook.name() + " and must not be "
            + modifier);
      }
    }
  }
}
