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

package io.crysknife.generator.context.oracle;

import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;
import java.util.Queue;
import java.util.Set;
import java.util.stream.Collectors;

import jakarta.enterprise.inject.Any;
import jakarta.enterprise.inject.Default;
import jakarta.enterprise.inject.Specializes;
import jakarta.enterprise.inject.Typed;
import jakarta.inject.Named;
import jakarta.inject.Qualifier;
import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.ArrayType;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.ExecutableType;
import javax.lang.model.type.MirroredTypesException;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.type.WildcardType;
import javax.lang.model.util.ElementFilter;
import javax.lang.model.util.Types;

import com.google.auto.common.MoreTypes;
import io.crysknife.definition.BeanDefinition;
import io.crysknife.definition.InjectableVariableDefinition;
import io.crysknife.definition.UnscopedBeanDefinition;
import io.crysknife.generator.context.IOCContext;
import io.crysknife.logger.TreeLogger;
import io.crysknife.util.TypeUtils;


/**
 * @author Dmitrii Tikhomirov Created by treblereel 9/5/21
 */
public class BeanOracle {

  private final IOCContext context;
  private final TreeLogger logger;

  public BeanOracle(IOCContext context, TreeLogger logger) {
    this.context = context;
    this.logger = logger;
  }

  public BeanDefinition guess(TypeMirror parent, InjectableVariableDefinition point) {
    Named named = point.getVariableElement().getAnnotation(Named.class);
    Set<AnnotationMirror> qualifiers = getAnnotationMirrors(point);
    boolean isInterfaceOrAbstractClass =
        isInterfaceOrAbstractClass(point.getVariableElement().asType());

    TypeMirror beanTypeMirror =
        context.getGenerationContext().getTypes().erasure(point.getVariableElement().asType());

    if (isInterfaceOrAbstractClass) {
      if (named != null) {
        Optional<BeanDefinition> candidate = processName(point, named);
        if (candidate.isPresent()) {
          return candidate.get();
        }
      }

      if (!qualifiers.isEmpty()) {
        Optional<BeanDefinition> candidate = processQualifiers(point, qualifiers);
        if (candidate.isPresent()) {
          return candidate.get();
        }
      }

      Optional<BeanDefinition> candidate =
          asInterfaceOrAbstractClass(point.getVariableElement().asType());
      if (candidate.isPresent()) {
        return candidate.get();
      }
    }

    // Case 2: simple injection case, known type
    if (context.getBeans().containsKey(beanTypeMirror)) {
      BeanDefinition simpleInjectionCaseCandidate = context.getBeans().get(beanTypeMirror);
      if (simpleInjectionCaseCandidate.getIocGenerator().isPresent()) {
        return simpleInjectionCaseCandidate;
      }
    }

    // handle generic injection point type
    Optional<BeanDefinition> maybeGeneric = asGenericPoint(parent, point);
    if (maybeGeneric.isPresent()) {
      return maybeGeneric.get();
    }

    if (isUnscopedBean(beanTypeMirror)) {
      return new UnscopedBeanDefinition(beanTypeMirror, logger, context);
    }

    return null;
  }

  /**
   * @return true if the injection point type is a concrete class and the point declares a
   *         qualifier other than {@code @Default} or {@code @Any}, including {@code @Named}
   */
  public boolean isQualifiedConcreteInjectionPoint(InjectableVariableDefinition point) {
    TypeMirror type = point.getVariableElement().asType();
    if (type.getKind() != TypeKind.DECLARED || isInterfaceOrAbstractClass(type)) {
      return false;
    }
    return point.getVariableElement().getAnnotation(Named.class) != null
        || !getBindingQualifiers(point).isEmpty();
  }

  /**
   * Resolves a qualified injection point of a concrete type: the candidates are the type itself
   * and its bean subclasses, and a candidate must carry every qualifier of the point
   * ({@code @Named} is compared by value).
   *
   * @return the matching beans: none means unsatisfied, more than one means ambiguous
   */
  public Set<BeanDefinition> resolveQualifiedConcrete(InjectableVariableDefinition point) {
    TypeMirror type =
        context.getGenerationContext().getTypes().erasure(point.getVariableElement().asType());
    Named named = point.getVariableElement().getAnnotation(Named.class);
    Set<AnnotationMirror> qualifiers = getBindingQualifiers(point);

    Set<BeanDefinition> candidates = new LinkedHashSet<>();
    BeanDefinition self = context.getBeans().get(type);
    if (self != null) {
      candidates.add(self);
      candidates.addAll(getSubClasses(self));
    } else if (isUnscopedBean(type)) {
      candidates.add(new UnscopedBeanDefinition(type, logger, context));
    }

    return candidates.stream().filter(bean -> !isInterfaceOrAbstractClass(bean.getType()))
        .filter(bean -> {
          if (named != null) {
            Named beanName = MoreTypes.asTypeElement(bean.getType()).getAnnotation(Named.class);
            return beanName != null && beanName.value().equals(named.value());
          }
          return hasQualifiers(bean, qualifiers);
        }).collect(Collectors.toCollection(LinkedHashSet::new));
  }

  /**
   * Returns the type of an unqualified injection point whose type is a parameterized interface or
   * abstract class, with the type variables of the enclosing bean resolved (a field or a
   * constructor parameter declared in a generic superclass gets the type arguments of the bean).
   *
   * @return empty if the point is not such a point, if its type is supplied by a generator, or if
   *         its type still contains type variables; such points keep the legacy resolution
   */
  public Optional<TypeMirror> getParameterizedPointType(TypeMirror parent,
      InjectableVariableDefinition point) {
    TypeMirror declared = point.getVariableElement().asType();
    if (declared.getKind() != TypeKind.DECLARED
        || MoreTypes.asDeclared(declared).getTypeArguments().isEmpty() || isQualified(point)) {
      return Optional.empty();
    }
    return getAbstractPointType(parent, point);
  }

  /**
   * Returns the type of a qualified injection point whose type is an interface or an abstract
   * class, with the type variables of the enclosing bean resolved if it is parameterized.
   *
   * @return empty if the point is not such a point, if its type is supplied by a generator, or if
   *         its type still contains type variables; such points keep the legacy resolution
   */
  public Optional<TypeMirror> getQualifiedAbstractPointType(TypeMirror parent,
      InjectableVariableDefinition point) {
    if (!isQualified(point)) {
      return Optional.empty();
    }
    return getAbstractPointType(parent, point);
  }

  private Optional<TypeMirror> getAbstractPointType(TypeMirror parent,
      InjectableVariableDefinition point) {
    VariableElement variable = point.getVariableElement();
    TypeMirror declared = variable.asType();
    if (declared.getKind() != TypeKind.DECLARED || !isInterfaceOrAbstractClass(declared)
        || parent.getKind() != TypeKind.DECLARED) {
      return Optional.empty();
    }
    BeanDefinition self = context.getBeans().get(types().erasure(declared));
    if (self == null || self.getIocGenerator().isPresent()) {
      return Optional.empty();
    }
    if (MoreTypes.asDeclared(declared).getTypeArguments().isEmpty()) {
      return Optional.of(types().erasure(declared));
    }
    TypeMirror resolved = resolvePointType((DeclaredType) parent, variable);
    if (resolved == null || resolved.getKind() != TypeKind.DECLARED
        || MoreTypes.asDeclared(resolved).getTypeArguments().isEmpty()
        || containsTypeVariable(resolved)) {
      return Optional.empty();
    }
    return Optional.of(resolved);
  }

  private boolean isQualified(InjectableVariableDefinition point) {
    return point.getVariableElement().getAnnotation(Named.class) != null
        || !getBindingQualifiers(point).isEmpty();
  }

  /**
   * Resolves an unqualified parameterized injection point type: the candidates are the bean
   * implementations assignable to it that have the qualifier {@code @Default} (no other qualifier,
   * or an explicit {@code @Default}).
   *
   * @return the matching beans: none means unsatisfied, more than one means ambiguous
   * @see #resolveCandidates(TypeMirror, Set)
   */
  public Set<BeanDefinition> resolveParameterized(TypeMirror pointType) {
    return resolveCandidates(pointType, Collections.emptySet());
  }

  /**
   * Resolves a qualified injection point of an interface or abstract class type: the candidates
   * are the bean implementations assignable to the point type that carry every qualifier of the
   * point, member values included ({@code @Named} by value).
   *
   * @return the matching beans: none means unsatisfied, more than one means ambiguous
   * @see #resolveCandidates(TypeMirror, Set)
   */
  public Set<BeanDefinition> resolveQualified(TypeMirror pointType,
      InjectableVariableDefinition point) {
    Set<AnnotationMirror> qualifiers = getAnnotationMirrors(point).stream()
        .filter(a -> !isOfType(a, Default.class) && !isOfType(a, Any.class))
        .collect(Collectors.toSet());
    return resolveCandidates(pointType, qualifiers);
  }

  /**
   * Selects the non-abstract bean implementations of the point type that are assignable to it,
   * carry the qualifiers (or {@code @Default} when there are none) and are not restricted away by
   * {@code @Typed}. A bean specialized by another candidate is dropped, and among several
   * candidates a single {@code @Alternative} wins.
   */
  private Set<BeanDefinition> resolveCandidates(TypeMirror pointType,
      Set<AnnotationMirror> qualifiers) {
    TypeMirror erased = types().erasure(pointType);
    Set<BeanDefinition> candidates = getSubClasses(context.getBeans().get(erased)).stream()
        .filter(bean -> !isInterfaceOrAbstractClass(bean.getType()))
        .filter(bean -> isAssignable(bean, pointType))
        .filter(bean -> qualifiers.isEmpty() ? hasDefaultQualifier(bean)
            : hasQualifiers(bean, qualifiers))
        .filter(bean -> isTypedFor(bean, erased))
        .collect(Collectors.toCollection(LinkedHashSet::new));

    Set<BeanDefinition> specialized = candidates.stream()
        .filter(bean -> candidates.stream().anyMatch(other -> specializes(other, bean)))
        .collect(Collectors.toSet());
    candidates.removeAll(specialized);

    if (candidates.size() > 1) {
      Set<BeanDefinition> alternatives = candidates.stream().filter(BeanDefinition::isAlternative)
          .collect(Collectors.toCollection(LinkedHashSet::new));
      if (alternatives.size() == 1) {
        return alternatives;
      }
    }
    return candidates;
  }

  private Types types() {
    return context.getGenerationContext().getTypes();
  }

  private TypeMirror resolvePointType(DeclaredType parent, VariableElement variable) {
    Element enclosing = variable.getEnclosingElement();
    try {
      if (enclosing.getKind() == ElementKind.CONSTRUCTOR) {
        ExecutableType constructor = (ExecutableType) types().asMemberOf(parent, enclosing);
        int index = ((ExecutableElement) enclosing).getParameters().indexOf(variable);
        return constructor.getParameterTypes().get(index);
      }
      return types().asMemberOf(parent, variable);
    } catch (IllegalArgumentException e) {
      // the point is not a member of the bean type
      return null;
    }
  }

  private static boolean containsTypeVariable(TypeMirror type) {
    switch (type.getKind()) {
      case TYPEVAR:
        return true;
      case DECLARED:
        return MoreTypes.asDeclared(type).getTypeArguments().stream()
            .anyMatch(BeanOracle::containsTypeVariable);
      case WILDCARD:
        WildcardType wildcard = (WildcardType) type;
        return (wildcard.getExtendsBound() != null
            && containsTypeVariable(wildcard.getExtendsBound()))
            || (wildcard.getSuperBound() != null
                && containsTypeVariable(wildcard.getSuperBound()));
      case ARRAY:
        return containsTypeVariable(((ArrayType) type).getComponentType());
      default:
        return false;
    }
  }

  private boolean isAssignable(BeanDefinition bean, TypeMirror pointType) {
    TypeElement element = MoreTypes.asTypeElement(bean.getType());
    if (!element.getTypeParameters().isEmpty()) {
      // a generic bean class matches through its type variables, e.g. AnyStore<T> for Store<X>
      return true;
    }
    return types().isSubtype(element.asType(), pointType);
  }

  private boolean hasDefaultQualifier(BeanDefinition bean) {
    TypeElement element = MoreTypes.asTypeElement(bean.getType());
    return element.getAnnotation(Default.class) != null
        || TypeUtils.getAllElementQualifierAnnotations(context, element).isEmpty();
  }

  private boolean isTypedFor(BeanDefinition bean, TypeMirror erasedPointType) {
    Typed typed = MoreTypes.asTypeElement(bean.getType()).getAnnotation(Typed.class);
    if (typed == null) {
      return true;
    }
    try {
      typed.value();
      return false;
    } catch (MirroredTypesException e) {
      return e.getTypeMirrors().stream()
          .anyMatch(type -> types().isSameType(types().erasure(type), erasedPointType));
    }
  }

  private boolean specializes(BeanDefinition specializing, BeanDefinition bean) {
    TypeElement element = MoreTypes.asTypeElement(specializing.getType());
    return element.getAnnotation(Specializes.class) != null
        && types().isSameType(types().erasure(element.getSuperclass()), bean.getType());
  }

  private Set<AnnotationMirror> getBindingQualifiers(InjectableVariableDefinition point) {
    return getAnnotationMirrors(point).stream()
        .filter(a -> !isOfType(a, Named.class) && !isOfType(a, Default.class)
            && !isOfType(a, Any.class))
        .collect(Collectors.toSet());
  }

  private static boolean isOfType(AnnotationMirror mirror, Class<?> annotation) {
    return mirror.getAnnotationType().toString().equals(annotation.getCanonicalName());
  }

  // TODO add support to constructor injection points
  private Optional<BeanDefinition> asGenericPoint(TypeMirror parent,
      InjectableVariableDefinition point) {
    if (!point.getVariableElement().getEnclosingElement().getKind().isClass()) {
      return Optional.empty();
    }
    if (!MoreTypes.asDeclared(point.getVariableElement().asType()).getTypeArguments().isEmpty()
        && MoreTypes.asDeclared(point.getVariableElement().asType()).getTypeArguments()
            .size() == 1) {
      Types types = context.getGenerationContext().getTypes();
      DeclaredType declaredType = (DeclaredType) parent;
      TypeMirror asMemberOf = types.asMemberOf(declaredType, point.getVariableElement());
      Set<BeanDefinition> subclasses =
          getSubClasses(types.erasure(point.getVariableElement().asType()));

      for (BeanDefinition sub : subclasses) {
        if (types.isSubtype(sub.getType(), asMemberOf)) {
          return Optional.of(sub);
        }
      }
    }
    return Optional.empty();
  }

  private boolean isUnscopedBean(TypeMirror beanTypeMirror) {
    TypeElement type = MoreTypes.asTypeElement(beanTypeMirror);

    if (type.getKind().isClass() && !type.getModifiers().contains(Modifier.ABSTRACT)
        && type.getModifiers().contains(Modifier.PUBLIC)) {
      Set<ExecutableElement> constructors = ElementFilter.methodsIn(type.getEnclosedElements())
          .stream().filter(elm -> elm.getKind().equals(ElementKind.CONSTRUCTOR))
          .collect(Collectors.toSet());
      if (constructors.isEmpty()) {
        return true;
      }

      if (constructors.stream().filter(elm -> elm.getParameters().isEmpty())
          .filter(elm -> elm.getModifiers().contains(Modifier.PUBLIC)).count() == 1) {
        return true;
      }
    }

    return false;
  }

  private Optional<BeanDefinition> asInterfaceOrAbstractClass(TypeMirror point) {
    Set<BeanDefinition> subclasses = getSubClasses(point);

    Set<BeanDefinition> types = subclasses.stream()
        .filter(bean -> !isInterfaceOrAbstractClass(bean.getType())).collect(Collectors.toSet());
    // Case TheOnlyOneImpl
    if (types.size() == 1) {
      return types.stream().findFirst();
    } else if (types.size() > 1) {
      // Case @Default
      Set<BeanDefinition> maybeDefault = types.stream()
          .filter(
              elm -> MoreTypes.asTypeElement(elm.getType()).getAnnotation(Default.class) != null)
          .collect(Collectors.toSet());
      if (maybeDefault.size() == 1) {
        return maybeDefault.stream().findFirst();
      }
      // Case @Specializes
      Set<BeanDefinition> maybeSpecializes = types.stream().filter(
          elm -> MoreTypes.asTypeElement(elm.getType()).getAnnotation(Specializes.class) != null)
          .collect(Collectors.toSet());
      if (maybeSpecializes.size() == 1) {
        return maybeSpecializes.stream().findFirst();
      }
      // Case @Typed
      Set<BeanDefinition> maybeTyped = types.stream()
          .filter(elm -> MoreTypes.asTypeElement(elm.getType()).getAnnotation(Typed.class) != null)
          .collect(Collectors.toSet());
      if (!maybeTyped.isEmpty()) {
        TypeMirror mirror = context.getGenerationContext().getTypes().erasure(point);
        return Optional.of(context.getBean(mirror));

        /*        for (BeanDefinition typed : maybeTyped) {
          Optional<List<TypeMirror>> annotations = getTypedAnnotationValues(typed.getType());
          if (annotations.isPresent()) {
            if (annotations.get().contains(mirror)) {
              return Optional.of(typed);
            }
          }
        }*/
      }
    }
    return Optional.empty();
  }

  private Optional<List<TypeMirror>> getTypedAnnotationValues(TypeMirror typeMirror) {
    try {
      MoreTypes.asTypeElement(typeMirror).getAnnotation(Typed.class).value();
    } catch (MirroredTypesException e) {
      return Optional.of((List<TypeMirror>) e.getTypeMirrors());
    }
    return Optional.empty();
  }

  private Optional<BeanDefinition> processQualifiers(InjectableVariableDefinition point,
      Set<AnnotationMirror> qualifiers) {
    Set<AnnotationMirror> binding = qualifiers.stream()
        .filter(a -> !isOfType(a, Default.class) && !isOfType(a, Any.class))
        .collect(Collectors.toSet());
    if (binding.isEmpty()) {
      return Optional.empty();
    }
    Set<BeanDefinition> subclasses = getSubClasses(point.getVariableElement().asType());

    return subclasses.stream().filter(bean -> !isInterfaceOrAbstractClass(bean.getType()))
        .filter(bean -> hasQualifiers(bean, binding)).findFirst();
  }

  private boolean hasQualifiers(BeanDefinition bean, Set<AnnotationMirror> qualifiers) {
    TypeElement element = MoreTypes.asTypeElement(bean.getType());
    return qualifiers.stream().allMatch(qualifier -> TypeUtils
        .hasEqualAnnotation(context.getGenerationContext().getElements(), element, qualifier));
  }

  private Optional<BeanDefinition> processName(InjectableVariableDefinition point, Named named) {
    Set<BeanDefinition> subclasses = getSubClasses(point.getVariableElement().asType());
    return subclasses.stream().filter(bean -> !isInterfaceOrAbstractClass(bean.getType()))
        .filter(elm -> (MoreTypes.asTypeElement(elm.getType()).getAnnotation(Named.class) != null
            && MoreTypes.asTypeElement(elm.getType()).getAnnotation(Named.class).value()
                .equals(named.value())))
        .findFirst();
  }

  private Set<BeanDefinition> getSubClasses(TypeMirror point) {
    BeanDefinition type = context.getBean(point);
    return getSubClasses(type);
  }

  private Set<BeanDefinition> getSubClasses(BeanDefinition beanDefinition) {
    Set<BeanDefinition> result = new HashSet<>();
    Queue<BeanDefinition> queue = new LinkedList<>();
    queue.addAll(beanDefinition.getSubclasses());
    while (!queue.isEmpty()) {
      BeanDefinition poll = queue.poll();
      result.add(poll);
      queue.addAll(poll.getSubclasses());
    }
    return result;
  }

  private boolean isInterfaceOrAbstractClass(TypeMirror type) {
    return MoreTypes.asTypeElement(type).getKind().isInterface()
        || MoreTypes.asTypeElement(type).getModifiers().contains(Modifier.ABSTRACT);
  }

  private Set<AnnotationMirror> getAnnotationMirrors(InjectableVariableDefinition point) {
    return point.getVariableElement().getAnnotationMirrors().stream()
        .filter(anno -> anno.getAnnotationType().asElement().getAnnotation(Qualifier.class) != null)
        .collect(Collectors.toSet());
  }
}
