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

package org.treblereel.deviation;

import java.lang.annotation.Annotation;

import io.crysknife.client.internal.IOCResolutionException;
import org.junit.Test;
import org.treblereel.AbstractTest;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * Characterization tests for typesafe resolution against Jakarta CDI. Tests whose comment starts
 * with "CDI:" pin down current crysknife behavior where it deviates from the specification; the
 * comment states what the specification requires. When such a deviation is fixed, the test is
 * expected to fail and should be flipped to assert the CDI behavior. Tests marked "Conforms to
 * CDI" guard behavior that already matches the specification.
 */
public class CdiResolutionDeviationTest extends AbstractTest {

  private <T> T holder(Class<T> type) {
    return app.beanManager.lookupBean(type).getInstance();
  }

  /**
   * Conforms to CDI: {@code @Inject @Red PlainConcrete} resolves to the subclass RedConcrete, the
   * only bean of that type carrying {@code @Red}. Without a matching bean the build fails, see
   * {@code QualifiedConcreteInjectionTest} in the processor module.
   */
  @Test
  public void qualifierOnConcreteTypeSelectsQualifiedSubclass() {
    assertEquals(RedConcrete.class, holder(ConcreteQualifierHolder.class).bean.getClass());
  }

  /**
   * CDI: qualifier members take part in resolution, so {@code @Color("blue") Paint} is an
   * unsatisfied dependency (deployment error) when only {@code @Color("red")} exists. crysknife no
   * longer injects RedPaint, but reports the error only when the field is first accessed, because
   * an unresolved interface injection point falls back to a runtime lookup.
   */
  @Test
  public void qualifierMemberMismatchOnInterfaceFailsAtRuntime() {
    QualifierMemberHolder holder = holder(QualifierMemberHolder.class);
    try {
      holder.paint.getClass();
      fail("expected an unsatisfied resolution error");
    } catch (IOCResolutionException expected) {
      assertTrue(expected.getMessage().contains("No beans matched"));
    }
  }

  /**
   * Conforms to CDI: programmatic lookup compares qualifier members.
   */
  @Test
  public void qualifierMembersAreComparedAtRuntime() {
    try {
      app.beanManager.lookupBean(Paint.class, color("blue"));
      fail("expected an unsatisfied resolution error");
    } catch (IOCResolutionException expected) {
      // @Color("blue") does not match RedPaint's @Color("red")
    }
    assertEquals(RedPaint.class,
        app.beanManager.lookupBean(Paint.class, color("red")).getInstance().getClass());
  }

  /**
   * Conforms to CDI: injection points select beans by the member values of the qualifier,
   * including default values.
   */
  @Test
  public void qualifierMembersSelectBeanAtInjectionPoint() {
    ShadeHolder holder = holder(ShadeHolder.class);
    assertEquals(LightFabric.class, holder.light.getClass());
    assertEquals(DarkFabric.class, holder.dark.getClass());
  }

  /**
   * Conforms to CDI: programmatic lookup compares members of every kind (int, enum, Class, array)
   * and applies default values.
   */
  @Test
  public void qualifierMembersOfAllKindsAreComparedAtRuntime() {
    assertEquals(LightFabric.class, app.beanManager
        .lookupBean(Fabric.class, shade(1, Tone.LIGHT, Object.class)).getInstance().getClass());
    assertEquals(DarkFabric.class,
        app.beanManager.lookupBean(Fabric.class, shade(2, Tone.DARK, String.class, "a", "b"))
            .getInstance().getClass());
    try {
      app.beanManager.lookupBean(Fabric.class, shade(2, Tone.DARK, String.class, "a"));
      fail("expected an unsatisfied resolution error");
    } catch (IOCResolutionException expected) {
      // tags differ
    }
  }

  /**
   * Conforms to CDI: two beans match {@code @Tagged Tool}, so a programmatic lookup reports the
   * ambiguity. An injection point {@code @Inject @Tagged Tool} fails the build, see
   * {@code QualifiedAbstractInjectionTest} in the processor module.
   */
  @Test
  public void ambiguousQualifiedLookupFailsAtRuntime() {
    try {
      app.beanManager.lookupBean(Tool.class, tagged());
      fail("expected an ambiguous resolution error");
    } catch (IOCResolutionException expected) {
      assertTrue(expected.getMessage().contains("Multiple beans matched"));
    }
  }

  /**
   * Conforms to CDI: a qualified parameterized injection point selects, among the beans carrying
   * the qualifier, the one assignable to its type arguments.
   */
  @Test
  public void qualifiedParameterizedInjectionMatchesTypeArguments() {
    assertEquals(RedIntStore.class, holder(QualifiedStoreHolder.class).store.getClass());
  }

  /**
   * CDI: {@code @Electric Engine} is unsatisfied. crysknife falls back to the only implementation
   * and ignores the qualifier.
   */
  @Test
  public void unsatisfiedQualifierFallsBackToSingleImplementation() {
    assertEquals(DieselEngine.class, holder(UnsatisfiedQualifierHolder.class).engine.getClass());
  }

  /**
   * Conforms to CDI: a bean without qualifiers has {@code @Default}, so {@code @Inject Shape}
   * resolves to Circle; Square ({@code @Sharp}) is not a candidate.
   */
  @Test
  public void implicitDefaultQualifier() {
    assertEquals(Circle.class, holder(ImplicitDefaultHolder.class).shape.getClass());
  }

  /**
   * Conforms to CDI: Car is {@code @Typed(Car.class)}, so Vehicle is not one of its bean types and
   * {@code @Inject Vehicle} resolves to Bike.
   */
  @Test
  public void typedRestrictsBeanTypes() {
    assertEquals(Bike.class, holder(TypedHolder.class).vehicle.getClass());
  }

  /**
   * CDI: an {@code @Alternative} without {@code @Priority} (or beans.xml) is not enabled, so
   * {@code @Inject AuditLog} resolves to ConsoleAuditLog. crysknife always enables alternatives.
   */
  @Test
  public void alternativeWithoutPriorityIsEnabled() {
    assertEquals(FileAuditLog.class, holder(AlternativeHolder.class).auditLog.getClass());
  }

  /**
   * Conforms to CDI: SpecialSender specializes Sender, which disables Sender;
   * {@code @Inject Sender} gets SpecialSender.
   */
  @Test
  public void specializesReplacesConcreteBean() {
    assertEquals(SpecialSender.class, holder(SpecializesHolder.class).sender.getClass());
  }

  /**
   * Conforms to CDI: {@code Store<String>} on a field resolves to StringStore.
   */
  @Test
  public void genericFieldInjection() {
    assertEquals(StringStore.class, holder(GenericFieldHolder.class).store.getClass());
  }

  /**
   * Conforms to CDI: {@code Store<String>} resolves to StringStore for constructor parameters as
   * well.
   */
  @Test
  public void genericConstructorInjection() {
    assertEquals(StringStore.class, holder(GenericConstructorHolder.class).store.getClass());
  }

  /**
   * Conforms to CDI: every type argument is matched, {@code Pair<Integer, String>} resolves to
   * IntStringPair, not StringIntPair.
   */
  @Test
  public void severalTypeArgumentsAreMatched() {
    assertEquals(IntStringPair.class, holder(PairConstructorHolder.class).pair.getClass());
  }

  private static Color color(String value) {
    return new Color() {
      @Override
      public String value() {
        return value;
      }

      @Override
      public Class<? extends Annotation> annotationType() {
        return Color.class;
      }
    };
  }

  private static Shade shade(int level, Tone tone, Class<?> kind, String... tags) {
    return new Shade() {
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
        return Shade.class;
      }
    };
  }

  private static Tagged tagged() {
    return new Tagged() {
      @Override
      public Class<? extends Annotation> annotationType() {
        return Tagged.class;
      }
    };
  }
}
