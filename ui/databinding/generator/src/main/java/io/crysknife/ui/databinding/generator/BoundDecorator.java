/*
 * Copyright © 2025 Treblereel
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

import java.util.List;
import java.util.Map;

import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.AnnotationValue;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.ElementFilter;

import com.google.auto.common.MoreTypes;
import io.crysknife.definition.BeanDefinition;
import io.crysknife.definition.VariableDefinition;
import io.crysknife.exception.GenerationException;
import io.crysknife.generator.api.ClassMetaInfo;
import io.crysknife.generator.api.Generator;
import io.crysknife.generator.api.IOCGenerator;
import io.crysknife.generator.api.WiringElementType;
import io.crysknife.generator.context.IOCContext;
import io.crysknife.logger.TreeLogger;
import io.crysknife.ui.databinding.annotation.Bindable;
import io.crysknife.ui.databinding.annotation.Bound;
import io.crysknife.ui.databinding.api.Converter;
import io.crysknife.ui.databinding.api.HasValue;

@Generator(priority = 100)
public class BoundDecorator extends IOCGenerator<VariableDefinition> {

  public BoundDecorator(TreeLogger treeLogger, IOCContext iocContext) {
    super(treeLogger, iocContext);
  }

  @Override
  public void register() {
    iocContext.register(Bound.class, WiringElementType.FIELD_DECORATOR, this);
  }

  @Override
  public void generate(ClassMetaInfo classMetaInfo, VariableDefinition field) {
    VariableElement element = field.getVariableElement();
    String fieldName = element.getSimpleName().toString();

    Bound bound = element.getAnnotation(Bound.class);
    String property = bound.property().isEmpty() ? fieldName : bound.property();

    BeanDefinition parentBean = field.getEnclosingBeanDefinition();
    VariableDefinition binderField = findBinderField(parentBean);
    String binderFieldName = binderField.getVariableElement().getSimpleName().toString();

    TypeMirror erasedFieldType = types.erasure(element.asType());
    boolean isComponentList =
        isAssignableTo(erasedFieldType, "io.crysknife.ui.databinding.api.ComponentList");
    boolean isListComponent = isComponentList
        || isAssignableTo(erasedFieldType, "io.crysknife.ui.databinding.api.ListComponent");
    if (isComponentList) {
      validateRowType(element, fieldName, parentBean);
    }

    if (!isListComponent && !isAssignableTo(erasedFieldType, "elemental2.dom.HTMLElement")
        && !isAssignableTo(erasedFieldType, HasValue.class.getCanonicalName())) {
      throw new GenerationException("@Bound field '" + fieldName + "' in "
          + parentBean.getQualifiedName() + " has type " + element.asType()
          + ": a bound field must be an elemental2 HTMLElement, a ListComponent, a ComponentList"
          + " or implement "
          + HasValue.class.getCanonicalName());
    }

    TypeElement modelType = extractModelType(binderField, parentBean);
    if (modelType != null) {
      validateProperty(modelType, property, fieldName, parentBean);
      if (isListComponent) {
        validateListProperty(modelType, property, fieldName, parentBean);
      }
    }

    TypeElement converter = findConverter(element, parentBean);
    boolean isElement = !isListComponent
        && isAssignableTo(erasedFieldType, "elemental2.dom.HTMLElement");
    if (!bound.onKeyUp() && !isElement) {
      throw new GenerationException("@Bound(onKeyUp = false) on field '" + fieldName + "' in "
          + parentBean.getQualifiedName() + ": onKeyUp applies only to DOM element fields");
    }
    String onKeyUpArg = bound.onKeyUp() ? "" : ", false";
    if (isListComponent) {
      if (converter != null) {
        throw new GenerationException("@Bound field '" + fieldName
            + "' is a list component, converters are not supported for list bindings (in "
            + parentBean.getQualifiedName() + ")");
      }
      classMetaInfo.addToDoInitInstance(() -> String.format(
          "instance.%s.bindList(instance.%s, \"%s\");",
          binderFieldName, fieldName, property));
    } else if (converter != null) {
      String converterFqn = converter.getQualifiedName().toString();
      classMetaInfo.addToDoInitInstance(() -> String.format(
          "instance.%s.bind(instance.%s, \"%s\", new %s()%s);",
          binderFieldName, fieldName, property, converterFqn, onKeyUpArg));
    } else {
      classMetaInfo.addToDoInitInstance(() -> String.format(
          "instance.%s.bind(instance.%s, \"%s\"%s);",
          binderFieldName, fieldName, property, onKeyUpArg));
    }

    // the binder is unbound on destroy by DataBinderDestroyDecorator
  }

  /**
   * A ComponentList creates one row per item, so its row type must be {@code @Dependent}: a
   * normal-scoped or singleton bean would be one instance shared by every row.
   */
  private void validateRowType(VariableElement field, String fieldName, BeanDefinition bean) {
    if (field.asType().getKind() != TypeKind.DECLARED) {
      return;
    }
    List<? extends TypeMirror> args = MoreTypes.asDeclared(field.asType()).getTypeArguments();
    if (args.size() != 2 || args.get(1).getKind() != TypeKind.DECLARED) {
      throw new GenerationException("@Bound ComponentList field '" + fieldName + "' in "
          + bean.getQualifiedName() + " must declare its item and row types,"
          + " e.g. ComponentList<Person, PersonRow>");
    }
    TypeElement row = MoreTypes.asTypeElement(args.get(1));
    for (String scope : new String[] {"jakarta.inject.Singleton",
        "jakarta.enterprise.context.ApplicationScoped"}) {
      TypeElement annotation = elements.getTypeElement(scope);
      if (annotation != null && row.getAnnotationMirrors().stream().anyMatch(
          m -> types.isSameType(m.getAnnotationType(), annotation.asType()))) {
        throw new GenerationException("@Bound ComponentList field '" + fieldName + "' in "
            + bean.getQualifiedName() + ": row type " + row.getQualifiedName()
            + " must be @Dependent, one instance per row, not @" + annotation.getSimpleName());
      }
    }
  }

  private boolean isAssignableTo(TypeMirror type, String qualifiedName) {
    TypeElement target = elements.getTypeElement(qualifiedName);
    return target != null && types.isAssignable(type, types.erasure(target.asType()));
  }

  /**
   * Returns the converter class declared in {@code @Bound(converter = ...)}, or {@code null} when
   * the default ({@link Converter} itself) is used. The converter is instantiated with its no-arg
   * constructor, so it must be a concrete, non-private, non-inner class with a no-arg constructor
   * accessible from the bean (public, or package-private in the same package).
   */
  private TypeElement findConverter(VariableElement field, BeanDefinition parentBean) {
    for (AnnotationMirror mirror : field.getAnnotationMirrors()) {
      TypeElement annotationType = MoreTypes.asTypeElement(mirror.getAnnotationType());
      if (!annotationType.getQualifiedName().contentEquals(Bound.class.getCanonicalName())) {
        continue;
      }
      for (Map.Entry<? extends ExecutableElement, ? extends AnnotationValue> entry : mirror
          .getElementValues().entrySet()) {
        if (!entry.getKey().getSimpleName().contentEquals("converter")) {
          continue;
        }
        Object value = entry.getValue().getValue();
        if (!(value instanceof TypeMirror)) {
          throw new GenerationException("Unresolved converter type " + value + " on @Bound field '"
              + field.getSimpleName() + "' in " + parentBean.getQualifiedName());
        }
        TypeElement converter = MoreTypes.asTypeElement((TypeMirror) value);
        if (converter.getQualifiedName().contentEquals(Converter.class.getCanonicalName())) {
          return null;
        }
        validateConverter(converter, field, parentBean);
        return converter;
      }
    }
    return null;
  }

  private void validateConverter(TypeElement converter, VariableElement field,
      BeanDefinition parentBean) {
    String where = " (@Bound field '" + field.getSimpleName() + "' in "
        + parentBean.getQualifiedName() + ")";
    if (converter.getKind() != ElementKind.CLASS
        || converter.getModifiers().contains(Modifier.ABSTRACT)) {
      throw new GenerationException(
          "Converter " + converter.getQualifiedName() + " must be a concrete class" + where);
    }
    if (converter.getModifiers().contains(Modifier.PRIVATE)) {
      throw new GenerationException(
          "Converter " + converter.getQualifiedName() + " must not be private" + where);
    }
    if (converter.getNestingKind().isNested()
        && !converter.getModifiers().contains(Modifier.STATIC)) {
      throw new GenerationException(
          "Converter " + converter.getQualifiedName() + " must not be an inner class" + where);
    }
    // The generated factory lives in the bean's package.
    boolean samePackage = elements.getPackageOf(converter)
        .equals(elements.getPackageOf(field.getEnclosingElement()));
    boolean hasNoArgConstructor = ElementFilter.constructorsIn(converter.getEnclosedElements())
        .stream().anyMatch(c -> c.getParameters().isEmpty()
            && (c.getModifiers().contains(Modifier.PUBLIC)
                || (samePackage && !c.getModifiers().contains(Modifier.PRIVATE))));
    if (!hasNoArgConstructor) {
      throw new GenerationException("Converter " + converter.getQualifiedName()
          + " must have a no-arg constructor accessible from " + parentBean.getQualifiedName()
          + where);
    }
  }

  private VariableDefinition findBinderField(BeanDefinition bean) {
    return bean.getFields().stream()
        .filter(f -> {
          TypeMirror erasedType = types.erasure(f.getVariableElement().asType());
          return erasedType.toString().equals(
              "io.crysknife.ui.databinding.api.DataBinder");
        })
        .findFirst()
        .orElseThrow(() -> new GenerationException(
            "@Bound field requires @Inject DataBinder<?> field in "
                + bean.getQualifiedName()));
  }

  private TypeElement extractModelType(VariableDefinition binderField,
      BeanDefinition parentBean) {
    TypeMirror binderType = binderField.getVariableElement().asType();
    if (binderType instanceof DeclaredType) {
      List<? extends TypeMirror> typeArgs = ((DeclaredType) binderType).getTypeArguments();
      if (!typeArgs.isEmpty()) {
        TypeMirror modelMirror = typeArgs.get(0);
        if (modelMirror.getKind() == TypeKind.DECLARED) {
          TypeElement modelElement = MoreTypes.asTypeElement(modelMirror);
          if (modelElement.getAnnotation(Bindable.class) == null) {
            throw new GenerationException(
                "DataBinder model type " + modelElement.getQualifiedName()
                    + " must be annotated with @Bindable (in "
                    + parentBean.getQualifiedName() + ")");
          }
          return modelElement;
        }
      }
    }
    return null;
  }

  private void validateProperty(TypeElement modelType, String property,
      String boundFieldName, BeanDefinition parentBean) {
    int dot = property.indexOf('.');
    if (dot >= 0) {
      String head = property.substring(0, dot);
      String tail = property.substring(dot + 1);

      TypeElement nestedType = findPropertyType(modelType, head);
      if (nestedType == null) {
        throw new GenerationException(
            "@Bound field '" + boundFieldName + "' references property '" + head
                + "' which does not exist in " + modelType.getQualifiedName()
                + " (in " + parentBean.getQualifiedName() + ")");
      }
      if (nestedType.getAnnotation(Bindable.class) == null) {
        throw new GenerationException(
            "@Bound field '" + boundFieldName + "' uses dot-notation '"
                + property + "' but " + nestedType.getQualifiedName()
                + " is not @Bindable (in " + parentBean.getQualifiedName() + ")");
      }
      validateProperty(nestedType, tail, boundFieldName, parentBean);
    } else {
      if (!hasProperty(modelType, property)) {
        throw new GenerationException(
            "@Bound field '" + boundFieldName + "' references property '"
                + property + "' which does not exist in "
                + modelType.getQualifiedName()
                + " (in " + parentBean.getQualifiedName() + ")");
      }
    }
  }

  /**
   * A ListComponent re-renders on mutations only if the property is declared as
   * {@code java.util.List}: only those properties are wrapped in an ObservableList by the proxy.
   */
  private void validateListProperty(TypeElement modelType, String property,
      String boundFieldName, BeanDefinition parentBean) {
    TypeElement owner = modelType;
    String leaf = property;
    int dot;
    while ((dot = leaf.indexOf('.')) >= 0) {
      owner = findPropertyType(owner, leaf.substring(0, dot));
      leaf = leaf.substring(dot + 1);
    }
    TypeElement leafType = findPropertyType(owner, leaf);
    if (leafType == null || !leafType.getQualifiedName().contentEquals("java.util.List")) {
      throw new GenerationException("@Bound ListComponent field '" + boundFieldName
          + "' references property '" + property + "' which must be declared as java.util.List"
          + " in " + owner.getQualifiedName() + " (in " + parentBean.getQualifiedName() + ")");
    }
  }

  private boolean hasProperty(TypeElement type, String propertyName) {
    String capitalizedName =
        propertyName.substring(0, 1).toUpperCase() + propertyName.substring(1);
    String setterName = "set" + capitalizedName;

    for (ExecutableElement method : getAllMethods(type)) {
      String name = method.getSimpleName().toString();
      if (name.equals(setterName) && method.getParameters().size() == 1
          && method.getReturnType().getKind() == TypeKind.VOID) {
        return true;
      }
    }
    return false;
  }

  private TypeElement findPropertyType(TypeElement type, String propertyName) {
    String capitalizedName =
        propertyName.substring(0, 1).toUpperCase() + propertyName.substring(1);
    String getterName = "get" + capitalizedName;
    String boolGetterName = "is" + capitalizedName;

    for (ExecutableElement method : getAllMethods(type)) {
      String name = method.getSimpleName().toString();
      if ((name.equals(getterName) || name.equals(boolGetterName))
          && method.getParameters().isEmpty()
          && method.getReturnType().getKind() != TypeKind.VOID) {
        TypeMirror returnType = method.getReturnType();
        if (returnType.getKind() == TypeKind.DECLARED) {
          return MoreTypes.asTypeElement(types.erasure(returnType));
        }
        return null;
      }
    }
    return null;
  }

  private List<ExecutableElement> getAllMethods(TypeElement typeElement) {
    return ElementFilter.methodsIn(elements.getAllMembers(typeElement))
        .stream()
        .filter(m -> !m.getModifiers().contains(Modifier.STATIC))
        .filter(m -> !m.getModifiers().contains(Modifier.PRIVATE))
        .filter(m -> !m.getEnclosingElement().toString().equals("java.lang.Object"))
        .collect(java.util.stream.Collectors.toList());
  }
}
