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
   * CDI: qualifier members take part in resolution unless {@code @Nonbinding}, so
   * {@code @Color("blue") Paint} is unsatisfied when only {@code @Color("red")} exists.
   */
  @Test
  public void qualifierMembersAreIgnoredAtCompileTime() {
    assertEquals(RedPaint.class, holder(QualifierMemberHolder.class).paint.getClass());
  }

  /**
   * CDI: same as above for programmatic lookup.
   */
  @Test
  public void qualifierMembersAreIgnoredAtRuntime() {
    assertEquals(RedPaint.class,
        app.beanManager.lookupBean(Paint.class, color("blue")).getInstance().getClass());
  }

  /**
   * CDI: two beans match {@code @Tagged Tool}, which is an ambiguous dependency (deployment
   * error). crysknife silently injects one of them.
   */
  @Test
  public void ambiguousQualifiedInjectionPicksOneBean() {
    Tool tool = holder(AmbiguousQualifierHolder.class).tool;
    assertTrue(tool instanceof Hammer || tool instanceof Wrench);
  }

  /**
   * The runtime lookup for the same type and qualifier does report the ambiguity, so compile-time
   * and runtime resolution disagree.
   */
  @Test
  public void ambiguousQualifiedLookupFailsAtRuntime() {
    try {
      app.beanManager.lookupBean(Tool.class, tagged());
      fail("expected an ambiguous resolution error");
    } catch (IOCResolutionException expected) {
      // runtime resolution is CDI-like here
    }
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
   * CDI: {@code Store<String>} resolves to StringStore for constructor parameters as well.
   * crysknife resolves generic constructor parameters by erasure only, so creating the bean fails
   * with an ambiguous resolution between StringStore and IntStore.
   */
  @Test
  public void genericConstructorInjectionIsResolvedByErasure() {
    try {
      holder(GenericConstructorHolder.class);
      fail("expected an ambiguous resolution error");
    } catch (IOCResolutionException expected) {
      assertTrue(expected.getMessage().contains("Multiple beans matched"));
    }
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

  private static Tagged tagged() {
    return new Tagged() {
      @Override
      public Class<? extends Annotation> annotationType() {
        return Tagged.class;
      }
    };
  }
}
