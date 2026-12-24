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

package io.crysknife.util;

import java.util.List;
import java.util.stream.Collectors;

import javax.lang.model.element.TypeElement;
import javax.lang.model.type.ArrayType;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.IntersectionType;
import javax.lang.model.type.NoType;
import javax.lang.model.type.PrimitiveType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.type.TypeVariable;
import javax.lang.model.type.UnionType;
import javax.lang.model.type.WildcardType;
import javax.lang.model.util.SimpleTypeVisitor14;
import javax.lang.model.util.Types;

/**
 * Java source of a type, for generated code: type arguments, wildcards, arrays, nested types and
 * type variables as declared, without type-use annotations. {@code TypeMirror.toString()} keeps
 * them, and on JDK 21 writes two of them with a comma between ({@code java.lang.@NotNull,@Size
 * String}), which does not compile; a constraint such as {@code @NotNull} on a parameter is a
 * type-use annotation.
 */
public final class TypeSource {

  private static final Visitor VISITOR = new Visitor();

  private TypeSource() {}

  /** The type as it is, type arguments and type variables included. */
  public static String of(TypeMirror type) {
    return type.accept(VISITOR, null);
  }

  /** The erasure of the type, e.g. for a class literal or a raw cast. */
  public static String erasure(Types types, TypeMirror type) {
    return of(types.erasure(type));
  }

  private static final class Visitor extends SimpleTypeVisitor14<String, Void> {

    /** An error type (a class generated later in the round) or a type no signature has. */
    @Override
    protected String defaultAction(TypeMirror type, Void unused) {
      return type.toString();
    }

    @Override
    public String visitPrimitive(PrimitiveType type, Void unused) {
      return type.getKind().name().toLowerCase(java.util.Locale.ROOT);
    }

    @Override
    public String visitNoType(NoType type, Void unused) {
      return type.getKind() == TypeKind.VOID ? "void" : type.toString();
    }

    @Override
    public String visitArray(ArrayType type, Void unused) {
      return of(type.getComponentType()) + "[]";
    }

    @Override
    public String visitDeclared(DeclaredType type, Void unused) {
      TypeElement element = (TypeElement) type.asElement();
      TypeMirror enclosing = type.getEnclosingType();
      // an inner class of a parameterized type is named through it: Outer<String>.Inner
      String name = enclosing.getKind() == TypeKind.DECLARED
          ? of(enclosing) + "." + element.getSimpleName()
          : element.getQualifiedName().toString();
      if (name.isEmpty()) {
        // a local or anonymous class: no generated code names one
        return type.toString();
      }
      List<? extends TypeMirror> arguments = type.getTypeArguments();
      return arguments.isEmpty() ? name
          : name + arguments.stream().map(TypeSource::of).collect(Collectors.joining(", ", "<", ">"));
    }

    @Override
    public String visitTypeVariable(TypeVariable type, Void unused) {
      return type.asElement().getSimpleName().toString();
    }

    @Override
    public String visitWildcard(WildcardType type, Void unused) {
      if (type.getExtendsBound() != null) {
        return "? extends " + of(type.getExtendsBound());
      }
      if (type.getSuperBound() != null) {
        return "? super " + of(type.getSuperBound());
      }
      return "?";
    }

    @Override
    public String visitIntersection(IntersectionType type, Void unused) {
      return type.getBounds().stream().map(TypeSource::of).collect(Collectors.joining(" & "));
    }

    @Override
    public String visitUnion(UnionType type, Void unused) {
      return type.getAlternatives().stream().map(TypeSource::of)
          .collect(Collectors.joining(" | "));
    }
  }
}
