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
package io.crysknife.task;

import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.ElementFilter;
import javax.lang.model.util.Elements;
import javax.tools.Diagnostic;

import com.google.auto.common.MoreTypes;
import io.crysknife.exception.GenerationException;
import io.crysknife.generator.context.IOCContext;
import io.crysknife.logger.TreeLogger;
import io.github.classgraph.AnnotationInfoList;
import io.github.classgraph.ClassGraph;
import io.github.classgraph.ClassInfo;
import io.github.classgraph.MethodInfo;
import io.github.classgraph.MethodParameterInfo;
import io.github.classgraph.ScanResult;

/**
 * Reports the annotated private methods of beans and their superclasses that the class path scan
 * finds and the compiler's model lacks.
 *
 * <p>
 * Turbine gives the processors the classes of dependencies as headers, which have no private
 * methods, while the scan reads the original jars. Such a method would be left out of the generated
 * code without a word, see https://github.com/crysknife-io/crysknife/issues/128.
 */
public class HiddenPrivateMethodCheckTask implements Task {

  private final IOCContext iocContext;

  public HiddenPrivateMethodCheckTask(IOCContext iocContext, TreeLogger logger) {
    this.iocContext = iocContext;
  }

  @Override
  public void execute() {
    Elements elements = iocContext.getGenerationContext().getElements();
    Map<String, TypeElement> types = new LinkedHashMap<>();
    for (TypeMirror bean : new ArrayList<>(iocContext.getBeans().keySet())) {
      TypeElement type = bean.getKind() == TypeKind.DECLARED ? MoreTypes.asTypeElement(bean) : null;
      for (; type != null; type = superclass(type)) {
        if (types.putIfAbsent(elements.getBinaryName(type).toString(), type) != null) {
          break; // and so are its superclasses
        }
      }
    }
    types.remove(Object.class.getName());
    if (types.isEmpty()) {
      return;
    }

    List<String> errors = new ArrayList<>();
    // the scan of the context has the public methods only; this one reads just these classes
    try (ScanResult scan = new ClassGraph().enableMethodInfo().enableAnnotationInfo()
        .ignoreMethodVisibility().acceptClasses(types.keySet().toArray(new String[0])).scan()) {
      for (Map.Entry<String, TypeElement> entry : types.entrySet()) {
        TypeElement type = entry.getValue();
        ClassInfo scanned = scan.getClassInfo(entry.getKey());
        if (scanned == null) {
          continue;
        }
        for (MethodInfo method : scanned.getDeclaredMethodInfo()) {
          String annotation = annotationOfPrivateMethod(method);
          if (annotation != null && !declares(type, method)) {
            String message = "@" + annotation.substring(annotation.lastIndexOf('.') + 1)
                + " method " + method.getName() + " of " + type.getQualifiedName()
                + " is private and is not visible to the annotation processor, so it would never"
                + " be called. The processor is given a header of the class without its private"
                + " methods, because the class comes from a jar (Turbine). Make the method"
                + " package-private or protected, or run the processors with javac"
                + " (annotationProcessorMode IGNORE_MAVEN of the J2CL Maven plugin)";
            iocContext.getGenerationContext().getProcessingEnvironment().getMessager()
                .printMessage(Diagnostic.Kind.ERROR, message, type);
            errors.add(message);
          }
        }
      }
    }
    if (!errors.isEmpty()) {
      throw new GenerationException(String.join("\n", errors));
    }
  }

  /** The annotation that has the private method called, on it or on one of its parameters. */
  private String annotationOfPrivateMethod(MethodInfo method) {
    if (!Modifier.isPrivate(method.getModifiers()) || method.isSynthetic()) {
      return null;
    }
    for (String annotation : iocContext.getAnnotationsOfPrivateMethods()) {
      if (method.hasAnnotation(annotation)) {
        return annotation;
      }
      for (MethodParameterInfo parameter : method.getParameterInfo()) {
        AnnotationInfoList annotations = parameter.getAnnotationInfo();
        if (annotations != null && annotations.containsName(annotation)) {
          return annotation;
        }
      }
    }
    return null;
  }

  private static boolean declares(TypeElement type, MethodInfo method) {
    for (ExecutableElement declared : ElementFilter.methodsIn(type.getEnclosedElements())) {
      if (declared.getSimpleName().contentEquals(method.getName())
          && declared.getParameters().size() == method.getParameterInfo().length) {
        return true;
      }
    }
    return false;
  }

  private static TypeElement superclass(TypeElement type) {
    TypeMirror superclass = type.getSuperclass();
    return superclass.getKind() == TypeKind.DECLARED ? MoreTypes.asTypeElement(superclass) : null;
  }
}
