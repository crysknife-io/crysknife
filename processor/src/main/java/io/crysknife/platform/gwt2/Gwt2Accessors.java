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

import java.io.IOException;
import java.io.UncheckedIOException;
import java.io.Writer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import javax.annotation.processing.ProcessingEnvironment;
import javax.lang.model.element.Element;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.PackageElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.Types;
import javax.tools.JavaFileObject;

import io.crysknife.generator.helpers.FreemarkerTemplateGenerator;
import io.crysknife.util.TypeSource;

/**
 * The JSNI accessors of the members generated GWT2 code cannot reach from Java: private members
 * and members not visible from the calling package. They are collected during a round and written
 * at its end, one {@code <Type>_JsniAccess} class per declaring type, in that type's package.
 * Every accessor takes the instance and the reference-typed values as {@code Object}, so code in
 * any package can call it, whatever the visibility of the types involved.
 */
public final class Gwt2Accessors {

  private final FreemarkerTemplateGenerator template =
      new FreemarkerTemplateGenerator("gwt2/jsniaccess.ftlh");
  private final ProcessingEnvironment env;
  private final Types types;
  private final Map<String, AccessClass> classes = new LinkedHashMap<>();

  public Gwt2Accessors(ProcessingEnvironment env) {
    this.env = env;
    this.types = env.getTypeUtils();
  }

  /** A call of {@code method} on {@code instance}, e.g. {@code p.Bean_JsniAccess.call_init_0(instance)}. */
  public String call(ExecutableElement method, String instance, List<String> args) {
    AccessClass access = accessClass(method);
    String name = access.names.computeIfAbsent(JsniNames.methodRef(types, method), m -> {
      String accessor = "call_" + method.getSimpleName() + "_" + access.methods++;
      access.accessors.add(methodAccessor(method, accessor));
      return accessor;
    });
    List<String> all = new ArrayList<>();
    all.add(instance);
    all.addAll(args);
    return access.name + "." + name + "(" + String.join(", ", all) + ")";
  }

  /** The static method that reads {@code field}, e.g. {@code p.Bean_JsniAccess.get_dep}. */
  public String getter(VariableElement field) {
    register(field);
    return accessClass(field).name + ".get_" + field.getSimpleName();
  }

  /** The static method that writes {@code field}, e.g. {@code p.Bean_JsniAccess.set_dep}. */
  public String setter(VariableElement field) {
    register(field);
    return accessClass(field).name + ".set_" + field.getSimpleName();
  }

  /** Writes the accessor classes collected so far and forgets them. */
  public void write() {
    for (AccessClass access : classes.values()) {
      Map<String, Object> root = new HashMap<>();
      root.put("package", access.pkg);
      root.put("name", access.simpleName);
      root.put("accessors", access.accessors);
      try {
        JavaFileObject file = env.getFiler().createSourceFile(access.name);
        try (Writer writer = file.openWriter()) {
          writer.write(template.toSource(root));
        }
      } catch (IOException e) {
        throw new UncheckedIOException(e);
      }
    }
    classes.clear();
  }

  private void register(VariableElement field) {
    AccessClass access = accessClass(field);
    access.names.computeIfAbsent(JsniNames.fieldRef(field), f -> {
      String ref = JsniNames.fieldRef(field);
      // a primitive is read and written as itself: as Object, GWT would see a raw JS number
      TypeKind kind = field.asType().getKind();
      String type = kind.isPrimitive() ? TypeSource.of(field.asType()) : "Object";
      boolean unsafeLong = kind == TypeKind.LONG;
      access.accessors.add(new Accessor(unsafeLong, type, "get_" + field.getSimpleName(),
          "Object instance", "return instance." + ref + ";"));
      access.accessors.add(new Accessor(unsafeLong, "void", "set_" + field.getSimpleName(),
          "Object instance, " + type + " value", "instance." + ref + " = value;"));
      return "";
    });
  }

  private Accessor methodAccessor(ExecutableElement method, String name) {
    List<String> params = new ArrayList<>();
    List<String> args = new ArrayList<>();
    params.add("Object instance");
    boolean unsafeLong = false;
    for (int i = 0; i < method.getParameters().size(); i++) {
      TypeMirror type = types.erasure(method.getParameters().get(i).asType());
      unsafeLong |= type.getKind() == TypeKind.LONG;
      params.add((type.getKind().isPrimitive() ? type.toString() : "Object") + " p" + i);
      args.add("p" + i);
    }
    String body = "instance." + JsniNames.methodRef(types, method) + "("
        + String.join(", ", args) + ");";
    return new Accessor(unsafeLong, "void", name, String.join(", ", params), body);
  }

  private AccessClass accessClass(Element member) {
    TypeElement type = (TypeElement) member.getEnclosingElement();
    return classes.computeIfAbsent(JsniNames.typeRef(type), ref -> new AccessClass(type));
  }

  private static final class AccessClass {
    private final String pkg;
    private final String simpleName;
    private final String name;
    /** By JSNI reference: javac hands out new member objects for the same members each round. */
    private final Map<String, String> names = new HashMap<>();
    private final List<Accessor> accessors = new ArrayList<>();
    private int methods;

    private AccessClass(TypeElement type) {
      List<String> simpleNames = new ArrayList<>();
      Element element = type;
      while (element instanceof TypeElement) {
        simpleNames.add(0, element.getSimpleName().toString());
        element = element.getEnclosingElement();
      }
      this.pkg = ((PackageElement) element).getQualifiedName().toString();
      this.simpleName = simpleNames.stream().collect(Collectors.joining("_")) + "_JsniAccess";
      this.name = pkg.isEmpty() ? simpleName : pkg + "." + simpleName;
    }
  }

  /** One {@code public static native} method of an accessor class. */
  public static final class Accessor {
    private final boolean unsafeLong;
    private final String returnType;
    private final String name;
    private final String parameters;
    private final String body;

    private Accessor(boolean unsafeLong, String returnType, String name, String parameters,
        String body) {
      this.unsafeLong = unsafeLong;
      this.returnType = returnType;
      this.name = name;
      this.parameters = parameters;
      this.body = body;
    }

    public boolean isUnsafeLong() {
      return unsafeLong;
    }

    public String getReturnType() {
      return returnType;
    }

    public String getName() {
      return name;
    }

    public String getParameters() {
      return parameters;
    }

    public String getBody() {
      return body;
    }
  }
}
