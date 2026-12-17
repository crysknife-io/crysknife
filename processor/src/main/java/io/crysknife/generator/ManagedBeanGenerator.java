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

package io.crysknife.generator;

import java.util.ArrayList;
import java.util.List;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;
import jakarta.inject.Singleton;
import javax.lang.model.element.AnnotationMirror;

import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.StringLiteralExpr;
import io.crysknife.definition.BeanDefinition;
import io.crysknife.definition.InjectableVariableDefinition;
import io.crysknife.generator.api.ClassMetaInfo;
import io.crysknife.generator.api.Generator;
import io.crysknife.generator.api.IOCGenerator;
import io.crysknife.generator.api.WiringElementType;
import io.crysknife.generator.context.IOCContext;
import io.crysknife.logger.TreeLogger;
import io.crysknife.util.TypeUtils;


/**
 * Generates the factory of every managed bean. What the factory looks like is up to the target
 * platform: this generator hands the bean to the platform's
 * {@link io.crysknife.platform.AbstractBeanFactoryWriter}.
 *
 * @author Dmitrii Tikhomirov Created by treblereel 3/2/19
 */
@Generator(priority = 1)
public class ManagedBeanGenerator extends IOCGenerator<BeanDefinition> {

    public ManagedBeanGenerator(TreeLogger treeLogger, IOCContext iocContext) {
        super(treeLogger, iocContext);
    }

    @Override
    public void register() {
        iocContext.register(jakarta.ejb.Singleton.class, WiringElementType.BEAN, this);
        iocContext.register(Singleton.class, WiringElementType.BEAN, this);
        iocContext.register(ApplicationScoped.class, WiringElementType.BEAN, this);
        iocContext.register(Dependent.class, WiringElementType.BEAN, this);
    }

    @Override
    public void generate(ClassMetaInfo classMetaInfo, BeanDefinition beanDefinition) {
        String source = iocContext.getGenerationContext().getPlatform()
                .beanFactoryWriter(iocContext).write(this, classMetaInfo, beanDefinition);
        writeJavaFile(TypeUtils.getQualifiedFactoryName(beanDefinition.getType()), source);
    }

    public String generateBeanLookupCall(InjectableVariableDefinition fieldPoint) {
        String typeQualifiedName = generationUtils.getActualQualifiedBeanName(fieldPoint);

        MethodCallExpr call = new MethodCallExpr(new NameExpr("beanManager"), "lookupBean")
                .addArgument(new FieldAccessExpr(new NameExpr(typeQualifiedName), "class"));

        if (fieldPoint.getImplementation().isEmpty()) {
            List<AnnotationMirror> qualifiers = new ArrayList<>(
                    TypeUtils.getAllElementQualifierAnnotations(iocContext, fieldPoint.getVariableElement()));
            for (AnnotationMirror qualifier : qualifiers) {
                call.addArgument(generationUtils.createQualifierExpression(qualifier));
            }
            Named named = fieldPoint.getVariableElement().getAnnotation(Named.class);
            if (named != null) {
                call.addArgument(new MethodCallExpr(
                        new NameExpr("io.crysknife.client.internal.QualifierUtil"), "createNamed")
                        .addArgument(new StringLiteralExpr().setString(
                                fieldPoint.getVariableElement().getAnnotation(Named.class).value())));
            }
        }
        return call.toString();
    }

    public static class Dep {
        public String fieldName = "";
        public String fqdn = "";
        public String call;


        public String getFieldName() {
            return fieldName;
        }

        public String getFqdn() {
            return fqdn;
        }

        public String getCall() {
            return call;
        }
    }
}
