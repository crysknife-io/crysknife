/*
 * Copyright © 2026 Treblereel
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

package io.crysknife.ui.translation.generator;

import java.io.IOException;
import java.net.URI;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import jakarta.inject.Inject;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.Modifier;
import javax.lang.model.element.TypeElement;
import javax.tools.FileObject;
import javax.tools.StandardLocation;

import com.github.javaparser.ast.NodeList;
import com.github.javaparser.ast.body.BodyDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.expr.ObjectCreationExpr;
import com.github.javaparser.ast.stmt.ReturnStmt;
import com.github.javaparser.ast.type.ClassOrInterfaceType;
import com.google.auto.common.MoreTypes;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.crysknife.client.InstanceFactory;
import io.crysknife.definition.BeanDefinition;
import io.crysknife.definition.InjectableVariableDefinition;
import io.crysknife.exception.GenerationException;
import io.crysknife.generator.api.ClassMetaInfo;
import io.crysknife.generator.api.Generator;
import io.crysknife.generator.api.IOCGenerator;
import io.crysknife.generator.api.WiringElementType;
import io.crysknife.generator.context.IOCContext;
import io.crysknife.logger.TreeLogger;
import io.crysknife.ui.translation.client.annotation.TranslationBundle;
import io.crysknife.ui.translation.client.annotation.TranslationKey;
import io.crysknife.util.TypeSource;

/**
 * Derived from GWT3-processor TranslationBundleGenerator, adapted for Crysknife.
 */
@Generator(priority = 100002, platforms = {"j2cl", "jre", "gwt2"})
public class TranslationBundleGenerator extends IOCGenerator<BeanDefinition> {

  /** One backend per platform name; the keys are the {@code platforms} declared above. */
  static final Map<String, Function<IOCContext, TranslationBackend>> BACKENDS =
      Map.of("j2cl", J2clTranslationBackend::new, "jre", J2clTranslationBackend::new,
          "gwt2", Gwt2TranslationBackend::new);

  private final TranslationBackend backend;

  // Global across all bundles: locale -> (key -> translatedValue)
  private final Map<String, Map<String, String>> localeMapping = new LinkedHashMap<>();
  // Global: locale -> qualified key -> the file the translation came from
  private final Map<String, Map<String, String>> origins = new LinkedHashMap<>();
  private boolean afterExecuted = false;

  public TranslationBundleGenerator(TreeLogger treeLogger, IOCContext iocContext) {
    super(treeLogger, iocContext);
    this.backend = BACKENDS.get(iocContext.getGenerationContext().getPlatform().name())
        .apply(iocContext);
  }

  @Override
  public void register() {
    Set<TypeElement> bundles = iocContext.getTypeElementsByAnnotation(
        TranslationBundle.class.getCanonicalName());

    for (TypeElement bundle : bundles) {
      iocContext.register(Inject.class, bundle, WiringElementType.BEAN, this);
    }
  }

  @Override
  public void generate(ClassMetaInfo classMetaInfo, BeanDefinition beanDefinition) {
    TypeElement bundleInterface = MoreTypes.asTypeElement(beanDefinition.getType());
    List<ExecutableElement> methods = collectAndValidateMethods(bundleInterface);
    checkMessageVariables(bundleInterface, methods);

    backend.generate(bundleInterface, methods);
    processBundles(bundleInterface, methods);
  }

  @Override
  public void after() {
    if (afterExecuted) {
      return;
    }
    afterExecuted = true;
    backend.after(localeMapping, origins);
  }

  /**
   * Qualified name of the generated implementation, a top-level class in the bundle's package:
   * {@code pkg.MsgsImpl}, or {@code pkg.Outer_MsgsImpl} for a nested {@code pkg.Outer.Msgs}.
   */
  public static String implQualifiedName(TypeElement bundle) {
    String pkg = io.crysknife.util.TypeUtils.getPackageName(bundle);
    String impl = io.crysknife.util.TypeUtils.getFlatName(bundle) + "Impl";
    return pkg.isEmpty() ? impl : pkg + "." + impl;
  }



  @Override
  public String generateBeanLookupCall(InjectableVariableDefinition fieldPoint) {
    String interfaceName = generationUtils.getActualQualifiedBeanName(fieldPoint);
    String implName = implQualifiedName(
        MoreTypes.asTypeElement(generationUtils.erase(fieldPoint.getVariableElement().asType())));

    ClassOrInterfaceType type = new ClassOrInterfaceType();
    type.setName(InstanceFactory.class.getCanonicalName());
    type.setTypeArguments(new ClassOrInterfaceType().setName(interfaceName));

    NodeList<BodyDeclaration<?>> body = new NodeList<>();

    MethodDeclaration getInstance = new MethodDeclaration();
    getInstance.setModifiers(com.github.javaparser.ast.Modifier.Keyword.PUBLIC);
    getInstance.setName("getInstance");
    getInstance.addAnnotation(Override.class);
    getInstance.setType(new ClassOrInterfaceType().setName(interfaceName));
    getInstance.getBody().get()
        .addAndGetStatement(new ReturnStmt(
            new ObjectCreationExpr()
                .setType(new ClassOrInterfaceType().setName(implName))));
    body.add(getInstance);

    return new ObjectCreationExpr().setType(type).setAnonymousClassBody(body).toString();
  }

  // --- Validation ---

  private List<ExecutableElement> collectAndValidateMethods(TypeElement bundleInterface) {
    checkBean(bundleInterface);
    List<ExecutableElement> methods = new ArrayList<>();
    for (javax.lang.model.element.Element enclosed : bundleInterface.getEnclosedElements()) {
      if (enclosed.getKind() == ElementKind.METHOD) {
        ExecutableElement method = (ExecutableElement) enclosed;
        if (method.getAnnotation(TranslationKey.class) != null) {
          checkMethod(method);
          methods.add(method);
        }
      }
    }
    return methods;
  }

  private void checkBean(TypeElement element) {
    if (element.getKind() != ElementKind.INTERFACE) {
      throw new GenerationException(
          "@TranslationBundle target " + element.getQualifiedName()
              + " must be a public interface");
    }
    if (!element.getModifiers().contains(Modifier.PUBLIC)) {
      throw new GenerationException(
          "@TranslationBundle target " + element.getQualifiedName()
              + " must be a public interface");
    }
  }

  private void checkMethod(ExecutableElement method) {
    if (!method.getModifiers().contains(Modifier.PUBLIC)
        || !method.getModifiers().contains(Modifier.ABSTRACT)) {
      throw new GenerationException(
          "@TranslationKey method " + method.getSimpleName()
              + " must be public and abstract");
    }
    if (method.isDefault()) {
      throw new GenerationException(
          "@TranslationKey method " + method.getSimpleName()
              + " must be public and abstract");
    }
    String stringType = String.class.getCanonicalName();
    for (javax.lang.model.element.VariableElement param : method.getParameters()) {
      if (!TypeSource.of(param.asType()).equals(stringType)) {
        throw new GenerationException(
            "@TranslationKey method " + method.getSimpleName()
                + ": all parameters must be String, but found " + param.asType());
      }
    }
    TranslationKey annotation = method.getAnnotation(TranslationKey.class);
    validatePlaceholders(method, annotation);
  }

  private void validatePlaceholders(ExecutableElement method, TranslationKey annotation) {
    List<String> placeholders = TranslationBackend.placeholders(annotation.defaultValue());
    List<String> paramNames = method.getParameters().stream()
        .map(p -> p.getSimpleName().toString())
        .collect(Collectors.toList());

    if (placeholders.size() != paramNames.size()) {
      throw new GenerationException(
          "@TranslationKey method " + method.getSimpleName()
              + ": placeholders must match method parameters. Found " + placeholders.size()
              + " placeholders but " + paramNames.size() + " parameters");
    }
    for (String ph : placeholders) {
      if (TranslationBackend.parameterOf(method, ph) == null) {
        throw new GenerationException(
            "@TranslationKey method " + method.getSimpleName()
                + ": placeholder {$" + ph + "} has no matching parameter");
      }
    }
  }





  private void checkMessageVariables(TypeElement bundle, List<ExecutableElement> methods) {
    Map<String, String> keys = new LinkedHashMap<>();
    for (ExecutableElement method : methods) {
      String key = TranslationBackend.messageKey(bundle, method);
      String previous = keys.put(TranslationBackend.messageVariable(key), key);
      if (previous != null && !previous.equals(key)) {
        throw new GenerationException("@TranslationBundle " + bundle.getQualifiedName()
            + ": the keys " + previous.substring(previous.lastIndexOf('.') + 1) + " and "
            + key.substring(key.lastIndexOf('.') + 1)
            + " give one message variable; rename one of them");
      }
    }
  }







  // --- Resource Bundle Discovery ---

  private void processBundles(TypeElement bundleInterface, List<ExecutableElement> methods) {
    TranslationBundle bundleAnnotation = bundleInterface.getAnnotation(TranslationBundle.class);
    String bundleName = bundleAnnotation.value();
    if (bundleName.equals("<auto>") || bundleName.isEmpty()) {
      bundleName = bundleInterface.getSimpleName().toString();
    }
    String bundleQualifiedName = bundleInterface.getQualifiedName().toString();

    try {
      URI sourceUri = getSourceFileUri(bundleInterface);
      if (sourceUri == null) {
        return;
      }
      Path sourceDir = Paths.get(sourceUri).getParent();
      if (sourceDir == null || !Files.isDirectory(sourceDir)) {
        return;
      }

      try (DirectoryStream<Path> stream = Files.newDirectoryStream(sourceDir)) {
        for (Path file : stream) {
          String fileName = file.getFileName().toString();
          if (isBundleFile(fileName, bundleName)) {
            String locale = extractLocale(fileName, bundleName);
            if (fileName.endsWith(".properties")) {
              loadPropertiesBundle(file, locale, bundleQualifiedName);
            } else if (fileName.endsWith(".json")) {
              loadJsonBundle(file, locale, bundleQualifiedName);
            }
          }
        }
      }
    } catch (IOException e) {
      throw new GenerationException("Failed to process bundles for " + bundleInterface, e);
    }
  }

  private URI getSourceFileUri(TypeElement element) {
    String pkg = elements.getPackageOf(element).getQualifiedName().toString();
    // a nested bundle lives in the source file of its top-level class
    TypeElement topLevel = element;
    while (topLevel.getEnclosingElement() instanceof TypeElement) {
      topLevel = (TypeElement) topLevel.getEnclosingElement();
    }
    String simpleName = topLevel.getSimpleName().toString() + ".java";
    try {
      FileObject resource = iocContext.getGenerationContext().getProcessingEnvironment()
          .getFiler().getResource(StandardLocation.SOURCE_PATH, pkg, simpleName);
      return resource.toUri();
    } catch (IOException e) {
      return null;
    }
  }

  /**
   * Whether a file is a translation of the bundle: {@code Messages.properties} or
   * {@code Messages_ru.json}, not {@code MessagesAdmin_ru.properties} of another bundle.
   */
  private static boolean isBundleFile(String fileName, String bundleName) {
    if (!fileName.endsWith(".properties") && !fileName.endsWith(".json")) {
      return false;
    }
    String withoutExt = fileName.substring(0, fileName.lastIndexOf('.'));
    return withoutExt.equals(bundleName) || withoutExt.startsWith(bundleName + "_");
  }

  private String extractLocale(String fileName, String bundleName) {
    String withoutExt = fileName.substring(0, fileName.lastIndexOf('.'));
    if (withoutExt.equals(bundleName)) {
      return "";
    }
    String locale = withoutExt.substring(bundleName.length());
    if (locale.startsWith("_")) {
      locale = locale.substring(1);
    }
    return locale;
  }

  private void loadPropertiesBundle(Path file, String locale, String bundleQualifiedName)
      throws IOException {
    Properties props = new Properties();
    try (java.io.BufferedReader reader = Files.newBufferedReader(file)) {
      props.load(reader);
    }
    Map<String, String> translations = localeMapping
        .computeIfAbsent(locale, k -> new LinkedHashMap<>());
    for (String key : props.stringPropertyNames()) {
      String qualifiedKey = bundleQualifiedName + "." + key;
      translations.put(qualifiedKey, props.getProperty(key));
      origins.computeIfAbsent(locale, l -> new LinkedHashMap<>())
          .put(qualifiedKey, file.getFileName().toString());
    }
  }

  private void loadJsonBundle(Path file, String locale, String bundleQualifiedName)
      throws IOException {
    String content = new String(Files.readAllBytes(file), "UTF-8");
    JsonObject json = JsonParser.parseString(content).getAsJsonObject();
    Map<String, String> translations = localeMapping
        .computeIfAbsent(locale, k -> new LinkedHashMap<>());
    for (Map.Entry<String, JsonElement> entry : json.entrySet()) {
      String qualifiedKey = bundleQualifiedName + "." + entry.getKey();
      translations.put(qualifiedKey, entry.getValue().getAsString());
      origins.computeIfAbsent(locale, l -> new LinkedHashMap<>())
          .put(qualifiedKey, file.getFileName().toString());
    }
  }







}
