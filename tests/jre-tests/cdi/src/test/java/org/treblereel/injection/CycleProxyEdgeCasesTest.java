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
package org.treblereel.injection;

import java.io.IOException;
import java.util.Arrays;

import io.crysknife.client.BeanManager;
import org.junit.Test;
import org.treblereel.AbstractTest;
import org.treblereel.injection.cycle.edge.EdgeCycleOne;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class CycleProxyEdgeCasesTest extends AbstractTest {

  private EdgeCycleOne one() {
    return app.beanManager.lookupBean(EdgeCycleOne.class).getInstance();
  }

  @Test
  public void testProxyEqualsItselfAndTheBeanItWraps() {
    EdgeCycleOne one = one();
    assertTrue(one.equals(one));
    assertTrue(one.equals(one.self()));
    assertEquals(one.self().hashCode(), one.hashCode());
  }

  @Test
  public void testGenericAndInheritedMethodsAreDelegated() {
    EdgeCycleOne one = one();
    assertEquals("a", one.firstOf(Arrays.asList("a", "b")));
    assertEquals(Integer.valueOf(7), one.max(3, 7));
    one.setValue("value");
    assertEquals("value", one.getValue());
    assertEquals("value", one.self().getValue());
    assertEquals("edge", one.describe());
    EdgeCycleOne viaTwo = one.two().one();
    assertSame(viaTwo, viaTwo.two().one());
  }

  @Test
  public void testCheckedExceptionsAreDelegated() throws IOException {
    EdgeCycleOne one = one();
    assertEquals("loaded x", one.load("x"));
    try {
      one.load("");
      fail("expected IOException");
    } catch (IOException e) {
      assertEquals("empty name", e.getMessage());
    }
  }

  @Test
  public void testDestroyBeanDestroysTheProxiedBean() {
    BeanManager beanManager = app.beanManager;
    EdgeCycleOne one = one();
    int destroyed = EdgeCycleOne.destroyed;
    beanManager.destroyBean(one);
    assertEquals(destroyed + 1, EdgeCycleOne.destroyed);

    EdgeCycleOne next = one();
    assertNotSame(one, next);
    assertEquals("edge", next.describe());
  }
}
