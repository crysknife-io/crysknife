/*
 * Copyright © 2024 Treblereel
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

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.TypeElement;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.ElementFilter;
import javax.lang.model.util.Elements;
import javax.tools.Diagnostic;

import com.google.auto.common.MoreTypes;
import io.crysknife.exception.GenerationException;
import io.crysknife.generator.context.IOCContext;

/**
 * The business methods of a bean and the rules for overriding them in the generated subclass of
 * the bean, shared by interceptors and invocation hooks.
 */
final class BusinessMethods {

  private final IOCContext iocContext;

  BusinessMethods(IOCContext iocContext) {
    this.iocContext = iocContext;
  }

  /**
   * The methods of the bean class and of its superclasses, except those of {@code Object}, each
   * signature once, as declared by the most specific class; then the default methods of its
   * interfaces that no class overrides, each the most specific one: a default method of a
   * subinterface overrides the one it redeclares.
   */
  List<ExecutableElement> of(TypeElement bean) {
    Elements elements = iocContext.getGenerationContext().getElements();
    List<ExecutableElement> methods = new ArrayList<>();
    for (TypeElement type = bean; type != null; type = superclass(type)) {
      if (type.getQualifiedName().contentEquals(Object.class.getCanonicalName())) {
        break;
      }
      for (ExecutableElement method : ElementFilter.methodsIn(type.getEnclosedElements())) {
        boolean overridden = methods.stream()
            .anyMatch(known -> elements.overrides(known, method, bean));
        if (!overridden) {
          methods.add(method);
        }
      }
    }
    List<ExecutableElement> defaults = ElementFilter.methodsIn(elements.getAllMembers(bean))
        .stream().filter(method -> method.getModifiers().contains(Modifier.DEFAULT))
        .filter(method -> !methods.contains(method)).collect(Collectors.toList());
    for (ExecutableElement method : defaults) {
      boolean overridden = methods.stream()
          .anyMatch(known -> elements.overrides(known, method, bean))
          || defaults.stream().anyMatch(
              other -> other != method && elements.overrides(other, method, bean));
      if (!overridden) {
        methods.add(method);
      }
    }
    return methods;
  }

  /** Whether the generated subclass of the bean can override the method. */
  boolean isInterceptable(ExecutableElement method, TypeElement bean) {
    Set<Modifier> modifiers = method.getModifiers();
    if (modifiers.contains(Modifier.PRIVATE) || modifiers.contains(Modifier.STATIC)
        || modifiers.contains(Modifier.FINAL)) {
      return false;
    }
    if (method.getAnnotation(PostConstruct.class) != null
        || method.getAnnotation(PreDestroy.class) != null) {
      return false;
    }
    return method.getKind() == ElementKind.METHOD && isOverridableFrom(method, bean);
  }

  /** Overridden methods need a generated subclass of the bean. */
  void checkSubclassable(TypeElement bean) {
    if (bean.getModifiers().contains(Modifier.FINAL)) {
      throw error(bean, "Bean with intercepted methods must not be final");
    }
    boolean accessibleConstructor = ElementFilter.constructorsIn(bean.getEnclosedElements())
        .stream().anyMatch(c -> !c.getModifiers().contains(Modifier.PRIVATE));
    if (!accessibleConstructor) {
      throw error(bean, "Bean with intercepted methods must have a non-private constructor");
    }
    if (bean.getNestingKind().isNested() && !bean.getModifiers().contains(Modifier.STATIC)) {
      throw error(bean, "Bean with intercepted methods must not be an inner class");
    }
  }

  /** Reports the error at the element to the compiler and returns the exception that aborts. */
  GenerationException error(Element element, String message) {
    iocContext.getGenerationContext().getProcessingEnvironment().getMessager()
        .printMessage(Diagnostic.Kind.ERROR, message, element);
    String where = element instanceof ExecutableElement
        ? element.getEnclosingElement() + "." + element.getSimpleName() : element.toString();
    return new GenerationException("Error at " + where + " : " + message);
  }

  private TypeElement superclass(TypeElement type) {
    TypeMirror superclass = type.getSuperclass();
    return superclass.getKind() == TypeKind.DECLARED ? MoreTypes.asTypeElement(superclass) : null;
  }

  /**
   * A package-private method of a superclass in another package cannot be overridden by the
   * subclass generated in the package of the bean.
   */
  private boolean isOverridableFrom(ExecutableElement method, TypeElement bean) {
    Set<Modifier> modifiers = method.getModifiers();
    if (modifiers.contains(Modifier.PUBLIC) || modifiers.contains(Modifier.PROTECTED)) {
      return true;
    }
    Elements elements = iocContext.getGenerationContext().getElements();
    return elements.getPackageOf(method).equals(elements.getPackageOf(bean));
  }
}
