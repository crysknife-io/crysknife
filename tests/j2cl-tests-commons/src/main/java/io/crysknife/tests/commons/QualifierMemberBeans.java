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

package io.crysknife.tests.commons;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Qualifier;

/**
 * Beans that differ only in the member values of their qualifier, to verify that qualifier members
 * are compared in J2CL, where the runtime has no reflection.
 */
public class QualifierMemberBeans {

  public enum Tone {
    LIGHT, DARK
  }

  @Qualifier
  @Retention(RetentionPolicy.RUNTIME)
  @Target({ElementType.TYPE, ElementType.METHOD, ElementType.FIELD, ElementType.PARAMETER})
  public @interface Tint {

    int level() default 1;

    Tone tone() default Tone.LIGHT;

    Class<?> kind() default Object.class;

    String[] tags() default {};
  }

  public interface Fabric {
  }

  @Tint
  @Dependent
  public static class LightFabric implements Fabric {
  }

  @Tint(level = 2, tone = Tone.DARK, kind = String.class, tags = {"a", "b"})
  @Dependent
  public static class DarkFabric implements Fabric {
  }

  @Dependent
  public static class Cloth {
  }

  @Tint(level = 3)
  @Dependent
  public static class LevelThreeCloth extends Cloth {
  }

  @Tint(level = 4)
  @Dependent
  public static class LevelFourCloth extends Cloth {
  }

  @ApplicationScoped
  public static class TintHolder {

    @Inject
    @Tint
    public Fabric light;

    @Inject
    @Tint(level = 2, tone = Tone.DARK, kind = String.class, tags = {"a", "b"})
    public Fabric dark;

    @Inject
    @Tint(level = 4)
    public Cloth cloth;
  }
}
