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
package org.treblereel.providers.contextualtypeprovider;

import java.lang.annotation.Annotation;

import jakarta.inject.Named;

import io.crysknife.client.ioc.ContextualTypeProvider;
import io.crysknife.client.ioc.IOCProvider;

@IOCProvider
public class NamedThingProvider implements ContextualTypeProvider<NamedThing> {

  @Override
  public NamedThing provide(Class<?>[] typeargs, Annotation[] qualifiers) {
    for (Annotation qualifier : qualifiers) {
      if (qualifier instanceof Named) {
        return new NamedThing(((Named) qualifier).value());
      }
    }
    return new NamedThing(null);
  }
}
