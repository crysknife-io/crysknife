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
package io.crysknife.platform;

import io.crysknife.exception.GenerationException;
import io.crysknife.generator.api.Generator;
import io.crysknife.platform.gwt2.Gwt2Platform;
import io.crysknife.platform.j2cl.J2clPlatform;
import io.crysknife.platform.jre.JrePlatform;
import org.junit.Test;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/** A generator may declare the platforms it supports; on any other one it is a compile error. */
public class GeneratorPlatformsTest {

  @Generator(platforms = {"j2cl", "jre"})
  static class UiOnly {}

  @Generator
  static class Everywhere {}

  @Test
  public void uiOnlyGeneratorIsRejectedOnGwt2() {
    try {
      new Gwt2Platform().checkGenerator(UiOnly.class);
      fail("expected a GenerationException");
    } catch (GenerationException e) {
      assertTrue(e.getMessage(), e.getMessage().contains(UiOnly.class.getName()
          + " does not support the gwt2 platform, only: j2cl, jre"));
    }
  }

  @Test
  public void generatorWithoutPlatformsRunsEverywhere() {
    new J2clPlatform().checkGenerator(Everywhere.class);
    new JrePlatform().checkGenerator(Everywhere.class);
    new Gwt2Platform().checkGenerator(Everywhere.class);
  }

  @Test
  public void uiOnlyGeneratorRunsOnJ2clAndJre() {
    new J2clPlatform().checkGenerator(UiOnly.class);
    new JrePlatform().checkGenerator(UiOnly.class);
  }
}
