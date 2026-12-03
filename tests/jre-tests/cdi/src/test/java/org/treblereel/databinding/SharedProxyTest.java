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
package org.treblereel.databinding;

import elemental2.dom.HTMLInputElement;
import io.crysknife.ui.databinding.internal.BindableProxy;
import org.junit.Test;
import org.treblereel.AbstractTest;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Proxies publish changes to property listeners; each DataBinder owns the agent that listens.
 */
public class SharedProxyTest extends AbstractTest {

  private final FakeInputAccessor accessor = new FakeInputAccessor();

  @Test
  public void testUnbindAllDetachesAgentFromProxy() {
    BindableProxy<?> proxy = (BindableProxy<?>) app.userBinder.getModel();
    app.userBinder.getAgent().bind(new HTMLInputElement(), "name", null, accessor);
    int bound = proxy.propertyListenerCount();
    assertTrue(bound >= 1);

    app.userBinder.unbind();

    assertEquals(bound - 1, proxy.propertyListenerCount());
  }
}
