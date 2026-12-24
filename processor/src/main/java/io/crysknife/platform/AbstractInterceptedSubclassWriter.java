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
package io.crysknife.platform;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.TypeParameterElement;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.ExecutableType;
import javax.lang.model.type.IntersectionType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.type.TypeVariable;
import javax.lang.model.util.Elements;
import javax.lang.model.util.Types;

import com.google.auto.common.MoreTypes;
import io.crysknife.definition.BeanDefinition;
import io.crysknife.definition.InjectionParameterDefinition;
import io.crysknife.definition.InterceptorInfo;
import io.crysknife.generator.api.InvocationHook;
import io.crysknife.generator.context.IOCContext;
import io.crysknife.generator.helpers.FreemarkerTemplateGenerator;
import io.crysknife.util.TypeSource;

/**
 * Generates the subclass of a bean that runs the {@code @AroundInvoke} interceptors of its
 * intercepted methods. It overrides each of them, so its calls go through the interceptors
 * wherever they come from, the bean itself included, and an optimizer cannot remove a call whose
 * result is unused: the interceptors are part of the call.
 *
 * <p>
 * The subclass is a static nested class of the bean's factory, which creates it instead of the
 * bean, with the interceptor instances of the bean instance before the bean's own constructor
 * arguments. The interceptors are {@code @Dependent} objects of that instance.
 *
 * <p>
 * What differs between platforms is added by {@link #platformData}; each platform renders the
 * subclass with its own {@code intercepted.ftlh}.
 */
public abstract class AbstractInterceptedSubclassWriter {

  private final FreemarkerTemplateGenerator freemarkerTemplateGenerator;

  protected final IOCContext iocContext;
  private final Elements elements;
  protected final Types types;

  protected AbstractInterceptedSubclassWriter(IOCContext iocContext) {
    this.iocContext = iocContext;
    this.freemarkerTemplateGenerator = new FreemarkerTemplateGenerator(
        iocContext.getGenerationContext().getPlatform().templateDir() + "/intercepted.ftlh");
    this.elements = iocContext.getGenerationContext().getElements();
    this.types = iocContext.getGenerationContext().getTypes();
  }

  /** The subclass of a bean with intercepted methods. */
  public static class Subclass {

    private final String name;
    private final List<String> interceptors;
    private final String source;

    Subclass(String name, List<String> interceptors, String source) {
      this.name = name;
      this.interceptors = interceptors;
      this.source = source;
    }

    /** The simple name of the class, nested in the factory. */
    public String getName() {
      return name;
    }

    /** The interceptor classes, in the order of the first constructor parameters. */
    public List<String> getInterceptors() {
      return interceptors;
    }

    public String getSource() {
      return source;
    }
  }

  public Subclass write(BeanDefinition beanDefinition, String clazz) {
    DeclaredType beanType = MoreTypes.asDeclared(beanDefinition.getType());
    TypeElement beanElement = MoreTypes.asTypeElement(beanType);
    String name = "Intercepted" + clazz;

    Map<String, String> interceptors = new LinkedHashMap<>();
    beanDefinition.getInterceptedMethods().values().stream().flatMap(List::stream)
        .map(info -> qualifiedName(info.getInterceptorType()))
        .forEach(fqdn -> interceptors.putIfAbsent(fqdn, "aroundInvoke" + interceptors.size()));

    Set<ExecutableElement> overridden = new LinkedHashSet<>(
        beanDefinition.getInterceptedMethods().keySet());
    overridden.addAll(beanDefinition.getInvocationHooks().keySet());
    List<Method> methods = new ArrayList<>();
    for (ExecutableElement element : overridden) {
      Method method = method(beanType, element,
          beanDefinition.getInterceptedMethods().getOrDefault(element, List.of()), interceptors,
          methods.size());
      hooks(beanElement, element,
          beanDefinition.getInvocationHooks().getOrDefault(element, List.of()), method);
      methods.add(method);
    }

    List<? extends TypeParameterElement> typeParameters = beanElement.getTypeParameters();
    Map<String, Object> root = new HashMap<>();
    root.put("name", name);
    root.put("typeParameters", typeParameters(typeParameters));
    root.put("superclass", TypeSource.erasure(types, beanType) + (typeParameters.isEmpty() ? ""
        : typeParameters.stream().map(p -> p.getSimpleName().toString())
            .collect(Collectors.joining(", ", "<", ">"))));
    root.put("interceptors", interceptors);
    root.put("constructorParameters", constructorParameters(beanDefinition));
    root.put("methods", methods);

    return new Subclass(name, new ArrayList<>(interceptors.keySet()),
        freemarkerTemplateGenerator.toSource(root));
  }

  private Method method(DeclaredType beanType, ExecutableElement element,
      List<InterceptorInfo> chain, Map<String, String> interceptors, int index) {
    ExecutableType member = (ExecutableType) types.asMemberOf(beanType, element);
    Method method = new Method();
    method.index = index;
    method.name = element.getSimpleName().toString();
    method.modifier = element.getModifiers().contains(Modifier.PUBLIC) ? "public "
        : element.getModifiers().contains(Modifier.PROTECTED) ? "protected " : "";
    // the bounds as members of the bean: type variables of its superclasses are substituted
    method.typeParameters = memberTypeParameters(member.getTypeVariables());
    method.returnType = TypeSource.of(member.getReturnType());
    method.isVoid = member.getReturnType().getKind() == TypeKind.VOID;

    List<? extends TypeMirror> parameterTypes = member.getParameterTypes();
    method.parameters = IntStream.range(0, parameterTypes.size())
        .mapToObj(i -> TypeSource.of(parameterTypes.get(i)) + " p" + i).collect(Collectors.joining(", "));
    method.arguments = IntStream.range(0, parameterTypes.size()).mapToObj(i -> "p" + i)
        .collect(Collectors.joining(", "));
    method.contextArguments = IntStream.range(0, parameterTypes.size())
        .mapToObj(i -> "(" + TypeSource.of(parameterTypes.get(i)) + ") ctx.getParameters()[" + i + "]")
        .collect(Collectors.joining(", "));
    method.thrownTypes = member.getThrownTypes().isEmpty() ? ""
        : member.getThrownTypes().stream().map(TypeSource::of)
            .collect(Collectors.joining(", ", " throws ", ""));
    method.rethrown = rethrown(member.getThrownTypes());
    // an exception the method declares as a type variable passes as it is; others are wrapped
    method.undeclared = member.getThrownTypes().stream()
        .filter(thrown -> thrown.getKind() == TypeKind.TYPEVAR).findFirst()
        .map(thrown -> "throw (" + TypeSource.of(thrown) + ") e;")
        .orElse("throw new RuntimeException(e);");

    method.intercepted = !chain.isEmpty();
    method.firstInterceptor = chain.isEmpty() ? null
        : interceptors.get(qualifiedName(chain.get(0).getInterceptorType()));
    method.chain = chain.stream()
        .map(info -> String.format("ctx -> %s.%s(ctx)",
            interceptors.get(qualifiedName(info.getInterceptorType())),
            info.getAroundInvokeMethod().getSimpleName()))
        .collect(Collectors.joining(", "));

    platformData(element, method);
    return method;
  }

  /**
   * The code of the invocation hooks of the method: they run in a helper method around the call
   * of the bean's method, which the override calls, or the last step of the interceptor chain.
   */
  private void hooks(TypeElement bean, ExecutableElement element, List<InvocationHook> hooks,
      Method method) {
    method.target = "super." + method.name;
    if (hooks.isEmpty()) {
      return;
    }
    List<String> arguments = IntStream.range(0, element.getParameters().size())
        .mapToObj(i -> "p" + i).collect(Collectors.toList());
    String result = method.isVoid ? null : "result";
    method.hooked = true;
    method.invokeName = method.name + "$invoke" + method.index;
    method.target = method.invokeName;
    method.before = hooks.stream().map(hook -> hook.before(bean, element, arguments))
        .filter(code -> !code.isEmpty()).collect(Collectors.joining("\n            "));
    method.after = hooks.stream().map(hook -> hook.after(bean, element, arguments, result))
        .filter(code -> !code.isEmpty()).collect(Collectors.joining("\n            "));
  }

  /** Adds to {@code method} what only this platform's template needs. */
  protected abstract void platformData(ExecutableElement element, Method method);

  /**
   * The checked exceptions the interceptors may throw out of the method: the declared ones. Others
   * are thrown as the type variable the method throws, if any, else wrapped in a
   * {@code RuntimeException}. Null if the method declares {@code Exception} or
   * {@code Throwable}, so it throws whatever the interceptors throw.
   */
  private List<String> rethrown(List<? extends TypeMirror> thrownTypes) {
    TypeMirror exception = elements.getTypeElement(Exception.class.getCanonicalName()).asType();
    TypeMirror runtime =
        elements.getTypeElement(RuntimeException.class.getCanonicalName()).asType();
    TypeMirror error = elements.getTypeElement(Error.class.getCanonicalName()).asType();
    List<TypeMirror> checked = new ArrayList<>();
    for (TypeMirror thrown : thrownTypes) {
      if (thrown.getKind() != TypeKind.DECLARED) {
        // a type variable cannot be caught: the last catch throws it
        continue;
      }
      if (types.isAssignable(exception, thrown)) {
        return null;
      }
      if (!types.isSubtype(thrown, runtime) && !types.isSubtype(thrown, error)) {
        checked.add(thrown);
      }
    }
    // a subclass of another declared exception is caught with it
    return checked.stream()
        .filter(thrown -> checked.stream()
            .noneMatch(other -> other != thrown && types.isSubtype(thrown, other)
                && !types.isSameType(thrown, other)))
        .map(TypeSource::of).distinct().collect(Collectors.toList());
  }

  /** The parameter types of the bean's constructor the factory calls. */
  private List<String> constructorParameters(BeanDefinition beanDefinition) {
    Set<InjectionParameterDefinition> params = beanDefinition.getConstructorParams();
    if (params.isEmpty()) {
      return Collections.emptyList();
    }
    Element constructor =
        params.iterator().next().getVariableElement().getEnclosingElement();
    if (constructor.getKind() != ElementKind.CONSTRUCTOR) {
      return Collections.emptyList();
    }
    List<String> result = new ArrayList<>();
    ((ExecutableElement) constructor).getParameters()
        .forEach(p -> result.add(TypeSource.of(p.asType())));
    return result;
  }

  private String typeParameters(List<? extends TypeParameterElement> parameters) {
    if (parameters.isEmpty()) {
      return "";
    }
    return parameters.stream().map(parameter -> {
      List<String> bounds = parameter.getBounds().stream().map(TypeSource::of)
          .filter(b -> !b.equals("java.lang.Object")).collect(Collectors.toList());
      return parameter.getSimpleName()
          + (bounds.isEmpty() ? "" : " extends " + String.join(" & ", bounds));
    }).collect(Collectors.joining(", ", "<", "> "));
  }

  private String memberTypeParameters(List<? extends TypeVariable> variables) {
    if (variables.isEmpty()) {
      return "";
    }
    return variables.stream().map(variable -> {
      TypeMirror upper = variable.getUpperBound();
      List<? extends TypeMirror> bounds = upper.getKind() == TypeKind.INTERSECTION
          ? ((IntersectionType) upper).getBounds() : List.of(upper);
      List<String> names = bounds.stream().map(TypeSource::of)
          .filter(b -> !b.equals("java.lang.Object")).collect(Collectors.toList());
      return variable.asElement().getSimpleName()
          + (names.isEmpty() ? "" : " extends " + String.join(" & ", names));
    }).collect(Collectors.joining(", ", "<", "> "));
  }

  private String qualifiedName(TypeMirror type) {
    return MoreTypes.asTypeElement(type).getQualifiedName().toString();
  }

  public static class Method {

    private int index;
    private String modifier;
    private String typeParameters;
    private String returnType;
    private boolean isVoid;
    private String name;
    private String parameters;
    private String arguments;
    private String contextArguments;
    private String thrownTypes;
    private List<String> rethrown;
    private String firstInterceptor;
    private boolean intercepted;
    private boolean hooked;
    private String invokeName;
    private String target;
    private String before = "";
    private String after = "";
    private String chain;
    private String reflectiveLookup;

    /**
     * The arguments of the reflective lookup of the intercepted method, for platforms whose
     * invocation context exposes it.
     */
    public void setReflectiveLookup(String reflectiveLookup) {
      this.reflectiveLookup = reflectiveLookup;
    }
    private String undeclared;

    public int getIndex() {
      return index;
    }

    public String getModifier() {
      return modifier;
    }

    public String getTypeParameters() {
      return typeParameters;
    }

    public String getReturnType() {
      return returnType;
    }

    public boolean isIsVoid() {
      return isVoid;
    }

    public String getName() {
      return name;
    }

    public String getParameters() {
      return parameters;
    }

    public String getArguments() {
      return arguments;
    }

    public String getContextArguments() {
      return contextArguments;
    }

    public String getThrownTypes() {
      return thrownTypes;
    }

    public List<String> getRethrown() {
      return rethrown;
    }

    public String getFirstInterceptor() {
      return firstInterceptor;
    }

    /** Whether interceptors run around the method. */
    public boolean isIntercepted() {
      return intercepted;
    }

    /** Whether invocation hooks run around the method, in the method {@link #getInvokeName()}. */
    public boolean isHooked() {
      return hooked;
    }

    /** The helper that runs the hooks around the call of the bean's method. */
    public String getInvokeName() {
      return invokeName;
    }

    /** What the override calls with the arguments: the helper, or the bean's method. */
    public String getTarget() {
      return target;
    }

    public String getBefore() {
      return before;
    }

    public String getAfter() {
      return after;
    }

    public String getChain() {
      return chain;
    }

    public String getReflectiveLookup() {
      return reflectiveLookup;
    }

    public String getUndeclared() {
      return undeclared;
    }
  }
}
