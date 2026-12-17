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

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.TypeMirror;

import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.stmt.ExpressionStmt;
import com.github.javaparser.ast.stmt.Statement;
import io.crysknife.generator.context.IOCContext;
import io.crysknife.generator.helpers.FreemarkerTemplateGenerator;
import io.crysknife.platform.MemberAccess;
import jsinterop.base.Js;

/**
 * Method calls on GWT2: in plain Java where Java can reach the method, otherwise through a JSNI
 * accessor of {@link Gwt2Accessors}.
 */
public class Gwt2MemberAccess extends MemberAccess {

  private final FreemarkerTemplateGenerator methodCallTemplate =
      new FreemarkerTemplateGenerator("gwt2/methodcall.ftlh");
  private final Gwt2Accessors accessors;

  public Gwt2MemberAccess(IOCContext iocContext, Gwt2Accessors accessors) {
    super(iocContext);
    this.accessors = accessors;
  }

  @Override
  public Statement methodCall(TypeMirror parent, ExecutableElement method, Expression... args) {
    if (method.getModifiers().contains(Modifier.PRIVATE)) {
      return accessorCall(method, args);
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
    return accessorCall(method, args);
  }

  @Override
  public String methodCallSource(TypeMirror parent, ExecutableElement method,
      List<String> args) {
    Map<String, Object> root = new HashMap<>();
    if (method.getModifiers().contains(Modifier.PRIVATE)
        || !generationUtils.isAccessible(parent, method)) {
      root.put("accessor", accessors.call(method, "instance", args));
    } else {
      root.put("name", method.getSimpleName().toString());
      if (!args.isEmpty()) {
        root.put("args",
            args.stream().map(c -> String.format("jsinterop.base.Js.uncheckedCast(%s)", c))
                .collect(Collectors.joining(",")));
      }
    }
    return methodCallTemplate.toSource(root);
  }

  private Statement accessorCall(ExecutableElement method, Expression[] args) {
    List<String> sources =
        Arrays.stream(args).map(Expression::toString).collect(Collectors.toList());
    return StaticJavaParser.parseStatement(accessors.call(method, "instance", sources) + ";");
  }

  /** A JSNI accessor: it also keeps the field, which GWT would prune if Java never touched it. */
  @Override
  public String fieldGetSource(VariableElement field, String instance) {
    return accessors.getter(field) + "(" + instance + ")";
  }

  @Override
  public String fieldSetSource(VariableElement field, String instance, String value) {
    return accessors.setter(field) + "(" + instance + ", " + value + ")";
  }
}
