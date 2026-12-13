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
package io.crysknife.processor;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import jakarta.enterprise.inject.Disposes;
import jakarta.inject.Named;
import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.Element;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.Types;
import javax.tools.Diagnostic;

import com.google.auto.common.MoreElements;
import io.crysknife.definition.BeanDefinition;
import io.crysknife.definition.ProducesBeanDefinition;
import io.crysknife.generator.context.IOCContext;
import io.crysknife.util.TypeUtils;

/**
 * Finds the disposer methods ({@code @Disposes}) and attaches each to the producer methods it
 * disposes. A disposer matches the producers of its own class whose type is assignable to the
 * disposed parameter and whose qualifiers are the parameter's. Definition errors are reported on the
 * disposer.
 */
public class DisposesProcessor {

  /** J2CL represents these as JS primitives, which the bean manager cannot track by identity. */
  private static final Set<String> JS_PRIMITIVES = Set.of(String.class.getCanonicalName(),
      Boolean.class.getCanonicalName(), Double.class.getCanonicalName());

  private final IOCContext iocContext;
  private final Types types;
  private final List<String> errors = new ArrayList<>();

  public DisposesProcessor(IOCContext iocContext) {
    this.iocContext = iocContext;
    this.types = iocContext.getGenerationContext().getTypes();
  }

  /**
   * Processes the disposers declared by {@code disposedParameters}' methods.
   *
   * @return the error messages, already reported to the compiler; empty if there are none
   */
  public List<String> process(Collection<? extends Element> disposedParameters) {
    disposers(disposedParameters).forEach(this::process);
    return errors;
  }

  /** One element per method: a method may be found both in the round and on the class path. */
  private static Collection<ExecutableElement> disposers(
      Collection<? extends Element> disposedParameters) {
    Map<String, ExecutableElement> byKey = new LinkedHashMap<>();
    disposedParameters.stream().filter(element -> element instanceof VariableElement)
        .map(Element::getEnclosingElement).filter(element -> element instanceof ExecutableElement)
        .map(MoreElements::asExecutable)
        .forEach(method -> byKey.putIfAbsent(key(method), method));
    return byKey.values();
  }

  private static String key(ExecutableElement method) {
    return method.getEnclosingElement() + "#" + method;
  }

  private void process(ExecutableElement disposer) {
    List<? extends VariableElement> disposed = disposer.getParameters().stream()
        .filter(parameter -> parameter.getAnnotation(Disposes.class) != null)
        .collect(Collectors.toList());
    if (!disposer.getModifiers().contains(Modifier.PUBLIC)) {
      error(disposer, "must be public");
      return;
    }
    if (disposed.size() != 1) {
      error(disposer, "must have exactly one @Disposes parameter");
      return;
    }
    if (disposer.getParameters().size() != 1) {
      error(disposer, "must have no parameters other than the @Disposes one");
      return;
    }

    VariableElement parameter = disposed.get(0);
    List<ProducesBeanDefinition> producers = producersOf(disposer, parameter);
    if (producers.isEmpty()) {
      error(disposer, "has no matching @Produces method in "
          + disposer.getEnclosingElement() + " for " + parameter.asType()
          + qualifiersText(parameter));
      return;
    }
    for (ProducesBeanDefinition producer : producers) {
      String producedType = types.erasure(producer.getMethod().getReturnType()).toString();
      if (JS_PRIMITIVES.contains(producedType)) {
        error(disposer, "cannot dispose " + producedType
            + ": its instances are JS primitives in J2CL and cannot be tracked");
        continue;
      }
      if (producer.getDisposer().isPresent()
          && !key(producer.getDisposer().get()).equals(key(disposer))) {
        error(disposer, "is not the only one: @Produces method " + producer.getMethod()
            + " has more than one @Disposes method (" + producer.getDisposer().get().getSimpleName()
            + ", " + disposer.getSimpleName() + ")");
        continue;
      }
      producer.setDisposer(disposer);
    }
  }

  private List<ProducesBeanDefinition> producersOf(ExecutableElement disposer,
      VariableElement parameter) {
    String declaringClass =
        ((TypeElement) disposer.getEnclosingElement()).getQualifiedName().toString();
    TypeMirror disposedType = types.erasure(parameter.asType());
    Set<String> qualifiers = qualifiers(parameter);
    return producers()
        .filter(producer -> producer.getProducer().getQualifiedName().contentEquals(declaringClass))
        .filter(producer -> types.isAssignable(types.erasure(producer.getMethod().getReturnType()),
            disposedType))
        .filter(producer -> qualifiers(producer.getMethod()).equals(qualifiers))
        .collect(Collectors.toList());
  }

  private Stream<ProducesBeanDefinition> producers() {
    List<ProducesBeanDefinition> result = new ArrayList<>();
    for (BeanDefinition bean : iocContext.getBeans().values()) {
      if (bean instanceof ProducesBeanDefinition) {
        ProducesBeanDefinition producer = (ProducesBeanDefinition) bean;
        result.add(producer);
        result.addAll(producer.getSubtypes());
      }
    }
    return result.stream();
  }

  /** The qualifiers of a producer method or disposed parameter, {@code @Named} included. */
  private Set<String> qualifiers(Element element) {
    Stream<? extends AnnotationMirror> named = element.getAnnotationMirrors().stream()
        .filter(mirror -> TypeUtils.isAnnotationMirrorOfType(mirror, Named.class.getCanonicalName()));
    return Stream.concat(TypeUtils.getAllElementQualifierAnnotations(iocContext, element).stream(),
        named).map(AnnotationMirror::toString).collect(Collectors.toSet());
  }

  private String qualifiersText(Element element) {
    Set<String> qualifiers = qualifiers(element);
    return qualifiers.isEmpty() ? "" : " with qualifiers " + String.join(" ", qualifiers);
  }

  private void error(ExecutableElement disposer, String message) {
    String text = "@Disposes method " + disposer.getSimpleName() + " " + message + " ["
        + disposer.getEnclosingElement() + "." + disposer + "]";
    errors.add(text);
    iocContext.getGenerationContext().getProcessingEnvironment().getMessager()
        .printMessage(Diagnostic.Kind.ERROR, text, disposer);
  }
}
