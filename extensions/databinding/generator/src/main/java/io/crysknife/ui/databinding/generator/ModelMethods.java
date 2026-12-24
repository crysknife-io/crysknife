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
package io.crysknife.ui.databinding.generator;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import javax.lang.model.element.Element;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.PackageElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.TypeParameterElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.ExecutableType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.ElementFilter;
import javax.lang.model.util.Elements;
import javax.lang.model.util.Types;

import io.crysknife.exception.GenerationException;
import io.crysknife.util.TypeSource;

/**
 * Finds the members of a {@code @Bindable} model that the generated proxy must delegate to its
 * target, and rejects members that cannot be delegated.
 *
 * <p>The proxy extends the model, so it inherits a second, unused copy of the model's state. Every
 * method that code outside the model can call on the proxy is therefore overridden to run on the
 * target. A method is delegated when it is an instance method visible from the model's package:
 * public, or protected/package-private and declared in that package. Other methods can only be
 * called from code that never sees the proxy, and are left alone.
 *
 * @author Dmitrii Tikhomirov
 */
final class ModelMethods {

  private final Elements elements;
  private final Types types;
  private final TypeElement model;
  private final PackageElement modelPackage;

  ModelMethods(Elements elements, Types types, TypeElement model) {
    this.elements = elements;
    this.types = types;
    this.model = model;
    this.modelPackage = elements.getPackageOf(model);
  }

  /**
   * Fails the build for members whose access on the proxy would bypass the target.
   */
  void validate() {
    String name = model.getQualifiedName().toString();
    if (!model.getTypeParameters().isEmpty()) {
      throw new GenerationException("@Bindable class must not be generic: " + name);
    }
    if (model.getModifiers().contains(Modifier.ABSTRACT)) {
      throw new GenerationException("@Bindable class must not be abstract: " + name);
    }
    for (VariableElement field : ElementFilter.fieldsIn(elements.getAllMembers(model))) {
      if (!field.getModifiers().contains(Modifier.STATIC) && isVisible(field)) {
        throw new GenerationException("@Bindable class has non-private field " + name + "."
            + field.getSimpleName() + ": access through the proxy would read the proxy's own"
            + " copy, make it private and use a getter/setter");
      }
    }
    for (ExecutableElement method : instanceMethods()) {
      if (method.getModifiers().contains(Modifier.FINAL)) {
        throw new GenerationException("@Bindable class has final method " + name + "."
            + method.getSimpleName() + " which the proxy cannot delegate to the model");
      }
    }
  }

  boolean overridesEquals() {
    return overrides("equals", 1);
  }

  boolean overridesHashCode() {
    return overrides("hashCode", 0);
  }

  /**
   * Methods to delegate, except {@code skip} (property accessors, generated separately) and the
   * {@code Object} methods, which the template handles itself.
   */
  List<DelegateInfo> delegates(Set<ExecutableElement> skip) {
    List<DelegateInfo> result = new ArrayList<>();
    for (ExecutableElement method : instanceMethods()) {
      if (!skip.contains(method) && !overridesObjectMethod(method)) {
        result.add(describe(method));
      }
    }
    return result;
  }

  private List<ExecutableElement> instanceMethods() {
    return ElementFilter.methodsIn(elements.getAllMembers(model)).stream()
        .filter(m -> !m.getModifiers().contains(Modifier.STATIC))
        .filter(m -> !isObjectMethod(m))
        .filter(this::isVisible)
        .collect(Collectors.toList());
  }

  private boolean isVisible(Element member) {
    Set<Modifier> modifiers = member.getModifiers();
    if (modifiers.contains(Modifier.PRIVATE)) {
      return false;
    }
    if (modifiers.contains(Modifier.PUBLIC)) {
      return true;
    }
    return elements.getPackageOf(member).equals(modelPackage);
  }

  private static boolean isObjectMethod(ExecutableElement method) {
    return ((TypeElement) method.getEnclosingElement()).getQualifiedName()
        .contentEquals("java.lang.Object");
  }

  /** equals/hashCode/toString overrides are generated by the template itself. */
  private static boolean overridesObjectMethod(ExecutableElement method) {
    String name = method.getSimpleName().toString();
    int params = method.getParameters().size();
    return (name.equals("equals") && params == 1
        && TypeSource.of(method.getParameters().get(0).asType()).equals("java.lang.Object"))
        || (name.equals("hashCode") && params == 0) || (name.equals("toString") && params == 0);
  }

  private boolean overrides(String methodName, int params) {
    return ElementFilter.methodsIn(elements.getAllMembers(model)).stream()
        .anyMatch(m -> m.getSimpleName().contentEquals(methodName)
            && m.getParameters().size() == params && !isObjectMethod(m)
            && overridesObjectMethod(m));
  }

  private DelegateInfo describe(ExecutableElement method) {
    ExecutableType type =
        (ExecutableType) types.asMemberOf((DeclaredType) model.asType(), method);

    String modifier = method.getModifiers().contains(Modifier.PUBLIC) ? "public "
        : method.getModifiers().contains(Modifier.PROTECTED) ? "protected " : "";

    String typeParameters = "";
    if (!method.getTypeParameters().isEmpty()) {
      typeParameters = method.getTypeParameters().stream().map(ModelMethods::typeParameter)
          .collect(Collectors.joining(", ", "<", "> "));
    }

    List<? extends VariableElement> params = method.getParameters();
    List<? extends TypeMirror> paramTypes = type.getParameterTypes();
    List<String> declarations = new ArrayList<>();
    List<String> names = new ArrayList<>();
    List<String> targetArgs = new ArrayList<>();
    for (int i = 0; i < params.size(); i++) {
      String paramType = TypeSource.of(paramTypes.get(i));
      if (method.isVarArgs() && i == params.size() - 1 && paramType.endsWith("[]")) {
        paramType = paramType.substring(0, paramType.length() - 2) + "...";
      }
      String paramName = params.get(i).getSimpleName().toString();
      declarations.add(paramType + " " + paramName);
      names.add(paramName);
      // the model reads another instance's private fields directly: give it the real object,
      // not a proxy, whose own fields are an unused copy
      targetArgs.add(mayBeModel(paramTypes.get(i)) ? "bindable$raw(" + paramName + ")"
          : paramName);
    }

    String throwsClause = type.getThrownTypes().isEmpty() ? ""
        : type.getThrownTypes().stream().map(TypeSource::of)
            .collect(Collectors.joining(", ", " throws ", ""));

    return new DelegateInfo(modifier + typeParameters + TypeSource.of(type.getReturnType()) + " "
        + method.getSimpleName() + "(" + String.join(", ", declarations) + ")" + throwsClause,
        method.getSimpleName() + "(" + String.join(", ", names) + ")",
        method.getSimpleName() + "(" + String.join(", ", targetArgs) + ")",
        type.getReturnType().getKind() == TypeKind.VOID);
  }

  /** Whether an argument of this type can be the model, and so a proxy of it. */
  private boolean mayBeModel(TypeMirror paramType) {
    TypeKind kind = paramType.getKind();
    return (kind == TypeKind.DECLARED || kind == TypeKind.TYPEVAR)
        && types.isAssignable(types.erasure(model.asType()), types.erasure(paramType));
  }

  private static String typeParameter(TypeParameterElement parameter) {
    List<String> bounds = parameter.getBounds().stream().map(TypeSource::of)
        .filter(bound -> !bound.equals("java.lang.Object")).collect(Collectors.toList());
    return bounds.isEmpty() ? parameter.getSimpleName().toString()
        : parameter.getSimpleName() + " extends " + String.join(" & ", bounds);
  }

  /**
   * A delegated method, passed to the proxy template.
   */
  public static final class DelegateInfo {
    private final String signature;
    private final String call;
    private final String targetCall;
    private final boolean returnsVoid;

    DelegateInfo(String signature, String call, String targetCall, boolean returnsVoid) {
      this.signature = signature;
      this.call = call;
      this.targetCall = targetCall;
      this.returnsVoid = returnsVoid;
    }

    /** Full declaration, e.g. {@code public <T> T find(java.lang.Class<T> type)}. */
    public String getSignature() {
      return signature;
    }

    /** Invocation without receiver, e.g. {@code find(type)}. */
    public String getCall() {
      return call;
    }

    /**
     * Invocation on the target, with arguments that may be proxies of the model unwrapped, e.g.
     * {@code copyFrom(bindable$raw(other))}.
     */
    public String getTargetCall() {
      return targetCall;
    }

    public boolean isReturnsVoid() {
      return returnsVoid;
    }
  }
}
