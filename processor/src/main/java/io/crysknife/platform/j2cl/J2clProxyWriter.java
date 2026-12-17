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
package io.crysknife.platform.j2cl;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import javax.lang.model.element.ExecutableElement;

import io.crysknife.generator.context.IOCContext;
import io.crysknife.platform.AbstractProxyWriter;
import org.treblereel.j2cl.processors.utils.J2CLUtils;

/**
 * J2CL names a default method by its own erasure; a proxy override of a different erasure does
 * not replace it, so the proxy forwards those names explicitly.
 */
public class J2clProxyWriter extends AbstractProxyWriter {

  private final J2CLUtils j2CLUtils;

  public J2clProxyWriter(IOCContext iocContext) {
    super(iocContext);
    this.j2CLUtils =
        new J2CLUtils(iocContext.getGenerationContext().getProcessingEnvironment());
  }

  @Override
  protected Set<String> bridges(List<ExecutableElement> candidates) {
    return candidates.stream().map(j2CLUtils::getMethodMangledName)
        .collect(Collectors.toCollection(LinkedHashSet::new));
  }
}
