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


package io.crysknife.generator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.TypeParameterElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.ExecutableType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;

import com.google.auto.common.MoreTypes;
import io.crysknife.annotation.CircularDependency;
import io.crysknife.client.internal.proxy.ProxyBeanFactory;
import io.crysknife.definition.BeanDefinition;
import io.crysknife.generator.api.ClassMetaInfo;
import io.crysknife.generator.api.Generator;
import io.crysknife.generator.api.IOCGenerator;
import io.crysknife.generator.api.WiringElementType;
import io.crysknife.generator.context.ExecutionEnv;
import io.crysknife.generator.context.IOCContext;
import io.crysknife.generator.helpers.FreemarkerTemplateGenerator;
import io.crysknife.logger.TreeLogger;
import io.crysknife.util.TypeUtils;
import org.treblereel.j2cl.processors.utils.J2CLUtils;


/**
 * @author Dmitrii Tikhomirov Created by treblereel 9/30/21
 */
@Generator
public class ProxyGenerator extends IOCGenerator<BeanDefinition> {

    private static List<String> OBJECT_METHODS = new ArrayList<>() {
        {
            add("wait");
            add("finalize");
        }
    };
    private final FreemarkerTemplateGenerator freemarkerTemplateGenerator =
            new FreemarkerTemplateGenerator("proxy.ftlh");

    private final J2CLUtils j2CLUtils;

    public ProxyGenerator(TreeLogger treeLogger, IOCContext iocContext) {
        super(treeLogger, iocContext);
        this.j2CLUtils = new J2CLUtils(iocContext.getGenerationContext().getProcessingEnvironment());
    }

    @Override
    public void register() {
        iocContext.register(CircularDependency.class, WiringElementType.CLASS_DECORATOR, this);
    }

    public void generate(ClassMetaInfo classMetaInfo, BeanDefinition beanDefinition) {
        Map<String, Object> root = new HashMap<>();
        validate(beanDefinition);

        classMetaInfo.addImport(ProxyBeanFactory.class);
        root.put("package", beanDefinition.getPackageName());
        root.put("bean", beanDefinition.getSimpleClassName());

        String nullConstructorParams = null;
        if (!beanDefinition.getConstructorParams().isEmpty()) {
            nullConstructorParams =
                    beanDefinition.getConstructorParams().stream().map(p -> p.getVariableElement().asType())
                            .map(f -> String.format("(%s) null", f.toString())).collect(Collectors.joining(","));

        }
        root.put("nullConstructorParams", nullConstructorParams);

        DeclaredType beanType = MoreTypes.asDeclared(beanDefinition.getType());
        TypeElement beanElement = MoreTypes.asTypeElement(beanType);
        String beanPackage = elements.getPackageOf(beanElement).getQualifiedName().toString();
        Map<String, Method> methods = new LinkedHashMap<>();
        Set<String> bridges = new LinkedHashSet<>();
        boolean finalEqualsOrHashCode = false;
        for (ExecutableElement elm : TypeUtils.getAllMethodsIn(elements, beanElement)) {
            Set<Modifier> modifiers = elm.getModifiers();
            if (isEqualsOrHashCode(elm)) {
                if (modifiers.contains(Modifier.FINAL)) {
                    finalEqualsOrHashCode = true;
                }
                continue;
            }
            if (modifiers.contains(Modifier.STATIC) || modifiers.contains(Modifier.PRIVATE)
                    || modifiers.contains(Modifier.ABSTRACT) || modifiers.contains(Modifier.NATIVE)
                    || modifiers.contains(Modifier.FINAL)
                    || OBJECT_METHODS.contains(elm.getSimpleName().toString())) {
                continue;
            }
            // a protected or package-private method of a superclass in another package cannot be
            // called on the delegate from the proxy, which is in the bean's package
            if (!modifiers.contains(Modifier.PUBLIC) && !beanPackage.equals(elements
                    .getPackageOf(elm.getEnclosingElement()).getQualifiedName().toString())) {
                continue;
            }
            ExecutableType member = (ExecutableType) types.asMemberOf(beanType, elm);
            String signature = elm.getSimpleName() + member.getParameterTypes().stream()
                    .map(t -> types.erasure(t).toString()).collect(Collectors.joining(",", "(", ")"));
            // the bean's own methods come first, so an overridden method is kept once
            if (methods.putIfAbsent(signature, addMethod(elm, member)) == null
                    && elm.getModifiers().contains(Modifier.DEFAULT) && !isErasureOf(elm, member)) {
                bridges.add(j2CLUtils.getMethodMangledName(elm));
            }
        }
        root.put("delegateEquals", !finalEqualsOrHashCode);
        root.put("methods", methods.values());
        boolean jre = iocContext.getGenerationContext().getExecutionEnv().equals(ExecutionEnv.JRE);
        root.put("bridges", jre ? Collections.emptySet() : bridges);

        String source = freemarkerTemplateGenerator.toSource(root);
        classMetaInfo.addToBody(() -> source);
    }

    private void validate(BeanDefinition beanDefinition) {
        System.out.println("Validating " + beanDefinition.getType());
    }

    private static boolean isEqualsOrHashCode(ExecutableElement elm) {
        String name = elm.getSimpleName().toString();
        List<? extends VariableElement> params = elm.getParameters();
        return (name.equals("hashCode") && params.isEmpty()) || (name.equals("equals")
                && params.size() == 1 && params.get(0).asType().toString().equals("java.lang.Object"));
    }

    private Method addMethod(ExecutableElement elm, ExecutableType member) {
        Method method = new Method();
        method.name = elm.getSimpleName().toString();
        method.typeParameters = elm.getTypeParameters().isEmpty() ? ""
                : elm.getTypeParameters().stream().map(this::typeParameter)
                        .collect(Collectors.joining(", ", "<", "> "));
        method.returnType = member.getReturnType().toString();
        method.isVoid = member.getReturnType().getKind().equals(TypeKind.VOID);
        List<? extends VariableElement> params = elm.getParameters();
        List<String> parameters = new ArrayList<>();
        for (int i = 0; i < params.size(); i++) {
            parameters.add(member.getParameterTypes().get(i) + " " + params.get(i).getSimpleName());
        }
        method.parameters = String.join(", ", parameters);
        method.parametersNames = params.stream().map(p -> p.getSimpleName().toString())
                .collect(Collectors.joining(", "));
        method.thrownTypes = member.getThrownTypes().isEmpty() ? ""
                : member.getThrownTypes().stream().map(TypeMirror::toString)
                        .collect(Collectors.joining(", ", " throws ", ""));
        return method;
    }

    private String typeParameter(TypeParameterElement parameter) {
        List<String> bounds = parameter.getBounds().stream().map(TypeMirror::toString)
                .filter(b -> !b.equals("java.lang.Object")).collect(Collectors.toList());
        return parameter.getSimpleName() + (bounds.isEmpty() ? "" : " extends " + String.join(" & ", bounds));
    }

    public static class Method {
        private String name;
        private boolean isVoid;
        private String returnType;
        private String parameters;

        private String parametersNames;
        private String typeParameters;
        private String thrownTypes;

        public String getTypeParameters() {
            return typeParameters;
        }

        public String getThrownTypes() {
            return thrownTypes;
        }

        public String getName() {
            return name;
        }

        public String getReturnType() {
            return returnType;
        }

        public String getParameters() {
            return parameters;
        }

        public String getParametersNames() {
            return parametersNames;
        }

        public boolean isIsVoid() {
            return isVoid;
        }
    }

    /**
     * Whether the proxy's override of {@code method}, with the types of {@code member}, has the
     * erased signature of the method itself. If not, J2CL names the override differently from the
     * inherited default method, and the proxy needs a bridge for the latter.
     */
    private boolean isErasureOf(ExecutableElement method, ExecutableType member) {
        if (!types.isSameType(types.erasure(method.getReturnType()),
                types.erasure(member.getReturnType()))) {
            return false;
        }
        List<? extends VariableElement> params = method.getParameters();
        for (int i = 0; i < params.size(); i++) {
            if (!types.isSameType(types.erasure(params.get(i).asType()),
                    types.erasure(member.getParameterTypes().get(i)))) {
                return false;
            }
        }
        return true;
    }
}
