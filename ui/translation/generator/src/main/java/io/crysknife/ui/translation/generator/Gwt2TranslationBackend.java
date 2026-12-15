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

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.TypeElement;
import javax.tools.StandardLocation;

import io.crysknife.exception.GenerationException;
import io.crysknife.generator.context.IOCContext;
import io.crysknife.ui.translation.client.annotation.TranslationBundle;
import io.crysknife.ui.translation.client.annotation.TranslationKey;
import io.crysknife.util.TypeUtils;

/**
 * Translations on GWT 2, on top of GWT's own i18n. For a bundle {@code p.Msgs} it writes
 * {@code p.Msgs_GwtMessages}, a {@code com.google.gwt.i18n.client.Messages} interface with the
 * default messages; {@code p/Msgs_GwtMessages_<locale>.properties} with the translations; and
 * {@code p.MsgsImpl}, which delegates to {@code GWT.create(Msgs_GwtMessages.class)}. GWT then
 * compiles one permutation per locale and falls back {@code ru_RU} → {@code ru} → default.
 */
final class Gwt2TranslationBackend extends TranslationBackend {

  private static final String MESSAGES_SUFFIX = "_GwtMessages";

  /** Qualified message key ({@code pkg.Bundle.key}) to the method it belongs to. */
  private final Map<String, Message> messages = new LinkedHashMap<>();

  Gwt2TranslationBackend(IOCContext iocContext) {
    super(iocContext);
  }

  @Override
  void generate(TypeElement bundle, List<ExecutableElement> methods) {
    String pkg = elements.getPackageOf(bundle).getQualifiedName().toString();
    String messagesName = TypeUtils.getFlatName(bundle) + MESSAGES_SUFFIX;
    String qualifiedMessages = pkg.isEmpty() ? messagesName : pkg + "." + messagesName;

    StringBuilder impl = new StringBuilder(packageLine(pkg));
    impl.append("public class ").append(implSimpleName(bundle)).append(" implements ")
        .append(bundle.getQualifiedName()).append(" {\n\n");
    impl.append("  private final ").append(messagesName).append(" messages =\n");
    impl.append("      com.google.gwt.core.client.GWT.create(").append(qualifiedMessages)
        .append(".class);\n");

    StringBuilder gwtMessages = new StringBuilder(packageLine(pkg));
    gwtMessages.append("public interface ").append(messagesName)
        .append(" extends com.google.gwt.i18n.client.Messages {\n");

    for (ExecutableElement method : methods) {
      TranslationKey annotation = method.getAnnotation(TranslationKey.class);
      String params = method.getParameters().stream().map(p -> "String " + p.getSimpleName())
          .collect(Collectors.joining(", "));
      // a translation may leave out a placeholder, which GWT allows only for optional arguments
      String optionalParams = method.getParameters().stream()
          .map(p -> "@Optional String " + p.getSimpleName()).collect(Collectors.joining(", "));
      String args = method.getParameters().stream().map(p -> p.getSimpleName().toString())
          .collect(Collectors.joining(", "));
      Message message = new Message(bundle, method);
      messages.put(messageKey(bundle, method), message);

      impl.append("\n  public String ").append(method.getSimpleName()).append("(").append(params)
          .append(") {\n    return this.messages.").append(method.getSimpleName()).append("(")
          .append(args).append(");\n  }\n");

      gwtMessages.append("\n  @Key(\"").append(javaString(message.key)).append("\")\n");
      gwtMessages.append("  @DefaultMessage(\"")
          .append(javaString(message.toMessageFormat(annotation.defaultValue()))).append("\")\n");
      gwtMessages.append("  String ").append(method.getSimpleName()).append("(")
          .append(optionalParams).append(");\n");
    }
    impl.append("}\n");
    gwtMessages.append("}\n");

    writeJavaFile(TranslationBundleGenerator.implQualifiedName(bundle), impl.toString());
    writeJavaFile(qualifiedMessages, gwtMessages.toString());
  }

  @Override
  void after(Map<String, Map<String, String>> translations) {
    for (Map.Entry<String, Map<String, String>> locale : translations.entrySet()) {
      // a file without a locale suffix is not used, as on J2CL: the default is defaultValue
      if (locale.getKey().isEmpty()) {
        continue;
      }
      Map<TypeElement, StringBuilder> files = new LinkedHashMap<>();
      for (Map.Entry<String, String> translation : locale.getValue().entrySet()) {
        Message message = messages.get(translation.getKey());
        if (message == null) {
          continue;
        }
        String pattern;
        try {
          pattern = message.toMessageFormat(translation.getValue());
        } catch (GenerationException e) {
          throw new GenerationException("@TranslationBundle " + message.bundle.getQualifiedName()
              + ": " + bundleName(message.bundle) + "_" + locale.getKey() + ", key "
              + message.key + ": " + e.getMessage());
        }
        files.computeIfAbsent(message.bundle, b -> new StringBuilder())
            .append(propertiesText(message.key, true)).append('=')
            .append(propertiesText(pattern, false)).append('\n');
      }
      for (Map.Entry<TypeElement, StringBuilder> file : files.entrySet()) {
        TypeElement bundle = file.getKey();
        writeResource(StandardLocation.CLASS_OUTPUT,
            elements.getPackageOf(bundle).getQualifiedName().toString(),
            TypeUtils.getFlatName(bundle) + MESSAGES_SUFFIX + "_" + locale.getKey()
                + ".properties", file.getValue().toString());
      }
    }
  }

  /** The base name of the bundle's translation files, as {@code TranslationBundleGenerator} reads them. */
  private static String bundleName(TypeElement bundle) {
    String name = bundle.getAnnotation(TranslationBundle.class).value();
    return name.equals("<auto>") || name.isEmpty() ? bundle.getSimpleName().toString() : name;
  }

  private static String packageLine(String pkg) {
    return pkg.isEmpty() ? "" : "package " + pkg + ";\n\n";
  }

  /** Text for a Java string literal: escapes, and non-ASCII as unicode escapes. */
  private static String javaString(String text) {
    StringBuilder out = new StringBuilder();
    for (char c : text.toCharArray()) {
      switch (c) {
        case '\\':
          out.append("\\\\");
          break;
        case '"':
          out.append("\\\"");
          break;
        case '\n':
          out.append("\\n");
          break;
        case '\r':
          out.append("\\r");
          break;
        case '\t':
          out.append("\\t");
          break;
        default:
          appendChar(out, c);
      }
    }
    return out.toString();
  }

  /** Text for a .properties file, as {@code Properties.store} escapes it. */
  private static String propertiesText(String text, boolean key) {
    StringBuilder out = new StringBuilder();
    for (int i = 0; i < text.length(); i++) {
      char c = text.charAt(i);
      switch (c) {
        case '\\':
          out.append("\\\\");
          break;
        case '\n':
          out.append("\\n");
          break;
        case '\r':
          out.append("\\r");
          break;
        case '\t':
          out.append("\\t");
          break;
        case '\f':
          out.append("\\f");
          break;
        case '=':
        case ':':
        case '#':
        case '!':
          if (key || i == 0) {
            out.append('\\');
          }
          out.append(c);
          break;
        case ' ':
          if (key || i == 0) {
            out.append('\\');
          }
          out.append(c);
          break;
        default:
          appendChar(out, c);
      }
    }
    return out.toString();
  }

  private static void appendChar(StringBuilder out, char c) {
    if (c < 0x20 || c > 0x7e) {
      out.append(String.format("\\u%04x", (int) c));
    } else {
      out.append(c);
    }
  }

  /** A bundle method: its key and how its placeholders map to its parameters. */
  private static final class Message {
    private final TypeElement bundle;
    private final ExecutableElement method;
    private final TranslationKey annotation;
    private final String key;

    private Message(TypeElement bundle, ExecutableElement method) {
      this.bundle = bundle;
      this.method = method;
      this.annotation = method.getAnnotation(TranslationKey.class);
      this.key = annotation.key().equals("<auto>") ? method.getSimpleName().toString()
          : annotation.key();
    }

    private String toMessageFormat(String text) {
      return MessageFormats.toMessageFormat(text, this::parameterIndex, annotation.html(),
          annotation.unescapeHtmlEntities());
    }

    private int parameterIndex(String placeholder) {
      String parameter = parameterOf(method, placeholder);
      for (int i = 0; parameter != null && i < method.getParameters().size(); i++) {
        if (method.getParameters().get(i).getSimpleName().contentEquals(parameter)) {
          return i;
        }
      }
      return -1;
    }
  }
}
