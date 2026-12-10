/*
 * Copyright © 2025 Treblereel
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
package io.crysknife.ui.databinding.generator;

import java.util.List;

import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.Elements;
import javax.lang.model.util.Types;

import com.google.auto.common.MoreTypes;
import io.crysknife.exception.GenerationException;

/**
 * Build-time checks of {@code ComponentList<M, C>} fields.
 *
 * @author Dmitrii Tikhomirov
 */
final class ComponentListRows {

  static final String COMPONENT_LIST = "io.crysknife.ui.databinding.api.ComponentList";

  private ComponentListRows() {
  }

  /**
   * A ComponentList creates one row per item, so its row type must be {@code @Dependent}: a
   * normal-scoped or singleton bean would be one instance shared by every row. The field must also
   * declare its item and row types.
   */
  static void validateRowType(Types types, Elements elements, VariableElement field,
      String beanName) {
    String fieldName = field.getSimpleName().toString();
    if (field.asType().getKind() != TypeKind.DECLARED) {
      return;
    }
    List<? extends TypeMirror> args = MoreTypes.asDeclared(field.asType()).getTypeArguments();
    if (args.size() != 2 || args.get(1).getKind() != TypeKind.DECLARED) {
      throw new GenerationException("ComponentList field '" + fieldName + "' in " + beanName
          + " must declare its item and row types, e.g. ComponentList<Person, PersonRow>");
    }
    TypeElement row = MoreTypes.asTypeElement(args.get(1));
    for (String scope : new String[] {"jakarta.inject.Singleton",
        "jakarta.enterprise.context.ApplicationScoped"}) {
      TypeElement annotation = elements.getTypeElement(scope);
      if (annotation != null && row.getAnnotationMirrors().stream().anyMatch(
          m -> types.isSameType(m.getAnnotationType(), annotation.asType()))) {
        throw new GenerationException("ComponentList field '" + fieldName + "' in " + beanName
            + ": row type " + row.getQualifiedName()
            + " must be @Dependent, one instance per row, not @" + annotation.getSimpleName());
      }
    }
  }
}
