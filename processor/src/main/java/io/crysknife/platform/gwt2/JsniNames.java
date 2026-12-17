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
package io.crysknife.platform.gwt2;

import java.util.stream.Collectors;

import javax.lang.model.element.Element;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.PackageElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.ArrayType;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.Types;

/**
 * The names GWT's JSNI uses for Java members: a member reference names its type with dots, as in
 * the source ({@code @p.Outer.Inner::v}), and a parameter list is a JNI descriptor of the erased
 * parameter types, with {@code $} for nested types ({@code (J[ILp/Outer;)}).
 */
public final class JsniNames {

  private JsniNames() {}

  /** The source name of a type, e.g. {@code p.Outer.Inner}. */
  public static String typeRef(TypeElement type) {
    return type.getQualifiedName().toString();
  }

  /** The JNI descriptor of the erased parameter types, e.g. {@code (J[ILp/Outer;)}. */
  public static String descriptor(Types types, ExecutableElement method) {
    return method.getParameters().stream()
        .map(p -> descriptor(types, types.erasure(p.asType())))
        .collect(Collectors.joining("", "(", ")"));
  }

  /** E.g. {@code @p.Outer.Inner::v}. */
  public static String fieldRef(VariableElement field) {
    return "@" + typeRef((TypeElement) field.getEnclosingElement()) + "::" + field.getSimpleName();
  }

  /** E.g. {@code @p.Bean::init(I)}. */
  public static String methodRef(Types types, ExecutableElement method) {
    return "@" + typeRef((TypeElement) method.getEnclosingElement()) + "::"
        + method.getSimpleName() + descriptor(types, method);
  }

  private static String descriptor(Types types, TypeMirror type) {
    switch (type.getKind()) {
      case BOOLEAN:
        return "Z";
      case BYTE:
        return "B";
      case CHAR:
        return "C";
      case SHORT:
        return "S";
      case INT:
        return "I";
      case LONG:
        return "J";
      case FLOAT:
        return "F";
      case DOUBLE:
        return "D";
      case ARRAY:
        return "[" + descriptor(types, types.erasure(((ArrayType) type).getComponentType()));
      case DECLARED:
        return "L" + binaryPath((TypeElement) ((DeclaredType) type).asElement()) + ";";
      default:
        throw new IllegalArgumentException("No JSNI descriptor for " + type);
    }
  }

  /** E.g. {@code p/Outer$Inner}. */
  private static String binaryPath(TypeElement type) {
    String name = type.getSimpleName().toString();
    Element enclosing = type.getEnclosingElement();
    while (enclosing instanceof TypeElement) {
      name = enclosing.getSimpleName() + "$" + name;
      enclosing = enclosing.getEnclosingElement();
    }
    String pkg = ((PackageElement) enclosing).getQualifiedName().toString();
    return pkg.isEmpty() ? name : pkg.replace('.', '/') + "/" + name;
  }
}
