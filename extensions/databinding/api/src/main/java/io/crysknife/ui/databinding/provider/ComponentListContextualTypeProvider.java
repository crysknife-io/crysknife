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
package io.crysknife.ui.databinding.provider;

import java.lang.annotation.Annotation;

import jakarta.inject.Inject;
import jakarta.inject.Named;

import elemental2.dom.DomGlobal;
import elemental2.dom.HTMLElement;
import io.crysknife.client.BeanManager;
import io.crysknife.client.ioc.ContextualTypeProvider;
import io.crysknife.client.ioc.IOCProvider;
import io.crysknife.ui.databinding.api.ComponentList;

/**
 * Provides {@code @Inject ComponentList<M, C>}: rows are new instances of the {@code @Dependent}
 * bean {@code C}, destroyed through the bean manager; the container element's tag comes from
 * {@code @Named} on the injection point, {@code div} by default.
 *
 * @author Dmitrii Tikhomirov
 */
@IOCProvider
public class ComponentListContextualTypeProvider
    implements ContextualTypeProvider<ComponentList<?, ?>> {

  private final BeanManager beanManager;

  @Inject
  public ComponentListContextualTypeProvider(BeanManager beanManager) {
    this.beanManager = beanManager;
  }

  @Override
  @SuppressWarnings({"unchecked", "rawtypes"})
  public ComponentList provide(Class<?>[] typeargs, Annotation[] qualifiers) {
    if (typeargs == null || typeargs.length < 2 || typeargs[1] == null) {
      throw new IllegalStateException("ComponentList injection point must declare the item and"
          + " row types, e.g. @Inject ComponentList<Person, PersonRow> people");
    }
    String tag = "div";
    if (qualifiers != null) {
      for (Annotation qualifier : qualifiers) {
        if (qualifier instanceof Named) {
          tag = ((Named) qualifier).value();
        }
      }
    }
    Class<?> rowType = typeargs[1];
    HTMLElement container = (HTMLElement) DomGlobal.document.createElement(tag);
    return new ComponentList(container, () -> beanManager.lookupBean(rowType).getInstance(),
        row -> beanManager.destroyBean(row));
  }
}
