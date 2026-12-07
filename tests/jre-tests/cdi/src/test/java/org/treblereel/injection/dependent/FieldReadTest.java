/*
 * Copyright © 2020 Treblereel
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
package org.treblereel.injection.dependent;

import org.junit.Test;
import org.treblereel.AbstractTest;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;

/** Reading an injected field gives the one instance injected, however often it is read. */
public class FieldReadTest extends AbstractTest {

  @Test
  public void testDependentFieldIsCreatedOnce() {
    CountedDependentHolder holder =
        app.beanManager.lookupBean(CountedDependentHolder.class).getInstance();
    CountedDependent first = holder.counted();
    int created = CountedDependent.created;

    for (int i = 0; i < 10; i++) {
      assertSame(first, holder.counted());
    }

    assertEquals(created, CountedDependent.created);
  }
}
