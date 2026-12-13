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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.Dependent;
import jakarta.inject.Named;
import jakarta.inject.Singleton;
import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.Modifier;
import javax.lang.model.util.ElementFilter;

import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.FieldAccessExpr;
import com.github.javaparser.ast.expr.MethodCallExpr;
import com.github.javaparser.ast.expr.NameExpr;
import com.github.javaparser.ast.expr.StringLiteralExpr;
import com.github.javaparser.ast.type.ClassOrInterfaceType;
import com.google.auto.common.MoreTypes;
import elemental2.core.Function;
import io.crysknife.client.InstanceFactory;
import io.crysknife.definition.BeanDefinition;
import io.crysknife.definition.InjectableVariableDefinition;
import io.crysknife.definition.InterceptorInfo;
import io.crysknife.exception.GenerationException;
import io.crysknife.generator.api.ClassMetaInfo;
import io.crysknife.generator.api.Generator;
import io.crysknife.generator.api.GeneratorOrder;
import io.crysknife.generator.api.IOCGenerator;
import io.crysknife.generator.api.WiringElementType;
import io.crysknife.generator.context.ExecutionEnv;
import io.crysknife.generator.context.IOCContext;
import io.crysknife.generator.helpers.FreemarkerTemplateGenerator;
import io.crysknife.generator.helpers.PostConstructAnnotationGenerator;
import io.crysknife.generator.helpers.PreDestroyAnnotationGenerator;
import io.crysknife.logger.TreeLogger;
import io.crysknife.util.GenerationUtils;
import io.crysknife.util.TypeUtils;
import jsinterop.annotations.JsProperty;
import jsinterop.annotations.JsType;
import org.treblereel.j2cl.processors.utils.J2CLUtils;


/**
 * @author Dmitrii Tikhomirov Created by treblereel 3/2/19
 */
@Generator(priority = 1)
public class ManagedBeanGenerator extends IOCGenerator<BeanDefinition> {

    private final FreemarkerTemplateGenerator freemarkerTemplateGenerator =
            new FreemarkerTemplateGenerator("managedbean.ftlh");
    private final J2CLUtils j2CLUtils;
    private PreDestroyAnnotationGenerator preDestroyAnnotation =
            new PreDestroyAnnotationGenerator(iocContext);
    private PostConstructAnnotationGenerator postConstructAnnotation =
            new PostConstructAnnotationGenerator(iocContext);

    public ManagedBeanGenerator(TreeLogger treeLogger, IOCContext iocContext) {
        super(treeLogger, iocContext);
        this.j2CLUtils = new J2CLUtils(iocContext.getGenerationContext().getProcessingEnvironment());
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
        Map<String, Object> beanDTO = new HashMap<>();
        List<Dep> fields = new ArrayList<>();

        beanDTO.put("jre",
                iocContext.getGenerationContext().getExecutionEnv().equals(ExecutionEnv.JRE));
        beanDTO.put("package", beanDefinition.getPackageName());
        beanDTO.put("clazz", beanDefinition.getSimpleClassName().replaceAll("\\.", "_"));
        beanDTO.put("bean", beanDefinition.getSimpleClassName());
        beanDTO.put("isDependent", TypeUtils.isDependent(beanDefinition));
        beanDTO.put("imports", classMetaInfo.getImports());
        beanDTO.put("deps", fields);
        beanDTO.put("isProxy", beanDefinition.isProxy());

        constructor(beanDefinition, beanDTO, fields);
        deps(beanDefinition, fields);

        privateMethods(beanDefinition, classMetaInfo, beanDTO);
        fieldDecorators(beanDefinition, classMetaInfo);
        interceptorFieldDecorators(beanDefinition, beanDTO);
        aroundInvokeInterceptors(beanDefinition, beanDTO);
        methodDecorators(beanDefinition, classMetaInfo);
        classDecorators(beanDefinition, classMetaInfo);
        postConstruct(beanDefinition, beanDTO);
        preDestroy(classMetaInfo, beanDefinition);

        beanDTO.put("fields", classMetaInfo.getBodyStatements());
        beanDTO.put("preDestroy", classMetaInfo.getOnDestroy());
        beanDTO.put("doInitInstance", classMetaInfo.getDoInitInstance());
        beanDTO.put("doCreateInstance", classMetaInfo.getDoCreateInstance());
        beanDTO.put("factoryConstructor", classMetaInfo.getFactoryConstructor());

        String source = freemarkerTemplateGenerator.toSource(beanDTO);
        String fileName = TypeUtils.getQualifiedFactoryName(beanDefinition.getType());
        writeJavaFile(fileName, source);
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

    private void privateMethods(BeanDefinition beanDefinition, ClassMetaInfo classMetaInfo,
                                Map<String, Object> root) {
        if (iocContext.getGenerationContext().getExecutionEnv().equals(ExecutionEnv.J2CL)) {
            Set<String> methods = ElementFilter
                    .methodsIn(MoreTypes.asTypeElement(beanDefinition.getType()).getEnclosedElements())
                    .stream().filter(method -> method.getModifiers().contains(Modifier.PRIVATE))
                    .filter(method -> !method.getModifiers().contains(Modifier.NATIVE))
                    .map(j2CLUtils::getMethodMangledName)
                    .collect(Collectors.toSet());
            if (!methods.isEmpty()) {
                classMetaInfo.addImport(JsType.class);
                classMetaInfo.addImport(JsProperty.class);
                classMetaInfo.addImport(Function.class);
                root.put("privateMethods", methods);
            }
        }
    }

    private void interceptorFieldDecorators(BeanDefinition beanDefinition, Map<String, Object> root) {

        if (iocContext.getGenerationContext().getExecutionEnv().equals(ExecutionEnv.J2CL)) {
            List<String> fieldInterceptors = new ArrayList<>();
            root.put("fieldInterceptors", fieldInterceptors);
            beanDefinition.getFields().forEach(fieldPoint -> {
                Expression expr = generationUtils.getFieldAccessorExpression(fieldPoint, "field");
                fieldInterceptors.add(expr.toString());
            });
        }
    }

    private void preDestroy(ClassMetaInfo classMetaInfo, BeanDefinition beanDefinition) {
        Optional<String> preDestroy = preDestroyAnnotation.generate(beanDefinition);
        preDestroy.ifPresent(preDestroyCall -> classMetaInfo.addToOnDestroy(() -> preDestroyCall));
    }

    protected void postConstruct(BeanDefinition beanDefinition, Map<String, Object> root) {
        List<String> postConstruct = new ArrayList<>();
        postConstructAnnotation.execute(postConstruct, beanDefinition);
        root.put("postConstruct", postConstruct);
    }

    protected void classDecorators(BeanDefinition beanDefinition, ClassMetaInfo classMetaInfo) {
        beanDefinition.getDecorators().stream()
                .sorted(GeneratorOrder.COMPARATOR)
                .forEach(g -> g.generate(classMetaInfo, beanDefinition));
    }

    protected void methodDecorators(BeanDefinition beanDefinition, ClassMetaInfo classMetaInfo) {
        beanDefinition.getMethods()
                .forEach(method -> method.getDecorators().stream()
                        .sorted(GeneratorOrder.COMPARATOR)
                        .forEach(decorator -> decorator.generate(classMetaInfo, method)));
    }

    protected void fieldDecorators(BeanDefinition beanDefinition, ClassMetaInfo classMetaInfo) {
        beanDefinition.getFields()
                .forEach(field -> field.getDecorators().stream().sorted(GeneratorOrder.COMPARATOR)
                        .forEach(g -> g.generate(classMetaInfo, field)));
        beanDefinition.getDecoratedFields()
                .forEach(field -> field.getDecorators().stream().sorted(GeneratorOrder.COMPARATOR)
                        .forEach(g -> g.generate(classMetaInfo, field)));
    }

    protected void deps(BeanDefinition beanDefinition, List<Dep> fields) {
        beanDefinition.getFields().stream().map(field -> processField(field, "field"))
                .forEach(fields::add);
    }

    protected void constructor(BeanDefinition beanDefinition, Map<String, Object> root,
                               List<Dep> fields) {
        String params = null;
        if (!beanDefinition.getConstructorParams().isEmpty()) {
            params = beanDefinition.getConstructorParams().stream()
                    .map(p -> "_constructor_" + p.getVariableElement().getSimpleName().toString())
                    .map(f -> "addDependencyConstructor(this." + f + ".get(), deps)")
                    .collect(Collectors.joining(","));

            beanDefinition.getConstructorParams().stream()
                    .map(field -> processField(field, "constructor")).forEach(fields::add);

        }
        root.put("constructorParams", params);
    }

    protected Dep processField(InjectableVariableDefinition fieldPoint, String kind) {
        Dep dependency = new Dep();
        String varName = GenerationUtils.factoryFieldName(fieldPoint, kind);
        dependency.fieldName = varName;
        String typeQualifiedName = generationUtils.getActualQualifiedBeanName(fieldPoint);

        String expression = generateFactoryFieldDeclaration(fieldPoint);
        dependency.call = expression;
        dependency.fqdn = typeQualifiedName;
        return dependency;
    }

    protected String generateFactoryFieldDeclaration(InjectableVariableDefinition fieldPoint) {
        String typeQualifiedName = generationUtils.getActualQualifiedBeanName(fieldPoint);
        ClassOrInterfaceType supplier =
                new ClassOrInterfaceType().setName(Supplier.class.getSimpleName());

        ClassOrInterfaceType type = new ClassOrInterfaceType();
        type.setName(InstanceFactory.class.getSimpleName());
        type.setTypeArguments(new ClassOrInterfaceType().setName(typeQualifiedName));
        supplier.setTypeArguments(type);

        String beanCall;
        if (fieldPoint.getImplementation().isPresent()
                && fieldPoint.getImplementation().get().getIocGenerator().isPresent()) {
            beanCall = fieldPoint.getImplementation().get().getIocGenerator().get()
                    .generateBeanLookupCall(fieldPoint);
        } else if (fieldPoint.getGenerator().isPresent()) {
            beanCall = fieldPoint.getGenerator().get().generateBeanLookupCall(fieldPoint);
        } else {
            beanCall = generateBeanLookupCall(fieldPoint);
        }
        if (beanCall == null) {
            throw new GenerationException("No bean call for " + fieldPoint.getVariableElement().asType());
        }

        return String.format("() -> %s", beanCall);
    }

    /**
     * Each instance of the bean gets its own instance of each of its interceptors (CDI 4.0, 9.2),
     * created with it as a {@code @Dependent} dependency, destroyed with it. In J2CL the chains of
     * the instance call them; in the JRE they are bound to the instance for its AspectJ advice.
     */
    private void aroundInvokeInterceptors(BeanDefinition beanDefinition,
        Map<String, Object> root) {
        Map<ExecutableElement, List<InterceptorInfo>> intercepted =
            beanDefinition.getInterceptedMethods();
        if (intercepted.isEmpty()) {
            return;
        }

        Map<String, String> interceptors = new LinkedHashMap<>();
        intercepted.values().stream().flatMap(List::stream).map(InterceptorInfo::getInterceptorType)
            .map(type -> MoreTypes.asTypeElement(type).getQualifiedName().toString())
            .forEach(fqdn -> interceptors.putIfAbsent(fqdn, "aroundInvoke" + interceptors.size()));

        if (!iocContext.getGenerationContext().getExecutionEnv().equals(ExecutionEnv.J2CL)) {
            root.put("interceptorInstances", interceptors.keySet().stream()
                .map(fqdn -> String.format(
                    "io.crysknife.client.internal.proxy.InterceptorInstances.bind(instance, "
                        + "%1$s.class, addDependencyConstructor(beanManager.lookupBean(%1$s.class), "
                        + "deps))", fqdn))
                .collect(Collectors.toList()));
            return;
        }

        List<String> methodInterceptors = new ArrayList<>();
        interceptors.forEach((fqdn, variable) -> methodInterceptors.add(String.format(
            "final %1$s %2$s = addDependencyConstructor(beanManager.lookupBean(%1$s.class), deps)",
            fqdn, variable)));
        for (Map.Entry<ExecutableElement, List<InterceptorInfo>> entry : intercepted.entrySet()) {
            ExecutableElement method = entry.getKey();
            List<InterceptorInfo> chain = entry.getValue();

            String mangledName = j2CLUtils.getMethodMangledName(method);

            String chainEntries = chain.stream().map(info -> {
                String interceptorFqdn = MoreTypes.asTypeElement(info.getInterceptorType())
                    .getQualifiedName().toString();
                String aroundMethodName = info.getAroundInvokeMethod().getSimpleName().toString();
                return String.format("(ctx) -> %s.%s(ctx)", interceptors.get(interceptorFqdn),
                    aroundMethodName);
            }).collect(Collectors.joining(", "));

            String call = String.format(
                "interceptor.addAroundInvokeInterceptor("
                    + "Reflect.objectProperty(\"%s\", this.instance), "
                    + "java.util.List.of(%s))",
                mangledName, chainEntries);
            methodInterceptors.add(call);
        }
        root.put("methodInterceptors", methodInterceptors);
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
