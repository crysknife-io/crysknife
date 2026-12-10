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

import java.lang.annotation.Annotation;

import com.google.j2cl.junit.apt.J2clTestInput;
import io.crysknife.client.BeanManager;
import io.crysknife.client.BeanManagerImpl;
import io.crysknife.client.internal.IOCResolutionException;
import io.crysknife.tests.commons.QualifierMemberBeans.Cloth;
import io.crysknife.tests.commons.QualifierMemberBeans.DarkFabric;
import io.crysknife.tests.commons.QualifierMemberBeans.Fabric;
import io.crysknife.tests.commons.QualifierMemberBeans.LevelFourCloth;
import io.crysknife.tests.commons.QualifierMemberBeans.LevelThreeCloth;
import io.crysknife.tests.commons.QualifierMemberBeans.LightFabric;
import io.crysknife.tests.commons.QualifierMemberBeans.Tint;
import io.crysknife.tests.commons.QualifierMemberBeans.TintHolder;
import io.crysknife.tests.commons.QualifierMemberBeans.Tone;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * Qualifier members (int, enum, Class, array, with defaults) take part in resolution in J2CL, both
 * at injection points and in programmatic lookups.
 */
@J2clTestInput(QualifierMembersTest.class)
public class QualifierMembersTest {

  private BeanManager beanManager;

  @Before
  public void setUp() {
    new AppBootstrap(new App()).initialize();
    beanManager = BeanManagerImpl.get();
  }

  @Test
  public void testInjectionPointsSelectBeanByMemberValues() {
    TintHolder holder = beanManager.lookupBean(TintHolder.class).getInstance();
    assertTrue(holder.light instanceof LightFabric);
    assertTrue(holder.dark instanceof DarkFabric);
    assertTrue(holder.cloth instanceof LevelFourCloth);
  }

  @Test
  public void testLookupComparesMemberValues() {
    assertTrue(beanManager.lookupBean(Fabric.class, tint(1, Tone.LIGHT, Object.class))
        .getInstance() instanceof LightFabric);
    assertTrue(beanManager.lookupBean(Fabric.class, tint(2, Tone.DARK, String.class, "a", "b"))
        .getInstance() instanceof DarkFabric);
    assertTrue(beanManager.lookupBean(Cloth.class, tint(3, Tone.LIGHT, Object.class))
        .getInstance() instanceof LevelThreeCloth);
  }

  @Test
  public void testLookupWithDifferentMemberValueIsUnsatisfied() {
    assertUnsatisfied(tint(2, Tone.DARK, String.class, "a"));
    assertUnsatisfied(tint(2, Tone.LIGHT, String.class, "a", "b"));
    assertUnsatisfied(tint(2, Tone.DARK, Object.class, "a", "b"));
    assertUnsatisfied(tint(5, Tone.LIGHT, Object.class));
  }

  private void assertUnsatisfied(Tint qualifier) {
    try {
      beanManager.lookupBean(Fabric.class, qualifier);
      fail("expected an unsatisfied resolution error for " + qualifier.level());
    } catch (IOCResolutionException expected) {
      // "Multiple beans matched" here would mean members were ignored and both beans matched
      assertTrue(expected.getMessage(), expected.getMessage().contains("No beans matched"));
    }
  }

  private static Tint tint(int level, Tone tone, Class<?> kind, String... tags) {
    return new Tint() {
      @Override
      public int level() {
        return level;
      }

      @Override
      public Tone tone() {
        return tone;
      }

      @Override
      public Class<?> kind() {
        return kind;
      }

      @Override
      public String[] tags() {
        return tags;
      }

      @Override
      public Class<? extends Annotation> annotationType() {
        return Tint.class;
      }
    };
  }
}
