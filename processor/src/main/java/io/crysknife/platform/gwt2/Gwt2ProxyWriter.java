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
package io.crysknife.platform.gwt2;

import java.util.Collections;
import java.util.List;
import java.util.Set;

import javax.lang.model.element.ExecutableElement;

import io.crysknife.generator.context.IOCContext;
import io.crysknife.platform.AbstractProxyWriter;

/**
 * GWT2 dispatches an override of a generic default method correctly (checked in the spike): the
 * proxy needs no bridges.
 */
public class Gwt2ProxyWriter extends AbstractProxyWriter {

  public Gwt2ProxyWriter(IOCContext iocContext) {
    super(iocContext);
  }

  @Override
  protected Set<String> bridges(List<ExecutableElement> candidates) {
    return Collections.emptySet();
  }
}
