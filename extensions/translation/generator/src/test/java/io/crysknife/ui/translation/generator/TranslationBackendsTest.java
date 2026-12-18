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

import java.util.Arrays;
import java.util.TreeSet;

import io.crysknife.generator.api.Generator;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

/** Every platform the generator declares has a backend, and no backend is unreachable. */
public class TranslationBackendsTest {

  @Test
  public void backendsCoverDeclaredPlatforms() {
    Generator generator = TranslationBundleGenerator.class.getAnnotation(Generator.class);
    assertEquals(new TreeSet<>(Arrays.asList(generator.platforms())),
        new TreeSet<>(TranslationBundleGenerator.BACKENDS.keySet()));
  }
}
