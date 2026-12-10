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
package io.crysknife.tests.templates.cycle;

import java.io.IOException;
import java.util.Arrays;

import jakarta.annotation.PostConstruct;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;

import elemental2.dom.HTMLDivElement;
import elemental2.dom.HTMLPreElement;
import io.crysknife.client.BeanManager;
import io.crysknife.client.IsElement;
import io.crysknife.ui.navigation.client.annotation.Page;
import io.crysknife.ui.templates.client.annotation.DataField;
import io.crysknife.ui.templates.client.annotation.Templated;

/**
 * Checks the proxy of a circular dependency in compiled code, where the proxy and the bean it
 * delegates to are wrapped in JS proxies. The results are written as "name=value" lines.
 */
@Singleton
@Page(path = "CyclePage")
@Templated(inline = """
    <div data-field="root" id="cycle-page"><pre data-field="result" id="cycle-result"></pre></div>
    """)
public class CyclePage implements IsElement<HTMLDivElement> {

  @Inject
  @DataField
  HTMLDivElement root;

  @Inject
  @DataField
  HTMLPreElement result;

  @Inject
  BeanManager beanManager;

  private final StringBuilder lines = new StringBuilder();

  @Override
  public HTMLDivElement getElement() {
    return root;
  }

  @PostConstruct
  void init() {
    CycleOne one = beanManager.lookupBean(CycleOne.class).getInstance();
    put("equalsSelf", one.equals(one));
    put("equalsBean", one.equals(one.self()));
    put("hashCode", one.hashCode() == one.self().hashCode());
    put("firstOf", one.firstOf(Arrays.asList("a", "b")));
    put("max", one.max(3, 7));
    one.setValue("v");
    put("value", one.getValue() + "/" + one.self().getValue());
    put("describe", one.describe());
    put("cycle", one.two().one() == one);
    try {
      put("load", one.load("x"));
      one.load("");
      put("checked", "no exception");
    } catch (IOException e) {
      put("checked", e.getMessage());
    }
    int destroyed = CycleOne.destroyed;
    beanManager.destroyBean(one);
    put("destroyed", CycleOne.destroyed - destroyed);
    put("recreated", beanManager.lookupBean(CycleOne.class).getInstance() != one);
    result.textContent = lines.toString();
  }

  private void put(String name, Object value) {
    lines.append(name).append('=').append(value).append('\n');
  }
}
