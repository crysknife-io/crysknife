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

import java.util.List;
import java.util.stream.Collectors;

import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.LambdaExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.ast.expr.StringLiteralExpr;
import com.github.javaparser.ast.expr.ThisExpr;
import com.github.javaparser.ast.stmt.ExpressionStmt;
import io.crysknife.client.Reflect;
import io.crysknife.client.internal.proxy.OnFieldAccessed;
import io.crysknife.definition.BeanDefinition;
import io.crysknife.definition.InjectableVariableDefinition;
import io.crysknife.definition.ProducesBeanDefinition;
import io.crysknife.exception.GenerationException;
import io.crysknife.generator.context.IOCContext;
import io.crysknife.util.GenerationUtils;
import org.treblereel.j2cl.processors.utils.J2CLUtils;

/**
 * Lazy field injection on J2CL: the bean instance is wrapped in a JS {@code Proxy} whose get trap
 * injects a field on its first read, keyed by the name J2CL gives the field.
 */
final class J2clLazyFields {

  private final J2CLUtils j2CLUtils;

  J2clLazyFields(IOCContext iocContext) {
    this.j2CLUtils =
        new J2CLUtils(iocContext.getGenerationContext().getProcessingEnvironment());
  }

  /** One {@code interceptor.addGetPropertyInterceptor(...)} call per injected field. */
  List<String> fieldInterceptors(BeanDefinition beanDefinition) {
    return beanDefinition.getFields().stream().map(field -> interceptor(field).toString())
        .collect(Collectors.toList());
  }

  private Expression interceptor(InjectableVariableDefinition fieldPoint) {
    String varName = GenerationUtils.factoryFieldName(fieldPoint, "field");

    if (fieldPoint.getEnclosingBeanDefinition() instanceof ProducesBeanDefinition) {
      throw new GenerationException(fieldPoint.getVariableElement().getSimpleName().toString());
    }

    String jsFieldName = j2CLUtils.getVariableMangledName(fieldPoint.getVariableElement());
    MethodCallExpr reflect =
        new MethodCallExpr(new NameExpr(Reflect.class.getSimpleName()), "objectProperty")
            .addArgument(new StringLiteralExpr().setString(jsFieldName))
            .addArgument(new FieldAccessExpr(new ThisExpr(), "instance"));

    LambdaExpr lambda = new LambdaExpr();
    lambda.setEnclosingParameters(true);
    lambda.setBody(new ExpressionStmt(
        new MethodCallExpr(new FieldAccessExpr(new ThisExpr(), varName), "get")));

    ObjectCreationExpr onFieldAccessed = new ObjectCreationExpr();
    onFieldAccessed.setType(OnFieldAccessed.class.getSimpleName());
    onFieldAccessed.addArgument(new NameExpr("this"));
    onFieldAccessed.addArgument(new NameExpr("instance"));
    onFieldAccessed.addArgument(lambda);

    return new MethodCallExpr(new NameExpr("interceptor"), "addGetPropertyInterceptor")
        .addArgument(reflect).addArgument(onFieldAccessed);
  }
}
