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

package io.crysknife.util;

import java.lang.annotation.Annotation;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

import jakarta.enterprise.context.Dependent;
import jakarta.enterprise.context.NormalScope;
import jakarta.enterprise.inject.Default;
import jakarta.inject.Scope;
import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.AnnotationValue;
import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.ArrayType;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.ExecutableType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.ElementFilter;
import javax.lang.model.util.Elements;
import javax.lang.model.util.Types;
import javax.tools.Diagnostic;

import com.google.auto.common.MoreElements;
import com.google.auto.common.MoreTypes;
import io.crysknife.definition.BeanDefinition;
import io.crysknife.exception.GenerationException;
import io.crysknife.generator.context.IOCContext;

/**
 * @author Dmitrii Tikhomirov Created by treblereel 2/21/19
 */
public class TypeUtils {

  private TypeUtils() {

  }

  public static String getQualifiedFactoryName(TypeMirror bean) {
    return getQualifiedFactoryName(MoreTypes.asTypeElement(bean));
  }

  public static String getQualifiedFactoryName(TypeElement bean) {
    return getPackageName(bean) + "." + getFactoryClassName(bean);
  }

  public static String getPackageName(TypeElement singleton) {
    return MoreElements.getPackage(singleton).getQualifiedName().toString();
  }

  public static TypeElement getEnclosingElement(Element element) {
    Element enclosingElement = element.getEnclosingElement();
    if (enclosingElement.getKind().equals(ElementKind.CLASS)) {
      return MoreElements.asType(enclosingElement);
    }
    return getEnclosingElement(enclosingElement);
  }

  public static String getPackageName(TypeMirror type) {
    return getPackageName(MoreTypes.asTypeElement(type));
  }

  public static String getFactoryClassName(TypeElement bean) {
    return (bean.getEnclosingElement().getKind().equals(ElementKind.PACKAGE) ? ""
        : (bean.getEnclosingElement().getSimpleName() + "_")) + bean.getSimpleName().toString()
        + "_Factory";
  }

  public static String getSimpleClassName(TypeMirror bean) {
    return getSimpleClassName(MoreTypes.asTypeElement(bean));
  }

  public static String getSimpleClassName(TypeElement bean) {
    return (bean.getEnclosingElement().getKind().equals(ElementKind.PACKAGE) ? ""
        : (bean.getEnclosingElement().getSimpleName() + ".")) + bean.getSimpleName().toString();
  }

  public static Set<Element> getAnnotatedElements(Elements elements, TypeElement type,
      Class<? extends Annotation> annotation) {
    Set<Element> found = new HashSet<>();
    for (Element e : elements.getAllMembers(type)) {
      if (e.getAnnotation(annotation) != null) {
        found.add(e);
      }
    }
    return found;
  }

  public static String toVariableName(TypeElement injection) {
    return toVariableName(getQualifiedName(injection));
  }

  public static String toVariableName(String name) {
    return name.toLowerCase().replaceAll("\\.", "_");
  }

  public static String getQualifiedName(Element elm) {
    if (elm.getKind().equals(ElementKind.FIELD) || elm.getKind().equals(ElementKind.PARAMETER)) {
      VariableElement variableElement = MoreElements.asVariable(elm);
      DeclaredType declaredType = (DeclaredType) variableElement.asType();
      return declaredType.toString();
    } else if (elm.getKind().equals(ElementKind.CONSTRUCTOR)) {
      ExecutableElement executableElement = MoreElements.asExecutable(elm);
      return executableElement.getEnclosingElement().toString();
    } else if (elm.getKind().isClass() || elm.getKind().isInterface()) {
      TypeElement typeElement = MoreElements.asType(elm);
      return typeElement.getQualifiedName().toString();
    }
    throw new GenerationException("Unable to process bean " + elm.toString());
  }

  public static List<AnnotationMirror> getAllElementQualifierAnnotations(IOCContext context,
      Element element) {
    List<AnnotationMirror> result = new ArrayList<>();
    for (AnnotationMirror annotationMirror : element.getAnnotationMirrors()) {
      if (isAnnotationMirrorOfType(annotationMirror,
          jakarta.inject.Named.class.getCanonicalName())) {
        continue;
      }
      if (isAnnotationMirrorOfType(annotationMirror, Default.class.getCanonicalName())) {
        continue;
      }
      for (AnnotationMirror allAnnotationMirror : context.getGenerationContext().getElements()
          .getAllAnnotationMirrors(annotationMirror.getAnnotationType().asElement())) {
        if (isAnnotationMirrorOfType(allAnnotationMirror,
            jakarta.inject.Qualifier.class.getCanonicalName())) {
          result.add(annotationMirror);
        }
      }
    }
    return result;
  }

  /**
   * @param annotationMirror The annotation mirror
   * @param fqcn the fully qualified class name to check against
   * @return {@code true} if the provided annotation type is of the same type as the provided class,
   *         {@code false} otherwise.
   * @url {https://github.com/hibernate/hibernate-metamodelgen/blob/master/src/main/java/org/hibernate/jpamodelgen/util/TypeUtils.java}
   *      <p>
   *      Returns {@code true} if the provided annotation type is of the same type as the provided
   *      class, {@code false} otherwise. This method uses the string class names for comparison.
   *      See also <a href=
   *      "http://www.retep.org/2009/02/getting-class-values-from-annotations.html">getting-class-values-from-annotations</a>.
   */
  public static boolean isAnnotationMirrorOfType(AnnotationMirror annotationMirror, String fqcn) {
    assert annotationMirror != null;
    assert fqcn != null;
    String annotationClassName = annotationMirror.getAnnotationType().toString();

    return annotationClassName.equals(fqcn);
  }

  /**
   * see: typetools/checker-framework Return all methods declared in the given type or any
   * superclass/interface. Note that no constructors will be returned. TODO: should this use
   * javax.lang.model.util.Elements.getAllMembers(TypeElement) instead of our own getSuperTypes?
   */
  /**
   * The fields of a type and of its supertypes, including a superclass field hidden by a field of
   * the same name: both are injected.
   */
  public static Collection<VariableElement> getAllFieldsIn(Elements elements, TypeElement type) {
    List<VariableElement> fields = new ArrayList<>(ElementFilter.fieldsIn(type.getEnclosedElements()));
    for (TypeElement atype : getSuperTypes(elements, type)) {
      for (VariableElement field : ElementFilter.fieldsIn(atype.getEnclosedElements())) {
        if (!fields.contains(field)) {
          fields.add(field);
        }
      }
    }
    return fields;
  }

  /**
   * The class literal of the erasure of {@code type}, as source: {@code p.Outer.Inner.class},
   * {@code int[].class}. Built from the elements, not from {@code TypeMirror.toString()}, which on
   * JDK 21 writes type-use annotations into the name ({@code java.lang.@NotBlank String}).
   */
  public static String classLiteral(Types types, TypeMirror type) {
    return erasedSourceName(types, type) + ".class";
  }

  private static String erasedSourceName(Types types, TypeMirror type) {
    TypeMirror erased = types.erasure(type);
    if (erased.getKind() == TypeKind.ARRAY) {
      return erasedSourceName(types, ((ArrayType) erased).getComponentType()) + "[]";
    }
    if (erased.getKind() == TypeKind.DECLARED) {
      return ((TypeElement) ((DeclaredType) erased).asElement()).getQualifiedName().toString();
    }
    if (erased.getKind().isPrimitive()) {
      return types.getPrimitiveType(erased.getKind()).toString();
    }
    return erased.toString();
  }

  /**
   * The name of a type within its package, nested types joined by '_': {@code Outer_Inner} for
   * {@code pkg.Outer.Inner}. Generated top-level classes use it so that nested types of the same
   * simple name do not clash.
   */
  public static String getFlatName(TypeElement type) {
    String qualified = type.getQualifiedName().toString();
    String pkg = getPackageName(type);
    return (pkg.isEmpty() ? qualified : qualified.substring(pkg.length() + 1)).replace('.', '_');
  }

  /**
   * see: typetools/checker-framework Determine all type elements for the classes and interfaces
   * referenced in the extends/implements clauses of the given type element. TODO: can we learn from
   * the implementation of com.sun.tools.javac.model.JavacElements.getAllMembers(TypeElement)?
   */
  public static List<TypeElement> getSuperTypes(Elements elements, TypeElement type) {

    List<TypeElement> superelems = new ArrayList<>();
    if (type == null) {
      return superelems;
    }

    // Set up a stack containing type, which is our starting point.
    Deque<TypeElement> stack = new ArrayDeque<>();
    stack.push(type);

    while (!stack.isEmpty()) {
      TypeElement current = stack.pop();

      // For each direct supertype of the current type element, if it
      // hasn't already been visited, push it onto the stack and
      // add it to our superelems set.
      TypeMirror supertypecls = current.getSuperclass();
      if (supertypecls.getKind() != TypeKind.NONE) {
        TypeElement supercls = (TypeElement) ((DeclaredType) supertypecls).asElement();
        if (!superelems.contains(supercls)) {
          stack.push(supercls);
          superelems.add(supercls);
        }
      }
      for (TypeMirror supertypeitf : current.getInterfaces()) {
        TypeElement superitf = (TypeElement) ((DeclaredType) supertypeitf).asElement();
        if (!superelems.contains(superitf)) {
          stack.push(superitf);
          superelems.add(superitf);
        }
      }
    }

    // Include java.lang.Object as implicit superclass for all classes and interfaces.
    TypeElement jlobject = elements.getTypeElement(Object.class.getCanonicalName());
    if (!superelems.contains(jlobject)) {
      superelems.add(jlobject);
    }

    return Collections.unmodifiableList(superelems);
  }

  public static Collection<ExecutableType> getAllTypedMethodsIn(Elements elements, Types types,
      TypeMirror type) {
    return getAllMethodsIn(elements, MoreTypes.asTypeElement(type)).stream()
        .map(e -> types.asMemberOf(MoreTypes.asDeclared(type), e)).map(e -> (ExecutableType) e)
        .collect(Collectors.toSet());
  }

  public static Collection<ExecutableElement> getAllMethodsIn(Elements elements, TypeElement type) {
    Set<ExecutableElement> methods = new LinkedHashSet<>();
    ElementFilter.methodsIn(type.getEnclosedElements()).forEach(method -> methods.add(method));

    List<TypeElement> alltypes = getSuperTypes(elements, type);
    for (TypeElement atype : alltypes) {
      ElementFilter.methodsIn(atype.getEnclosedElements()).stream()
          .filter(method -> !methods.contains(method)).forEach(method -> methods.add(method));
    }
    return methods;
  }

  /**
   * @url {https://github.com/hibernate/hibernate-metamodelgen/blob/master/src/main/java/org/hibernate/jpamodelgen/util/TypeUtils.java}
   */
  /**
   * @return true if {@code element} is annotated with an annotation of the same type as
   *         {@code annotation} and with equal member values, default values included
   */
  public static boolean hasEqualAnnotation(Elements elements, Element element,
      AnnotationMirror annotation) {
    for (AnnotationMirror candidate : element.getAnnotationMirrors()) {
      if (isEqualAnnotation(elements, candidate, annotation)) {
        return true;
      }
    }
    return false;
  }

  /**
   * Compares two annotations by type and member values, default values included.
   */
  public static boolean isEqualAnnotation(Elements elements, AnnotationMirror first,
      AnnotationMirror second) {
    return first.getAnnotationType().toString().equals(second.getAnnotationType().toString())
        && getMemberValues(elements, first).equals(getMemberValues(elements, second));
  }

  private static Map<String, String> getMemberValues(Elements elements,
      AnnotationMirror annotation) {
    Map<String, String> values = new TreeMap<>();
    getMembersWithValues(annotation).forEach(
        (member, value) -> values.put(member.getSimpleName().toString(), value.toString()));
    return values;
  }

  /**
   * Returns every member of the annotation type, in declaration order, with its explicit value or
   * else its default value. Unlike {@link Elements#getElementValuesWithDefaults}, the result never
   * holds a member twice: javac may key an explicit value and a default under different instances
   * of the same member.
   */
  public static Map<ExecutableElement, AnnotationValue> getMembersWithValues(
      AnnotationMirror annotation) {
    Map<String, AnnotationValue> explicit = new LinkedHashMap<>();
    annotation.getElementValues()
        .forEach((member, value) -> explicit.put(member.getSimpleName().toString(), value));

    Map<ExecutableElement, AnnotationValue> result = new LinkedHashMap<>();
    for (ExecutableElement member : ElementFilter
        .methodsIn(annotation.getAnnotationType().asElement().getEnclosedElements())) {
      AnnotationValue value = explicit.getOrDefault(member.getSimpleName().toString(),
          member.getDefaultValue());
      if (value != null) {
        result.put(member, value);
      }
    }
    return result;
  }

  public static boolean containsAnnotation(Element element, String... annotations) {
    assert element != null;
    assert annotations != null;

    List<String> annotationClassNames = new ArrayList<>();
    Collections.addAll(annotationClassNames, annotations);

    List<? extends AnnotationMirror> annotationMirrors = element.getAnnotationMirrors();
    for (AnnotationMirror mirror : annotationMirrors) {
      if (annotationClassNames.contains(mirror.getAnnotationType().toString())) {
        return true;
      }
    }
    return false;
  }

  /**
   * @url {https://github.com/hibernate/hibernate-metamodelgen/blob/master/src/main/java/org/hibernate/jpamodelgen/util/TypeUtils.java}
   */
  public static Object getAnnotationValue(AnnotationMirror annotationMirror,
      String parameterValue) {
    assert annotationMirror != null;
    assert parameterValue != null;

    Object returnValue = null;
    for (Map.Entry<? extends ExecutableElement, ? extends AnnotationValue> entry : annotationMirror
        .getElementValues().entrySet()) {
      if (parameterValue.equals(entry.getKey().getSimpleName().toString())) {
        returnValue = entry.getValue().getValue();
        break;
      }
    }
    return returnValue;
  }

  public static boolean isDependent(BeanDefinition beanDefinition) {
    String annotation = beanDefinition.getScope().annotationType().getCanonicalName();
    String dependent = Dependent.class.getCanonicalName();
    return annotation.equals(dependent);
  }

  /**
   * The scope {@code type} declares if it is not {@code @Dependent}: an annotation of the type that
   * is itself annotated {@code @Scope} or {@code @NormalScope}.
   */
  public static Optional<TypeElement> getNonDependentScope(TypeElement type) {
    return type.getAnnotationMirrors().stream()
        .map(mirror -> MoreElements.asType(mirror.getAnnotationType().asElement()))
        .filter(annotation -> annotation.getAnnotation(Scope.class) != null
            || annotation.getAnnotation(NormalScope.class) != null)
        .filter(annotation -> !annotation.getQualifiedName()
            .contentEquals(Dependent.class.getCanonicalName()))
        .findFirst();
  }

  /**
   * Reports, at {@code type}, the definition error of an interceptor or decorator ({@code kind})
   * that declares a scope other than {@code @Dependent}: its instances are bound to the instances it
   * intercepts or decorates (CDI 4.0, 9.2 and 10.1).
   */
  public static void checkDependent(IOCContext iocContext, TypeElement type, String kind) {
    Optional<TypeElement> scope = getNonDependentScope(type);
    if (scope.isPresent()) {
      String message = kind + " " + type.getQualifiedName() + " must be @Dependent, not @"
          + scope.get().getSimpleName();
      iocContext.getGenerationContext().getProcessingEnvironment().getMessager()
          .printMessage(Diagnostic.Kind.ERROR, message, type);
      throw new GenerationException(message);
    }
  }

}
