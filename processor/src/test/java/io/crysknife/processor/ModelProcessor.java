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
package io.crysknife.processor;

import java.util.Set;
import java.util.function.Consumer;

import javax.annotation.processing.AbstractProcessor;
import javax.annotation.processing.RoundEnvironment;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.TypeElement;

/** Hands the compiler's model to a test once, in the first round. */
final class ModelProcessor extends AbstractProcessor {

  private final Consumer<ModelProcessor> test;
  private boolean done;

  ModelProcessor(Consumer<ModelProcessor> test) {
    this.test = test;
  }

  @Override
  public Set<String> getSupportedAnnotationTypes() {
    return Set.of("*");
  }

  @Override
  public SourceVersion getSupportedSourceVersion() {
    return SourceVersion.latestSupported();
  }

  @Override
  public boolean process(Set<? extends TypeElement> annotations, RoundEnvironment roundEnv) {
    if (!done) {
      done = true;
      test.accept(this);
    }
    return false;
  }

  javax.annotation.processing.ProcessingEnvironment env() {
    return processingEnv;
  }

  TypeElement type(String qualifiedName) {
    return processingEnv.getElementUtils().getTypeElement(qualifiedName);
  }

  /** The member of {@code type} with this name; the first one, for overloads. */
  javax.lang.model.element.Element member(String type, String name) {
    return member(type, name, 0);
  }

  /** The {@code index}-th member of {@code type} with this name, in declaration order. */
  javax.lang.model.element.Element member(String type, String name, int index) {
    return type(type).getEnclosedElements().stream()
        .filter(e -> e.getSimpleName().contentEquals(name)).skip(index).findFirst()
        .orElseThrow(() -> new IllegalArgumentException(type + "." + name));
  }
}
