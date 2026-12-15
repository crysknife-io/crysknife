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
package io.crysknife.platform.j2cl;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.TypeMirror;

import com.github.javaparser.ast.expr.CastExpr;
import com.github.javaparser.ast.expr.EnclosedExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.StringLiteralExpr;
import com.github.javaparser.ast.stmt.ExpressionStmt;
import com.github.javaparser.ast.stmt.Statement;
import com.github.javaparser.ast.type.ClassOrInterfaceType;
import com.google.auto.common.MoreTypes;
import io.crysknife.client.Reflect;
import io.crysknife.generator.context.IOCContext;
import io.crysknife.generator.helpers.FreemarkerTemplateGenerator;
import io.crysknife.platform.MemberAccess;
import io.crysknife.util.TypeUtils;
import jsinterop.base.Js;
import org.treblereel.j2cl.processors.utils.J2CLUtils;

/**
 * Reaches hidden members by the names J2CL gives them in JavaScript: a private method through the
 * native {@code <Bean>Proxy} type of the bean's factory, a member the factory cannot see through
 * {@code goog.reflect.objectProperty}.
 */
public class J2clMemberAccess extends MemberAccess {

  private final FreemarkerTemplateGenerator methodCallTemplate =
      new FreemarkerTemplateGenerator("j2cl/methodcall.ftlh");
  private final J2CLUtils j2CLUtils;

  public J2clMemberAccess(IOCContext iocContext) {
    super(iocContext);
    this.j2CLUtils =
        new J2CLUtils(iocContext.getGenerationContext().getProcessingEnvironment());
  }

  @Override
  public Statement methodCall(TypeMirror parent, ExecutableElement method, Expression... args) {
    if (method.getModifiers().contains(Modifier.PRIVATE)) {
      return privateMethodCall(method, args);
    }
    if (generationUtils.isTheSame(parent, method.getEnclosingElement().asType())) {
      MethodCallExpr result =
          new MethodCallExpr(new NameExpr("instance"), method.getSimpleName().toString());
      for (Expression arg : args) {
        result.addArgument(
            new MethodCallExpr(new NameExpr(Js.class.getCanonicalName()), "uncheckedCast")
                .addArgument(arg));
      }
      return new ExpressionStmt(result);
    }
    if (generationUtils.isAccessible(parent, method)) {
      MethodCallExpr call =
          new MethodCallExpr(new NameExpr("instance"), method.getSimpleName().toString());
      for (Expression arg : args) {
        call.addArgument(arg);
      }
      return new ExpressionStmt(call);
    }
    MethodCallExpr call = new MethodCallExpr(
        new MethodCallExpr(new NameExpr(Js.class.getCanonicalName()),
            "<elemental2.core.Function>uncheckedCast")
                .addArgument(new MethodCallExpr(new NameExpr("elemental2.core.Reflect"), "get")
                    .addArgument("instance")
                    .addArgument(new MethodCallExpr(
                        new NameExpr(Reflect.class.getCanonicalName()), "objectProperty")
                            .addArgument(new StringLiteralExpr()
                                .setString(j2CLUtils.getMethodMangledName(method)))
                            .addArgument("instance"))),
        "bind").addArgument("instance");
    for (Expression arg : args) {
      call.addArgument(arg);
    }
    return new ExpressionStmt(new MethodCallExpr(call, "call"));
  }

  private Statement privateMethodCall(ExecutableElement method, Expression[] args) {
    String mangleName = j2CLUtils.getMethodMangledName(method);
    TypeMirror parent = iocContext.getGenerationContext().getTypes()
        .erasure(method.getEnclosingElement().asType());
    String factoryName = TypeUtils.getQualifiedFactoryName(parent);

    MethodCallExpr bind = new MethodCallExpr(new FieldAccessExpr(new EnclosedExpr(new CastExpr(
        new ClassOrInterfaceType().setName(factoryName + "."
            + MoreTypes.asTypeElement(parent).getSimpleName().toString() + "Proxy"),
        new MethodCallExpr(new NameExpr("jsinterop.base.Js"), "uncheckedCast")
            .addArgument("instance"))),
        mangleName), "bind").addArgument("instance");
    for (Expression arg : args) {
      bind.addArgument(arg);
    }
    return new ExpressionStmt(new MethodCallExpr(bind, "call"));
  }

  @Override
  public String methodCallSource(TypeMirror parent, ExecutableElement method,
      List<String> args) {
    boolean isPrivate = method.getModifiers().contains(Modifier.PRIVATE);
    Map<String, Object> root = new HashMap<>();
    root.put("private", isPrivate);
    root.put("name", isPrivate ? j2CLUtils.getMethodMangledName(method)
        : method.getSimpleName().toString());
    if (!args.isEmpty()) {
      root.put("args", isPrivate ? String.join(",", args)
          : args.stream().map(c -> String.format("jsinterop.base.Js.uncheckedCast(%s)", c))
              .collect(Collectors.joining(",")));
    }
    root.put("parent", parent.toString());
    return methodCallTemplate.toSource(root);
  }

  /** Needs {@code jsinterop.base.Js} and {@code io.crysknife.client.Reflect} imported. */
  @Override
  public String fieldGetSource(VariableElement field, String instance) {
    return "Js.asPropertyMap(" + instance + ").get(" + property(field, instance) + ")";
  }

  @Override
  public String fieldSetSource(VariableElement field, String instance, String value) {
    return "Js.asPropertyMap(" + instance + ").set(" + property(field, instance) + ", " + value
        + ")";
  }

  private String property(VariableElement field, String instance) {
    return "Reflect.objectProperty(\"" + j2CLUtils.getVariableMangledName(field) + "\", " + instance
        + ")";
  }
}
