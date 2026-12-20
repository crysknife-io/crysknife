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
package io.crysknife.platform.jre;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.TypeMirror;

import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.expr.AssignExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.ast.expr.StringLiteralExpr;
import com.github.javaparser.ast.expr.VariableDeclarationExpr;
import com.github.javaparser.ast.stmt.BlockStmt;
import com.github.javaparser.ast.stmt.CatchClause;
import com.github.javaparser.ast.stmt.ExpressionStmt;
import com.github.javaparser.ast.stmt.Statement;
import com.github.javaparser.ast.stmt.ThrowStmt;
import com.github.javaparser.ast.stmt.TryStmt;
import com.github.javaparser.ast.type.ClassOrInterfaceType;
import io.crysknife.generator.context.IOCContext;
import io.crysknife.generator.helpers.FreemarkerTemplateGenerator;
import io.crysknife.platform.MemberAccess;
import io.crysknife.util.TypeUtils;
import jsinterop.base.Js;
import org.apache.commons.lang3.reflect.MethodUtils;
import org.treblereel.j2cl.processors.utils.J2CLUtils;

/** Reaches private members through reflection; every other member is called directly. */
public class JreMemberAccess extends MemberAccess {

  private final FreemarkerTemplateGenerator methodCallTemplate =
      new FreemarkerTemplateGenerator("jre/methodcall.ftlh");

  public JreMemberAccess(IOCContext iocContext) {
    super(iocContext);
  }

  @Override
  public Statement methodCall(TypeMirror parent, ExecutableElement method, Expression... args) {
    if (method.getModifiers().contains(Modifier.PRIVATE)) {
      return privateMethodCall(method, args);
    }
    MethodCallExpr result =
        new MethodCallExpr(new NameExpr("instance"), method.getSimpleName().toString());
    for (Expression arg : args) {
      result.addArgument(
          new MethodCallExpr(new NameExpr(Js.class.getCanonicalName()), "uncheckedCast")
              .addArgument(arg));
    }
    return new ExpressionStmt(result);
  }

  private TryStmt privateMethodCall(ExecutableElement method, Expression[] args) {
    ThrowStmt throwStmt = new ThrowStmt(new ObjectCreationExpr()
        .setType(new ClassOrInterfaceType().setName("Error")).addArgument("e"));

    TryStmt ts = new TryStmt();
    BlockStmt blockStmt = new BlockStmt();

    MethodCallExpr getDeclaredMethod =
        new MethodCallExpr(new NameExpr(MethodUtils.class.getCanonicalName()), "getMatchingMethod");
    getDeclaredMethod.addArgument(method.getEnclosingElement().toString() + ".class");
    getDeclaredMethod
        .addArgument(new StringLiteralExpr().setString(method.getSimpleName().toString()));
    method.getParameters()
        .forEach(param -> getDeclaredMethod.addArgument(
            TypeUtils.classLiteral(iocContext.getGenerationContext().getTypes(), param.asType())));

    blockStmt.addAndGetStatement(new AssignExpr()
        .setTarget(new VariableDeclarationExpr(
            new ClassOrInterfaceType().setName(Method.class.getCanonicalName()), "method"))
        .setValue(getDeclaredMethod));
    blockStmt.addAndGetStatement(
        new MethodCallExpr(new NameExpr("method"), "setAccessible").addArgument("true"));
    MethodCallExpr invoke =
        new MethodCallExpr(new NameExpr("method"), "invoke").addArgument("instance");
    for (Expression arg : args) {
      invoke.addArgument(arg);
    }
    blockStmt.addAndGetStatement(invoke);

    CatchClause catchClause = new CatchClause().setParameter(
        new Parameter().setType(new ClassOrInterfaceType().setName("Exception")).setName("e"));
    catchClause.getBody().addAndGetStatement(throwStmt);
    ts.getCatchClauses().add(catchClause);
    ts.setTryBlock(blockStmt);
    return ts;
  }

  @Override
  public String methodCallSource(TypeMirror parent, ExecutableElement method,
      List<String> args) {
    Map<String, Object> root = new HashMap<>();
    root.put("private", method.getModifiers().contains(Modifier.PRIVATE));
    root.put("name", method.getSimpleName().toString());
    if (!args.isEmpty()) {
      root.put("args", String.join(", ", args));
    }
    root.put("parent", parent.toString());
    return methodCallTemplate.toSource(root);
  }

  /** The J2CL source, so templates read the same on the JRE; needs {@code jsinterop.base.Js} and {@code io.crysknife.client.Reflect} imported. */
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
    return "Reflect.objectProperty(\"" + new J2CLUtils(iocContext.getGenerationContext().getProcessingEnvironment()).getVariableMangledName(field) + "\", " + instance
        + ")";
  }
}
