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

package io.crysknife.util;

import java.lang.reflect.Method;
import java.util.List;
import java.util.stream.Collectors;

import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.AnnotationValue;
import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.PackageElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.TypeParameterElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.ArrayType;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.ElementFilter;

import com.github.javaparser.ast.Modifier;
import com.github.javaparser.ast.NodeList;
import com.github.javaparser.ast.body.BodyDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.Parameter;
import com.github.javaparser.ast.expr.AssignExpr;
import com.github.javaparser.ast.expr.CastExpr;
import com.github.javaparser.ast.expr.EnclosedExpr;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.LambdaExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.ast.expr.StringLiteralExpr;
import com.github.javaparser.ast.expr.ThisExpr;
import com.github.javaparser.ast.expr.VariableDeclarationExpr;
import com.github.javaparser.ast.stmt.BlockStmt;
import com.github.javaparser.ast.stmt.CatchClause;
import com.github.javaparser.ast.stmt.ExpressionStmt;
import com.github.javaparser.ast.stmt.ReturnStmt;
import com.github.javaparser.ast.stmt.Statement;
import com.github.javaparser.ast.stmt.ThrowStmt;
import com.github.javaparser.ast.stmt.TryStmt;
import com.github.javaparser.ast.type.ClassOrInterfaceType;
import com.google.auto.common.MoreElements;
import com.google.auto.common.MoreTypes;
import io.crysknife.client.Reflect;
import io.crysknife.client.internal.QualifierUtil;
import io.crysknife.client.internal.SimpleInstanceFactoryImpl;
import io.crysknife.client.internal.proxy.OnFieldAccessed;
import io.crysknife.definition.BeanDefinition;
import io.crysknife.definition.InjectableVariableDefinition;
import io.crysknife.definition.ProducesBeanDefinition;
import io.crysknife.exception.GenerationException;
import io.crysknife.generator.context.ExecutionEnv;
import io.crysknife.generator.context.IOCContext;
import jsinterop.base.Js;
import org.apache.commons.lang3.reflect.MethodUtils;
import org.treblereel.j2cl.processors.utils.J2CLUtils;

/**
 * @author Dmitrii Tikhomirov Created by treblereel 8/19/21
 */
public class GenerationUtils {

  private final IOCContext context;
  private final J2CLUtils j2CLUtils;

  public GenerationUtils(IOCContext context) {
    this.context = context;
    this.j2CLUtils = new J2CLUtils(context.getGenerationContext().getProcessingEnvironment());
  }

  public TypeMirror asMemberOf(DeclaredType containing, Element element) {
    return context.getGenerationContext().getTypes().asMemberOf(containing, element);
  }

  public String getActualQualifiedBeanName(InjectableVariableDefinition fieldPoint) {
    if (fieldPoint.getOverrideType().isPresent()) {
      return MoreTypes.asTypeElement(fieldPoint.getOverrideType().get()).getQualifiedName()
          .toString();
    }
    String typeQualifiedName;
    if (!MoreTypes.asTypeElement(fieldPoint.getVariableElement().asType()).getTypeParameters()
        .isEmpty()) {
      List<? extends TypeParameterElement> params =
          MoreTypes.asTypeElement(fieldPoint.getVariableElement().asType()).getTypeParameters();

      typeQualifiedName = context.getGenerationContext().getTypes()
          .erasure(fieldPoint.getVariableElement().asType()).toString();
      if (fieldPoint.getImplementation().isPresent()) {
        if (params.get(0).getKind().equals(ElementKind.TYPE_PARAMETER)) {
          typeQualifiedName = fieldPoint.getImplementation().get().getQualifiedName();
        }
      }
    } else if (context.getGenerationContext().getTypes().isSameType(
        fieldPoint.getVariableElement().asType(),
        fieldPoint.getImplementation().orElse(fieldPoint.getEnclosingBeanDefinition()).getType())) {
      typeQualifiedName = fieldPoint.getVariableElement().asType().toString();
    } else {
      if (fieldPoint.getImplementation().isPresent()) {
        typeQualifiedName = fieldPoint.getImplementation().get().getQualifiedName();
      } else {
        typeQualifiedName = fieldPoint.getVariableElement().asType().toString();
      }
    }
    return typeQualifiedName;
  }

  public Expression getFieldAccessCallExpr(BeanDefinition beanDefinition, VariableElement field) {
    if (!field.getModifiers().contains(javax.lang.model.element.Modifier.PRIVATE)) {
      if (isTheSame(beanDefinition.getType(), field.getEnclosingElement().asType())) {
        return new FieldAccessExpr(new NameExpr("instance"), field.getSimpleName().toString());
      }
    }
    return new MethodCallExpr(
        new MethodCallExpr(new NameExpr(Js.class.getSimpleName()), "asPropertyMap")
            .addArgument("instance"),
        "get").addArgument(
            new MethodCallExpr(new NameExpr(Reflect.class.getSimpleName()), "objectProperty")
                .addArgument(
                    new StringLiteralExpr().setString(j2CLUtils.getVariableMangledName(field)))
                .addArgument("instance"));
  }

  public boolean isTheSame(TypeMirror parent, TypeMirror child) {
    parent = context.getGenerationContext().getTypes().erasure(parent);
    child = context.getGenerationContext().getTypes().erasure(child);
    return context.getGenerationContext().getTypes().isSameType(parent, child);
  }

  public boolean isAssignableFrom(TypeMirror typeMirror, Class<?> targetClass) {
    return isAssignableFrom(typeMirror, context.getGenerationContext().getElements()
        .getTypeElement(targetClass.getCanonicalName()));
  }

  public boolean isAssignableFrom(TypeMirror typeMirror, TypeElement targetClass) {
    return context.getGenerationContext().getTypes().isAssignable(typeMirror,
        context.getGenerationContext().getTypes().getDeclaredType(targetClass));
  }

  public Expression createQualifierExpression(AnnotationMirror qualifier) {

    ObjectCreationExpr annotation = new ObjectCreationExpr();
    annotation
        .setType(new ClassOrInterfaceType().setName(qualifier.getAnnotationType().toString()));

    NodeList<BodyDeclaration<?>> anonymousClassBody = new NodeList<>();

    MethodDeclaration annotationType = new MethodDeclaration();
    annotationType.setModifiers(Modifier.Keyword.PUBLIC);
    annotationType.setName("annotationType");
    annotationType.setType(
        new ClassOrInterfaceType().setName("Class<? extends java.lang.annotation.Annotation>"));
    annotationType.getBody().get().addAndGetStatement(
        new ReturnStmt(new NameExpr(qualifier.getAnnotationType().toString() + ".class")));
    anonymousClassBody.add(annotationType);

    // every member must be implemented, so default values are included
    TypeUtils.getMembersWithValues(qualifier).forEach((member, value) -> {
      MethodDeclaration memberDeclaration = new MethodDeclaration();
      memberDeclaration.setModifiers(Modifier.Keyword.PUBLIC);
      memberDeclaration.setName(member.getSimpleName().toString());
      memberDeclaration
          .setType(new ClassOrInterfaceType().setName(member.getReturnType().toString()));
      memberDeclaration.getBody().get().addAndGetStatement(
          new ReturnStmt(new NameExpr(annotationValueToSource(member.getReturnType(), value))));
      anonymousClassBody.add(memberDeclaration);
    });

    annotation.setAnonymousClassBody(anonymousClassBody);

    return annotation;
  }

  private String annotationValueToSource(TypeMirror type, AnnotationValue value) {
    if (value.getValue() instanceof VariableElement) {
      // enum constant, qualified because the anonymous class does not import the enum
      return context.getGenerationContext().getTypes().erasure(type) + "."
          + ((VariableElement) value.getValue()).getSimpleName();
    }
    if (type.getKind() != TypeKind.ARRAY) {
      // javac renders constants and class literals as Java source
      return value.toString();
    }
    TypeMirror component = ((ArrayType) type).getComponentType();
    List<? extends AnnotationValue> values = (List<? extends AnnotationValue>) value.getValue();
    return "new " + context.getGenerationContext().getTypes().erasure(component) + "[] {"
        + values.stream().map(v -> annotationValueToSource(component, v))
            .collect(Collectors.joining(", "))
        + "}";
  }

  /**
   * Creates the statement registering, for a qualifier with members, the function that renders
   * its member values. The runtime compares qualifiers by these values without reflection.
   */
  public Expression createQualifierMembersRegistration(TypeElement qualifier) {
    String type = qualifier.getQualifiedName().toString();
    String cast = "((" + type + ") a)";
    String members = ElementFilter.methodsIn(qualifier.getEnclosedElements()).stream()
        .map(member -> {
          String call = cast + "." + member.getSimpleName() + "()";
          String rendered = member.getReturnType().getKind() == TypeKind.ARRAY
              ? "java.util.Arrays.toString(" + call + ")"
              : "String.valueOf(" + call + ")";
          return "\"" + member.getSimpleName() + "=\" + " + rendered;
        }).collect(Collectors.joining(" + \", \" + "));
    return new MethodCallExpr(new NameExpr(QualifierUtil.class.getCanonicalName()),
        "registerMembers").addArgument(new NameExpr(type + ".class"))
            .addArgument(new NameExpr("a -> " + members));
  }

  public Expression wrapCallInstanceImpl(Expression call) {
    LambdaExpr lambda = new LambdaExpr();
    lambda.setEnclosingParameters(true);
    lambda.setBody(new ExpressionStmt(call));
    return new ObjectCreationExpr().setType(SimpleInstanceFactoryImpl.class.getCanonicalName())
        .addArgument(call);
  }

  public Statement generateMethodCall(TypeMirror parent, ExecutableElement method,
      Expression... args) {
    if (method.getModifiers().contains(javax.lang.model.element.Modifier.PRIVATE)) {
      if (context.getGenerationContext().getExecutionEnv().equals(ExecutionEnv.JRE)) {
        return generatePrivateJREMethodCall(method, args);
      }

      if (context.getGenerationContext().getExecutionEnv().equals(ExecutionEnv.J2CL)) {
        return generatePrivateJ2CLMethodCall(method, args);
      }

      throw new GenerationException("Private method calls aren't supported for GWT2");
    } else {
      if (isTheSame(parent, method.getEnclosingElement().asType())
          || context.getGenerationContext().getExecutionEnv().equals(ExecutionEnv.JRE)) {
        MethodCallExpr result =
            new MethodCallExpr(new NameExpr("instance"), method.getSimpleName().toString());
        for (Expression arg : args) {
          result.addArgument(
              new MethodCallExpr(new NameExpr(Js.class.getCanonicalName()), "uncheckedCast")
                  .addArgument(arg));
        }
        return new ExpressionStmt(result);
      } else if (isAccessible(parent, method)) {
        MethodCallExpr call =
            new MethodCallExpr(new NameExpr("instance"), method.getSimpleName().toString());
        for (Expression arg : args) {
          call.addArgument(arg);
        }
        return new ExpressionStmt(call);
      } else {

        MethodCallExpr call =
            new MethodCallExpr(
                new MethodCallExpr(new NameExpr(Js.class.getCanonicalName()),
                    "<elemental2.core.Function>uncheckedCast").addArgument(

                        new MethodCallExpr(new NameExpr("elemental2.core.Reflect"), "get")
                            .addArgument("instance").addArgument(
                                new MethodCallExpr(new NameExpr(Reflect.class.getCanonicalName()),
                                    "objectProperty")
                                        .addArgument(new StringLiteralExpr().setString(
                                            j2CLUtils.getMethodMangledName(method)))
                                        .addArgument("instance"))),
                "bind").addArgument("instance");

        for (Expression arg : args) {
          call.addArgument(arg);
        }
        return new ExpressionStmt(new MethodCallExpr(call, "call"));
      }
    }
  }

  private TryStmt generatePrivateJREMethodCall(ExecutableElement method, Expression[] args) {
    ThrowStmt throwStmt = new ThrowStmt(new ObjectCreationExpr()
        .setType(new ClassOrInterfaceType().setName("Error")).addArgument("e"));

    TryStmt ts = new TryStmt();
    BlockStmt blockStmt = new BlockStmt();


    MethodCallExpr getDeclaredMethod =
        new MethodCallExpr(new NameExpr(MethodUtils.class.getCanonicalName()), "getMatchingMethod");
    getDeclaredMethod.addArgument(method.getEnclosingElement().toString() + ".class");
    getDeclaredMethod.addArgument(new StringLiteralExpr().setString(method.getSimpleName().toString()));

    method.getParameters().forEach(param -> {
      getDeclaredMethod.addArgument(param.asType().toString() + ".class");
    });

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
    CatchClause catchClause1 = new CatchClause().setParameter(
        new Parameter().setType(new ClassOrInterfaceType().setName("Exception")).setName("e"));
    catchClause1.getBody().addAndGetStatement(throwStmt);
    ts.getCatchClauses().add(catchClause1);
    ts.setTryBlock(blockStmt);

    return ts;
  }

  private Statement generatePrivateJ2CLMethodCall(ExecutableElement method, Expression[] args) {
    String mangleName = j2CLUtils.getMethodMangledName(method);
    TypeMirror parent =
        context.getGenerationContext().getTypes().erasure(method.getEnclosingElement().asType());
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

  public boolean isAccessible(TypeMirror caller, ExecutableElement method) {
    TypeMirror methodEnclosingElement = method.getEnclosingElement().asType();

    if (!context.getGenerationContext().getTypes().isAssignable(erase(caller),
        erase(methodEnclosingElement))) {
      return false;
    }

    if (method.getModifiers().contains(javax.lang.model.element.Modifier.PUBLIC)) {
      return true;
    }

    if (method.getModifiers().contains(javax.lang.model.element.Modifier.PRIVATE)) {
      return false;
    }

    PackageElement methodPackageElement = MoreElements.getPackage(method);
    PackageElement callerElement = MoreElements.getPackage(MoreTypes.asTypeElement(caller));

    return callerElement.equals(methodPackageElement);
  }

  public TypeMirror erase(TypeMirror mirror) {
    return context.getGenerationContext().getTypes().erasure(mirror);
  }

  /**
   * The factory field holding the supplier of an injection point: {@code _field_name}, or for a
   * field declared in a superclass {@code _field_Parent_name}, since a subclass may declare a field
   * of the same name.
   */
  public static String factoryFieldName(InjectableVariableDefinition fieldPoint, String kind) {
    javax.lang.model.element.VariableElement variable = fieldPoint.getVariableElement();
    String name = variable.getSimpleName().toString();
    if (kind.equals("field") && fieldPoint.getEnclosingBeanDefinition() != null) {
      TypeElement declaring = (TypeElement) variable.getEnclosingElement();
      TypeElement bean = MoreTypes.asTypeElement(fieldPoint.getEnclosingBeanDefinition().getType());
      if (!declaring.getQualifiedName().contentEquals(bean.getQualifiedName())) {
        name = declaring.getQualifiedName().toString().replace('.', '_') + "_" + name;
      }
    }
    return "_" + kind + "_" + name;
  }

  public Expression getFieldAccessorExpression(InjectableVariableDefinition fieldPoint,
      String kind) {

    String varName = factoryFieldName(fieldPoint, kind);

    if (fieldPoint.getEnclosingBeanDefinition() instanceof ProducesBeanDefinition) {
      throw new GenerationException(fieldPoint.getVariableElement().getSimpleName().toString());
    }

    if (kind.equals("constructor")) {
      return new MethodCallExpr(
          new MethodCallExpr(new FieldAccessExpr(new ThisExpr(), varName), "get"), "getInstance");
    }

    String jsFieldName =
        j2CLUtils.getVariableMangledName(fieldPoint.getVariableElement());
    MethodCallExpr reflect =
        new MethodCallExpr(new NameExpr(Reflect.class.getSimpleName()), "objectProperty")
            .addArgument(new StringLiteralExpr().setString(jsFieldName))
            .addArgument(new FieldAccessExpr(new ThisExpr(), "instance"));

    LambdaExpr lambda = new LambdaExpr();
    lambda.setEnclosingParameters(true);
    lambda.setBody(new ExpressionStmt(
        new MethodCallExpr(new FieldAccessExpr(new ThisExpr(), varName), "get")));

    ObjectCreationExpr onFieldAccessedCreationExpr = new ObjectCreationExpr();
    onFieldAccessedCreationExpr.setType(OnFieldAccessed.class.getSimpleName());
    onFieldAccessedCreationExpr.addArgument(new NameExpr("this"));
    onFieldAccessedCreationExpr.addArgument(new NameExpr("instance"));
    onFieldAccessedCreationExpr.addArgument(lambda);

    return new MethodCallExpr(new NameExpr("interceptor"), "addGetPropertyInterceptor")
        .addArgument(reflect).addArgument(onFieldAccessedCreationExpr);
  }
}
