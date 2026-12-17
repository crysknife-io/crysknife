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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import jakarta.annotation.Priority;
import jakarta.enterprise.event.Observes;
import jakarta.enterprise.inject.Default;
import jakarta.inject.Named;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.PrimitiveType;
import javax.lang.model.type.TypeMirror;

import com.github.javaparser.ast.expr.StringLiteralExpr;
import com.google.auto.common.MoreElements;
import io.crysknife.client.internal.QualifierUtil;
import io.crysknife.client.internal.event.EventManager;
import io.crysknife.client.internal.event.ObserverRegistry;
import io.crysknife.definition.MethodDefinition;
import io.crysknife.exception.GenerationException;
import io.crysknife.generator.api.ClassMetaInfo;
import io.crysknife.generator.api.Generator;
import io.crysknife.generator.api.IOCGenerator;
import io.crysknife.generator.api.WiringElementType;
import io.crysknife.generator.context.IOCContext;
import io.crysknife.generator.helpers.FreemarkerTemplateGenerator;
import io.crysknife.generator.helpers.MethodCallGenerator;
import io.crysknife.logger.TreeLogger;
import io.crysknife.util.TypeUtils;


/**
 * @author Dmitrii Tikhomirov Created by treblereel 4/5/19
 */
@Generator(priority = 1000)
public class ObservesGenerator extends IOCGenerator<MethodDefinition> {

    private final FreemarkerTemplateGenerator freemarkerTemplateSubscribeGenerator =
            new FreemarkerTemplateGenerator("common/observes/subscribe.ftlh");

    private final FreemarkerTemplateGenerator freemarkerTemplateConstructorSubscribeGenerator =
            new FreemarkerTemplateGenerator("common/observes/constructorSubscribe.ftlh");

    private final FreemarkerTemplateGenerator freemarkerTemplateConsumereGenerator =
            new FreemarkerTemplateGenerator("common/observes/consumer.ftlh");

    private final FreemarkerTemplateGenerator freemarkerTemplateDependentObserverGenerator =
            new FreemarkerTemplateGenerator("common/observes/dependentObserver.ftlh");

    private final FreemarkerTemplateGenerator freemarkerTemplateOnDestroyGenerator =
            new FreemarkerTemplateGenerator("common/observes/onDestroy.ftlh");

    private final MethodCallGenerator methodCallGenerator = new MethodCallGenerator(iocContext);

    public ObservesGenerator(TreeLogger logger, IOCContext iocContext) {
        super(logger, iocContext);
    }

    @Override
    public void register() {
        iocContext.register(Observes.class, WiringElementType.PARAMETER, this);
    }

    public void generate(ClassMetaInfo classMetaInfo, MethodDefinition methodDefinition) {
        validate(methodDefinition);

        classMetaInfo.addImport(EventManager.class);

        boolean isDependent = TypeUtils.isDependent(methodDefinition.getBeanDefinition());

        VariableElement parameter = methodDefinition.getExecutableElement().getParameters().get(0);
        String consumer = getConsumer(methodDefinition.getExecutableElement(), parameter);
        TypeMirror targetType =
                iocContext.getGenerationContext().getTypes().erasure(parameter.asType());
        String target = targetType.toString();
        // the instanceof check of the subscription also matches interfaces, without reflection
        String instanceOf = targetType.getKind().isPrimitive()
                ? iocContext.getGenerationContext().getTypes()
                        .boxedClass((PrimitiveType) targetType).getQualifiedName().toString()
                : target;

        String call = methodCallGenerator.generate(methodDefinition.getBeanDefinition().getType(),
                methodDefinition.getExecutableElement(), List.of("(" + target + ") _event_"));

        String bean = iocContext.getGenerationContext().getTypes()
                .erasure(methodDefinition.getBeanDefinition().getType()).toString();
        if (isDependent) {
            addDependentObserver(classMetaInfo, bean, consumer, call);
        } else {
            addConsumerField(classMetaInfo, target, consumer, call);
        }
        addToOnDestroy(classMetaInfo, target, isDependent);
        String qualifiers = getQualifiers(parameter);
        Priority priority = parameter.getAnnotation(Priority.class);
        int order = priority != null ? priority.value() : ObserverRegistry.DEFAULT_PRIORITY;
        doInitInstance(classMetaInfo, target, instanceOf, qualifiers, order, consumer, isDependent,
                bean);

    }

    private void validate(MethodDefinition methodDefinition) {
        ExecutableElement method = methodDefinition.getExecutableElement();

        if (method.getParameters().size() > 1) {
            throw new GenerationException("Method annotated with @Observes must contain only one param "
                    + method.getEnclosingElement() + " " + method);
        }

        if (method.getModifiers().contains(Modifier.STATIC)) {
            throw new GenerationException("Method annotated with @Observes must be non-static "
                    + method.getEnclosingElement() + " " + method);
        }
    }

    private String getConsumer(ExecutableElement beanDefinition, VariableElement parameter) {
        TypeMirror parameterTypeMirror =
                iocContext.getGenerationContext().getTypes().erasure(parameter.asType());

        String consumer = parameter.getEnclosingElement().getSimpleName().toString() + "_"
                + parameterTypeMirror.toString().replaceAll("\\.", "_") + "_"
                + MoreElements.asType(beanDefinition.getEnclosingElement()).getQualifiedName().toString()
                .replaceAll("\\.", "_");
        return consumer;
    }

    private void addConsumerField(ClassMetaInfo classMetaInfo, String target, String consumer,
                                  String call) {
        Map<String, Object> root = new HashMap<>();
        root.put("target", target);
        root.put("consumer", consumer);
        root.put("call", call);

        String source = freemarkerTemplateConsumereGenerator.toSource(root);
        classMetaInfo.addToBody(() -> source);
    }

    private void addDependentObserver(ClassMetaInfo classMetaInfo, String bean, String consumer,
                                      String call) {
        Map<String, Object> root = new HashMap<>();
        root.put("bean", bean);
        root.put("consumer", consumer);
        root.put("call", call);

        String source = freemarkerTemplateDependentObserverGenerator.toSource(root);
        classMetaInfo.addToBody(() -> source);
    }

    private void addToOnDestroy(ClassMetaInfo classMetaInfo, String target, boolean isDependent) {
        Map<String, Object> root = new HashMap<>();
        root.put("target", target);
        root.put("isDependent", isDependent);

        String source = freemarkerTemplateOnDestroyGenerator.toSource(root);
        classMetaInfo.addToOnDestroy(() -> source);
    }

    /**
     * @return the source of the array of the observer qualifiers declared on the event parameter
     */
    private String getQualifiers(VariableElement parameter) {
        List<String> qualifiers = new ArrayList<>();
        TypeUtils.getAllElementQualifierAnnotations(iocContext, parameter)
                .forEach(qualifier -> qualifiers
                        .add(generationUtils.createQualifierExpression(qualifier).toString()));
        Named named = parameter.getAnnotation(Named.class);
        if (named != null) {
            qualifiers.add(QualifierUtil.class.getCanonicalName() + ".createNamed("
                    + new StringLiteralExpr().setString(named.value()) + ")");
        }
        if (parameter.getAnnotation(Default.class) != null) {
            qualifiers.add(QualifierUtil.class.getCanonicalName() + ".DEFAULT_ANNOTATION");
        }
        return "new java.lang.annotation.Annotation[] {" + String.join(", ", qualifiers) + "}";
    }

    private void doInitInstance(ClassMetaInfo classMetaInfo, String target, String instanceOf,
                                String qualifiers, int priority, String consumer,
                                boolean isDependent, String bean) {
        Map<String, Object> root = new HashMap<>();
        root.put("target", target);
        root.put("instanceOf", instanceOf);
        root.put("qualifiers", qualifiers);
        root.put("priority", String.valueOf(priority));
        root.put("consumer", consumer);
        root.put("isDependent", isDependent);
        root.put("bean", bean);

        String source = freemarkerTemplateSubscribeGenerator.toSource(root);
        classMetaInfo.addToDoInitInstance(() -> source);
        if (!isDependent) {
            String constructorSource = freemarkerTemplateConstructorSubscribeGenerator.toSource(root);
            classMetaInfo.addToFactoryConstructor(() -> constructorSource);
        }
    }
}
