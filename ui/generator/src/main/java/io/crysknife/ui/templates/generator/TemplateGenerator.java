/*
 * Copyright © 2023 Treblereel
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

package io.crysknife.ui.templates.generator;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.TypeElement;
import javax.lang.model.util.ElementFilter;

import com.google.auto.common.MoreElements;
import com.google.auto.common.MoreTypes;
import com.google.common.base.Supplier;
import elemental2.dom.DomGlobal;
import elemental2.dom.EventListener;
import io.crysknife.client.IsElement;
import io.crysknife.client.Reflect;
import io.crysknife.definition.BeanDefinition;
import io.crysknife.exception.GenerationException;
import io.crysknife.exception.UnableToCompleteException;
import io.crysknife.generator.api.ClassMetaInfo;
import io.crysknife.generator.api.Generator;
import io.crysknife.generator.api.IOCGenerator;
import io.crysknife.generator.api.WiringElementType;
import io.crysknife.generator.context.IOCContext;
import io.crysknife.generator.helpers.FreemarkerTemplateGenerator;
import io.crysknife.logger.TreeLogger;
import io.crysknife.ui.templates.client.EventHandlerHolder;
import io.crysknife.ui.templates.client.EventHandlerRegistration;
import io.crysknife.ui.templates.client.TemplateUtil;
import io.crysknife.ui.templates.client.annotation.Templated;
import io.crysknife.ui.templates.generator.dto.TemplateDefinition;
import io.crysknife.ui.templates.generator.events.EventHandlerTemplatedProcessor;
import io.crysknife.ui.translation.client.annotation.TranslationBundle;
import jsinterop.base.Js;
import org.jboss.gwt.elemento.processor.TemplateSelector;
import org.jboss.gwt.elemento.processor.TypeSimplifier;
import org.jboss.gwt.elemento.processor.context.DataElementInfo;
import org.jboss.gwt.elemento.processor.context.EventHandlerInfo;
import org.jboss.gwt.elemento.processor.context.TemplateContext;
import org.treblereel.j2cl.processors.utils.J2CLUtils;


@Generator(platforms = {"j2cl", "jre"})
public class TemplateGenerator extends IOCGenerator<BeanDefinition> {

    private final TypeElement isElement;
    private final J2CLUtils j2CLUtils;
    private final TemplateValidator templateValidator;
    private final TemplateParser templateParser;
    private final DataFieldGenerator dataFieldGenerator;
    private final DataFieldProcessor dataFieldProcessor;
    private final StylesheetProcessor stylesheetProcessor;
    private final EventHandlerTemplatedProcessor eventHandlerTemplatedProcessor;
    private final TemplateMessages messages;

    private final FreemarkerTemplateGenerator freemarkerTemplateGenerator =
            new FreemarkerTemplateGenerator("ui.ftlh");

    public TemplateGenerator(TreeLogger treeLogger, IOCContext iocContext) {
        super(treeLogger, iocContext);
        this.j2CLUtils = new J2CLUtils(iocContext.getGenerationContext().getProcessingEnvironment());
        TemplatedGeneratorUtils templatedGeneratorUtils = new TemplatedGeneratorUtils(iocContext);

        this.templateValidator = new TemplateValidator(iocContext);
        TemplateMessages messages = new TemplateMessages(iocContext, treeLogger);
        this.messages = messages;
        this.templateParser = new TemplateParser(iocContext, messages);
        this.dataFieldGenerator = new DataFieldGenerator(iocContext, j2CLUtils,
                templatedGeneratorUtils, messages);
        this.dataFieldProcessor = new DataFieldProcessor(iocContext, treeLogger);
        this.stylesheetProcessor = new StylesheetProcessor(iocContext, templatedGeneratorUtils, messages);
        this.eventHandlerTemplatedProcessor =
                new EventHandlerTemplatedProcessor(iocContext, messages);
        this.isElement = iocContext.getGenerationContext().getProcessingEnvironment().getElementUtils()
                .getTypeElement(IsElement.class.getCanonicalName());
    }

    @Override
    public void register() {
        iocContext.register(Templated.class, WiringElementType.CLASS_DECORATOR, this);
        // an event handler may be private, one of a superclass too
        iocContext.registerAnnotationOfPrivateMethods(
                io.crysknife.ui.templates.client.annotation.EventHandler.class);
    }

    @Override
    public void generate(ClassMetaInfo classMetaInfo, BeanDefinition beanDefinition) {

        try {
            templateValidator.validate(MoreTypes.asTypeElement(beanDefinition.getType()));
        } catch (UnableToCompleteException e) {
            throw new GenerationException(e);
        }

        TemplateDefinition templateDefinition =
                new TemplateDefinition(beanDefinition.getSimpleClassName());

        maybeHasNotGetMethod(beanDefinition, templateDefinition);
        classMetaInfo.addToDoCreateInstance(() -> "setAndInitTemplate(instance, interceptor)");
        setAndInitTemplate(classMetaInfo, beanDefinition, templateDefinition);
    }

    private void maybeHasNotGetMethod(BeanDefinition beanDefinition,
                                      TemplateDefinition templateDefinition) {
        if (!hasGetElement(beanDefinition)) {
            Optional<ExecutableElement> executableElement = ElementFilter
                    .methodsIn(isElement.getEnclosedElements()).stream().map(MoreElements::asExecutable)
                    .filter(method -> method.getSimpleName().toString().equals("getElement"))
                    .filter(method -> method.getModifiers().contains(Modifier.DEFAULT)).findFirst();

            if (executableElement.isPresent()) {
                templateDefinition.setInitRootElement(true);
                String mangledName =
                        j2CLUtils.getMethodMangledName(executableElement.get());
                templateDefinition.setRootElementPropertyName(mangledName);
            }
        }
    }

    private void setAndInitTemplate(ClassMetaInfo classMetaInfo, BeanDefinition beanDefinition,
                                    TemplateDefinition templateDefinition) {
        TypeElement type = MoreTypes.asTypeElement(beanDefinition.getType());
        String isElementTypeParameter = templateParser.getIsElementTypeParameter(type.asType());
        Templated templated = type.getAnnotation(Templated.class);

        TemplateContext context = new TemplateContext(TypeSimplifier.packageNameOf(type),
                TypeSimplifier.classNameOf(type), type.toString(), isElementTypeParameter, type.asType());

        TemplateSelector templateSelector = templateParser.getTemplateSelector(type, templated);

        if (templateSelector.inline) {
            context.setTemplateFileName("<inline>");
        } else {
            String fqTemplate =
                    TypeSimplifier.packageNameOf(type).replace('.', '/') + "/" + templateSelector.template;
            context.setTemplateFileName(fqTemplate);
        }

        org.jsoup.nodes.Element root = templateParser.parseTemplate(type, templateSelector);
        context.setRoot(templateParser.createRootElementInfo(root, type.toString()));
        setRootTag(type, isElementTypeParameter, root, templateDefinition);

        List<DataElementInfo> dataElements =
                dataFieldGenerator.discoverDataFields(type, templateSelector, root);
        context.setDataElements(dataFieldProcessor.process(dataElements, context, root));

        List<EventHandlerInfo> eventElements =
                eventHandlerTemplatedProcessor.processEventHandlers(type, context);
        context.setEvents(eventElements);

        context.setStylesheet(stylesheetProcessor.resolveStylesheet(type, templated));

        code(classMetaInfo, beanDefinition, context, templateDefinition, root);

        String source = freemarkerTemplateGenerator.toSource(templateDefinition);
        classMetaInfo.addToBody(() -> source);
        logger.log(TreeLogger.Type.INFO, "Generated templated implementation [" + context.getSubclass()
                + "] for [" + context.getBase() + "]");
    }

    private void code(ClassMetaInfo builder, BeanDefinition beanDefinition,
                      TemplateContext templateContext, TemplateDefinition templateDefinition,
                      org.jsoup.nodes.Element root) {
        addImports(builder);
        stylesheetProcessor.processStylesheet(MoreTypes.asTypeElement(beanDefinition.getType()),
                builder, templateContext, templateDefinition);

        setAttributes(templateContext, templateDefinition);
        setTemplateHtml(templateContext, templateDefinition);

        dataFieldGenerator.generateCode(templateContext, templateDefinition);
        eventHandlerTemplatedProcessor.generateEventCode(beanDefinition, templateContext,
                templateDefinition);
        processI18nKeys(MoreTypes.asTypeElement(beanDefinition.getType()), templateDefinition, root);
        processOnDestroy(builder);
    }

    /**
     * A root created by the generator (the bean has no getElement()) gets the template root's tag,
     * which must fit the element type of {@code IsElement<E>}.
     */
    private void setRootTag(TypeElement type, String isElementTypeParameter,
                            org.jsoup.nodes.Element root, TemplateDefinition templateDefinition) {
        String tag = root.tagName().toLowerCase(java.util.Locale.ROOT);
        templateDefinition.setRootTag(tag);
        if (templateDefinition.isInitRootElement()) {
            Set<String> tags = Elemental2TagMapping.HTML_ELEMENTS.get(isElementTypeParameter);
            if (!tags.isEmpty() && !tags.contains(tag)) {
                throw messages.abort(type,
                        "The template root <%s> does not match IsElement<%s>, expected one of %s",
                        tag, isElementTypeParameter, tags);
            }
        }
    }

    private void addImports(ClassMetaInfo builder) {
        builder.addImport(DomGlobal.class);
        builder.addImport(Js.class);
        builder.addImport(Reflect.class);
        builder.addImport(TemplateUtil.class);
        builder.addImport(EventListener.class);
        builder.addImport(EventHandlerHolder.class);
        builder.addImport(EventHandlerRegistration.class);
    }

    private void setTemplateHtml(TemplateContext templateContext,
                              TemplateDefinition templateDefinition) {
        if (templateContext.getRoot().getInnerHtml() != null
                && !templateContext.getRoot().getInnerHtml().isEmpty()) {
            templateDefinition.setHtml(TemplatedGeneratorUtils
                    .javaStringExpression(templateContext.getRoot().getInnerHtml()));
        }
    }

    private void setAttributes(TemplateContext templateContext,
                               TemplateDefinition templateDefinition) {
        templateContext.getRoot().getAttributes().stream()
                .map(attr -> new io.crysknife.ui.templates.generator.dto.Attribute(attr.getKey(),
                        TemplatedGeneratorUtils.escapeJavaString(attr.getValue())))
                .forEach(a -> templateDefinition.getAttributes().add(a));
    }

    /**
     * Translates elements with a {@code data-i18n-key="Bundle.method"} attribute. The text is set
     * in the fresh copy of the template, before any data field is replaced, so a nested component
     * that uses the same name can never receive it. {@code Bundle} is the simple or the qualified
     * name of a {@code @TranslationBundle} interface.
     */
    private void processI18nKeys(TypeElement type, TemplateDefinition templateDefinition,
                                 org.jsoup.nodes.Element root) {
        org.jsoup.select.Elements i18nElements = root.select("[data-i18n-key]");
        if (i18nElements.isEmpty()) {
            return;
        }

        List<TypeElement> bundleTypes = new ArrayList<>(
                iocContext.getTypeElementsByAnnotation(TranslationBundle.class.getCanonicalName()));
        java.util.Map<String, String> bundleVariables = new java.util.LinkedHashMap<>();
        java.util.Map<String, String> bundleImpls = new java.util.HashMap<>();
        List<String> statements = new ArrayList<>();

        for (org.jsoup.nodes.Element element : i18nElements) {
            String key = element.attr("data-i18n-key");
            int dotIndex = key.lastIndexOf('.');
            if (dotIndex <= 0 || dotIndex == key.length() - 1) {
                throw messages.abort(type,
                        "Invalid data-i18n-key '%s', expected 'BundleName.methodName'", key);
            }
            String bundleName = key.substring(0, dotIndex);
            String methodName = key.substring(dotIndex + 1);
            TypeElement bundleType = findBundle(type, bundleTypes, bundleName, key);
            verifyBundleMethod(type, bundleType, methodName, key);

            String bundleQualified = bundleType.getQualifiedName().toString();
            String variable = bundleVariables.computeIfAbsent(bundleQualified,
                    k -> "_i18n" + bundleVariables.size());
            bundleImpls.put(bundleQualified, io.crysknife.ui.translation.generator
                    .TranslationBundleGenerator.implQualifiedName(bundleType));

            String target;
            if (element == root) {
                target = "instance.getElement()";
            } else {
                String identifier = element.attr("data-field");
                if (identifier.isEmpty()) {
                    identifier = element.attr("id");
                }
                if (identifier.isEmpty()) {
                    throw messages.abort(type,
                            "Element with data-i18n-key='%s' must have a data-field or an id", key);
                }
                target = "((elemental2.dom.Element) TemplateUtil.resolveElement(instance.getElement(), \""
                        + TemplatedGeneratorUtils.escapeJavaString(identifier) + "\"))";
            }
            statements.add(target + ".textContent = " + variable + "." + methodName + "();");
        }

        bundleVariables.forEach((bundle, variable) -> {
            String impl = bundleImpls.get(bundle);
            templateDefinition.getI18n().add(impl + " " + variable + " = new " + impl + "();");
        });
        templateDefinition.getI18n().addAll(statements);
    }

    private TypeElement findBundle(TypeElement type, List<TypeElement> bundleTypes,
                                   String bundleName, String key) {
        List<TypeElement> matches = new ArrayList<>();
        for (TypeElement candidate : bundleTypes) {
            String qualified = candidate.getQualifiedName().toString();
            if (qualified.equals(bundleName) || qualified.endsWith("." + bundleName)) {
                matches.add(candidate);
            }
        }
        if (matches.isEmpty()) {
            throw messages.abort(type, "Unknown @%s %s in data-i18n-key='%s'",
                    TranslationBundle.class.getSimpleName(), bundleName, key);
        }
        if (matches.size() > 1) {
            throw messages.abort(type,
                    "data-i18n-key='%s' matches several @%s interfaces: %s; use the qualified name",
                    key, TranslationBundle.class.getSimpleName(), matches.stream()
                            .map(t -> t.getQualifiedName().toString()).sorted()
                            .collect(java.util.stream.Collectors.joining(", ")));
        }
        return matches.get(0);
    }

    private void verifyBundleMethod(TypeElement type, TypeElement bundleType, String methodName,
                                    String key) {
        for (ExecutableElement method : ElementFilter.methodsIn(bundleType.getEnclosedElements())) {
            if (method.getSimpleName().contentEquals(methodName)) {
                if (!method.getParameters().isEmpty()) {
                    throw messages.abort(type,
                            "data-i18n-key='%s' cannot reference method '%s' with parameters; "
                                    + "inject %s and call it instead",
                            key, methodName, bundleType.getSimpleName());
                }
                return;
            }
        }
        throw messages.abort(type, "No method '%s' on @%s %s (data-i18n-key='%s')", methodName,
                TranslationBundle.class.getSimpleName(), bundleType.getQualifiedName(), key);
    }

    private void processOnDestroy(ClassMetaInfo builder) {
        builder.addToOnDestroy((Supplier<String>) () -> "eventHandlerRegistration.clear(instance);");
    }

    /** Whether the bean or one of its superclasses implements getElement(). */
    private boolean hasGetElement(BeanDefinition beanDefinition) {
        for (TypeElement type = MoreTypes.asTypeElement(beanDefinition.getType()); type != null;
             type = DataFieldGenerator.superclass(type)) {
            boolean declared = ElementFilter.methodsIn(type.getEnclosedElements()).stream()
                    .filter(method -> method.getSimpleName().contentEquals("getElement"))
                    .anyMatch(method -> method.getParameters().isEmpty()
                            && !method.getModifiers().contains(Modifier.ABSTRACT));
            if (declared) {
                return true;
            }
        }
        return false;
    }
}
