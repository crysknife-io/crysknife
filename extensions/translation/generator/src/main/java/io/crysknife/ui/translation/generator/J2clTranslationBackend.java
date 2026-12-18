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

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.TypeElement;
import javax.tools.StandardLocation;

import com.google.javascript.jscomp.GoogleJsMessageIdGenerator;
import com.google.javascript.jscomp.JsMessage;
import io.crysknife.generator.context.IOCContext;
import io.crysknife.ui.translation.client.annotation.TranslationKey;
import org.treblereel.j2cl.processors.utils.J2CLUtils;

/**
 * Translations on J2CL (and JRE): a Java stub per bundle whose methods a {@code .native.js} file
 * replaces with {@code goog.getMsg} calls, and one XTB file per locale for Closure Compiler.
 */
final class J2clTranslationBackend extends TranslationBackend {

  private static final String XTB_PACKAGE = "io.crysknife.ui.translation";

  private final J2CLUtils j2clUtils;
  private final GoogleJsMessageIdGenerator idGenerator = new GoogleJsMessageIdGenerator(null);

  // Global across all bundles: key -> msgId
  private final Map<String, String> defaultMessageMapping = new LinkedHashMap<>();

  J2clTranslationBackend(IOCContext iocContext) {
    super(iocContext);
    this.j2clUtils =
        new J2CLUtils(iocContext.getGenerationContext().getProcessingEnvironment());
  }

  @Override
  void generate(TypeElement bundle, List<ExecutableElement> methods) {
    generateImpl(bundle, methods);
    generateNative(bundle, methods);
  }

  @Override
  void after(Map<String, Map<String, String>> localeMapping,
      Map<String, Map<String, String>> origins) {
    processMapping(localeMapping);
    for (Map.Entry<String, Map<String, String>> entry : localeMapping.entrySet()) {
      String locale = entry.getKey();
      if (!locale.isEmpty()) {
        generateXTB(locale, entry.getValue());
      }
    }
  }

  /**
   * The name J2CL gives a class in JavaScript, which a .native.js file refers to: J2CL doubles
   * '_' and turns '$' into '_' ({@code Outer__MsgsImpl} for {@code Outer_MsgsImpl}).
   */
  private static String jsClassName(String simpleName) {
    return simpleName.replace("_", "__").replace("$", "_");
  }

  // --- Java Stub Generation ---

  private void generateImpl(TypeElement bundleInterface, List<ExecutableElement> methods) {
    String pkg = elements.getPackageOf(bundleInterface).getQualifiedName().toString();
    String implName = implSimpleName(bundleInterface);
    String qualifiedImpl = TranslationBundleGenerator.implQualifiedName(bundleInterface);

    StringBuilder sb = new StringBuilder();
    if (!pkg.isEmpty()) {
      sb.append("package ").append(pkg).append(";\n\n");
    }
    sb.append("public class ").append(implName).append(" implements ")
        .append(bundleInterface.getQualifiedName()).append(" {\n\n");
    sb.append("  private final UnsupportedOperationException exception =\n");
    sb.append("      new UnsupportedOperationException(")
        .append("\"must be implemented by crysknife\");\n\n");

    for (ExecutableElement method : methods) {
      sb.append("  public String ").append(method.getSimpleName()).append("(");
      List<String> params = method.getParameters().stream()
          .map(p -> "String " + p.getSimpleName())
          .collect(Collectors.toList());
      sb.append(String.join(", ", params));
      sb.append(") {\n");
      sb.append("    throw exception;\n");
      sb.append("  }\n\n");
    }

    sb.append("}\n");

    writeJavaFile(qualifiedImpl, sb.toString());
  }

  // --- Native JS Generation ---

  private void generateNative(TypeElement bundleInterface, List<ExecutableElement> methods) {
    String pkg = elements.getPackageOf(bundleInterface).getQualifiedName().toString();
    String implName = implSimpleName(bundleInterface);

    StringBuilder sb = new StringBuilder();
    sb.append("\n\n\n");

    List<ExecutableElement> sorted = methods.stream()
        .sorted((a, b) -> a.getSimpleName().toString().compareTo(b.getSimpleName().toString()))
        .collect(Collectors.toList());

    for (ExecutableElement method : sorted) {
      writeMethod(sb, implName, bundleInterface, method);
    }

    writeResource(StandardLocation.SOURCE_OUTPUT, pkg, implName + ".native.js", sb.toString());
  }

  private void writeMethod(StringBuilder sb, String implName, TypeElement bundle,
      ExecutableElement method) {
    String mangledName = j2clUtils.getMethodMangledName(method);
    TranslationKey annotation = method.getAnnotation(TranslationKey.class);
    String qualifiedKey = messageKey(bundle, method);

    List<String> paramNames = method.getParameters().stream()
        .map(p -> "_" + p.getSimpleName())
        .collect(Collectors.toList());

    sb.append(jsClassName(implName)).append(".prototype.").append(mangledName)
        .append(" = function(").append(String.join(", ", paramNames)).append(") {\n");

    writeMsg(sb, qualifiedKey, annotation, method);

    sb.append("  return ").append(messageVariable(qualifiedKey)).append(";\n");
    sb.append("}\n\n");

    // Record for XTB generation
    String msgId = computeMessageId(qualifiedKey, annotation.defaultValue());
    defaultMessageMapping.put(qualifiedKey, msgId);
  }

  private void writeMsg(StringBuilder sb, String key, TranslationKey annotation,
      ExecutableElement method) {
    String defaultValue = annotation.defaultValue();
    List<String> placeholders = placeholders(defaultValue);

    sb.append("/** @desc ").append(key).append(" */\n");
    sb.append("   var ").append(messageVariable(key)).append(" = goog.getMsg('")
        .append(escapeJs(defaultValue)).append("'");

    boolean hasPlaceholders = !placeholders.isEmpty();
    boolean hasOptions = annotation.html() || annotation.unescapeHtmlEntities();

    if (hasPlaceholders) {
      sb.append(", { ");
      List<String> entries = new ArrayList<>();
      for (String ph : placeholders) {
        entries.add(ph + ": _" + parameterOf(method, ph));
      }
      sb.append(String.join(", ", entries));
      sb.append(" }");
    } else if (hasOptions) {
      sb.append(", {}");
    }

    if (hasOptions) {
      sb.append(", { ");
      List<String> opts = new ArrayList<>();
      if (annotation.html()) {
        opts.add("html: true");
      }
      if (annotation.unescapeHtmlEntities()) {
        opts.add("unescapeHtmlEntities: true");
      }
      sb.append(String.join(", ", opts));
      sb.append(" }");
    }

    sb.append(");\n");
  }

  private String escapeJs(String value) {
    return value.replace("\\", "\\\\").replace("'", "\\'").replace("\n", "\\n");
  }

  private String computeMessageId(String key, String defaultValue) {
    List<JsMessage.Part> parts = parseMessageParts(defaultValue);
    String jsKey = messageVariable(key);
    JsMessage.Builder builder = new JsMessage.Builder();
    builder.setKey(jsKey);
    builder.setId(jsKey);
    builder.appendParts(parts);
    JsMessage jsMessage = builder.build();
    return idGenerator.generateId(jsMessage.getKey(), jsMessage.getParts());
  }

  // --- Locale Fallback ---

  private void processMapping(Map<String, Map<String, String>> localeMapping) {
    for (Map.Entry<String, Map<String, String>> entry : localeMapping.entrySet()) {
      String locale = entry.getKey();
      Map<String, String> translations = entry.getValue();
      for (String key : defaultMessageMapping.keySet()) {
        if (!translations.containsKey(key)) {
          String parentLocale = getParentLocale(locale);
          if (parentLocale != null && localeMapping.containsKey(parentLocale)
              && localeMapping.get(parentLocale).containsKey(key)) {
            translations.put(key, localeMapping.get(parentLocale).get(key));
          }
        }
      }
    }
  }

  private String getParentLocale(String locale) {
    int idx = locale.lastIndexOf('_');
    if (idx > 0) {
      return locale.substring(0, idx);
    }
    return null;
  }

  // --- XTB Generation ---

  private void generateXTB(String locale, Map<String, String> translations) {
    StringBuilder sb = new StringBuilder();
    sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
    sb.append("<!DOCTYPE translationbundle SYSTEM \"translationbundle.dtd\">\n");
    sb.append("<translationbundle lang=\"")
        .append(locale.replace("_", "-")).append("\">\n");

    for (Map.Entry<String, String> entry : translations.entrySet()) {
      String key = entry.getKey();
      String msgId = defaultMessageMapping.get(key);
      if (msgId == null) {
        continue;
      }
      String value = entry.getValue();
      String xtbValue = convertToXtbValue(value);
      sb.append("<translation id=\"").append(msgId)
          .append("\" key=\"").append(messageVariable(key)).append("\">")
          .append(xtbValue)
          .append("</translation>\n");
    }

    sb.append("</translationbundle>\n");

    String filename = "gwt3_message_bundle_" + locale + ".xtb";
    writeResource(StandardLocation.SOURCE_OUTPUT, XTB_PACKAGE, filename, sb.toString());
  }

  private String convertToXtbValue(String value) {
    List<JsMessage.Part> parts = parseMessageParts(value);
    StringBuilder sb = new StringBuilder();
    for (JsMessage.Part part : parts) {
      if (part.isPlaceholder()) {
        sb.append("<ph name=\"").append(part.getCanonicalPlaceholderName().toUpperCase())
            .append("\" />");
      } else {
        sb.append(escapeXml(part.getString()));
      }
    }
    return sb.toString();
  }

  private String escapeXml(String s) {
    return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        .replace("\"", "&quot;");
  }
}
