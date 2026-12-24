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
package io.crysknife.platform.jre;

import java.util.ArrayList;
import java.util.List;

import javax.lang.model.element.ExecutableElement;

import io.crysknife.generator.context.IOCContext;
import io.crysknife.platform.AbstractInterceptedSubclassWriter;
import io.crysknife.util.TypeUtils;

/**
 * On the JRE, {@code getMethod()} of the invocation context is the intercepted method of the bean:
 * the subclass looks it up reflectively once.
 */
public class JreInterceptedSubclassWriter extends AbstractInterceptedSubclassWriter {

  public JreInterceptedSubclassWriter(IOCContext iocContext) {
    super(iocContext);
  }

  @Override
  protected void platformData(ExecutableElement element, Method method) {
    List<String> lookup = new ArrayList<>();
    lookup.add(TypeUtils.classLiteral(types, element.getEnclosingElement().asType()));
    lookup.add("\"" + method.getName() + "\"");
    element.getParameters()
        .forEach(p -> lookup.add(TypeUtils.classLiteral(types, p.asType())));
    method.setReflectiveLookup(String.join(", ", lookup));
  }
}
