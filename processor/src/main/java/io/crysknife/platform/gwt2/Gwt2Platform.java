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

import java.util.List;

import javax.tools.Diagnostic;

import io.crysknife.generator.context.ExecutionEnv;
import io.crysknife.generator.context.IOCContext;
import io.crysknife.logger.TreeLogger;
import io.crysknife.platform.AbstractBeanFactoryWriter;
import io.crysknife.platform.AbstractBootstrapWriter;
import io.crysknife.platform.AbstractInterceptedSubclassWriter;
import io.crysknife.platform.AbstractProxyWriter;
import io.crysknife.platform.MemberAccess;
import io.crysknife.platform.Platform;
import io.crysknife.task.Task;

/**
 * Code for GWT 2: JS {@code Proxy} lazy fields keyed by {@code Impl.getNameOf}, and JSNI accessors
 * for the members Java cannot reach, written at the end of the round.
 */
public class Gwt2Platform extends Platform {

  private Gwt2Accessors accessors;

  @Override
  public ExecutionEnv env() {
    return ExecutionEnv.GWT2;
  }

  @Override
  public String templateDir() {
    return "gwt2";
  }

  @Override
  public String name() {
    return "gwt2";
  }

  @Override
  public MemberAccess memberAccess(IOCContext iocContext) {
    return new Gwt2MemberAccess(iocContext, accessors(iocContext));
  }

  @Override
  public AbstractBeanFactoryWriter beanFactoryWriter(IOCContext iocContext) {
    return new Gwt2BeanFactoryWriter(iocContext, new Gwt2LazyFields(accessors(iocContext)));
  }

  @Override
  public AbstractBootstrapWriter bootstrapWriter(IOCContext iocContext) {
    return new Gwt2BootstrapWriter(iocContext, new Gwt2LazyFields(accessors(iocContext)));
  }

  @Override
  public AbstractInterceptedSubclassWriter interceptedSubclassWriter(IOCContext iocContext) {
    return new Gwt2InterceptedSubclassWriter(iocContext);
  }

  @Override
  public AbstractProxyWriter proxyWriter(IOCContext iocContext) {
    return new Gwt2ProxyWriter(iocContext);
  }

  /** A NOTE: GWT2 builds stay free of warnings. */
  @Override
  public Diagnostic.Kind modeMessageKind() {
    return Diagnostic.Kind.NOTE;
  }

  @Override
  public List<Task> finalTasks(IOCContext iocContext, TreeLogger logger) {
    Gwt2Accessors all = accessors(iocContext);
    return List.of(all::write);
  }

  /** One registry per compilation: the platform lives as long as its generation context. */
  private Gwt2Accessors accessors(IOCContext iocContext) {
    if (accessors == null) {
      accessors =
          new Gwt2Accessors(iocContext.getGenerationContext().getProcessingEnvironment());
    }
    return accessors;
  }
}
