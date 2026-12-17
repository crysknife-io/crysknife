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

/** Code for the JVM, with AspectJ weaving the lazy field injection. */
public class JrePlatform extends Platform {

  @Override
  public ExecutionEnv env() {
    return ExecutionEnv.JRE;
  }

  @Override
  public String templateDir() {
    return "jre";
  }

  @Override
  public String name() {
    return "jre";
  }

  @Override
  public MemberAccess memberAccess(IOCContext iocContext) {
    return new JreMemberAccess(iocContext);
  }

  @Override
  public AbstractBeanFactoryWriter beanFactoryWriter(IOCContext iocContext) {
    return new JreBeanFactoryWriter(iocContext);
  }

  @Override
  public AbstractBootstrapWriter bootstrapWriter(IOCContext iocContext) {
    return new JreBootstrapWriter(iocContext);
  }

  @Override
  public AbstractInterceptedSubclassWriter interceptedSubclassWriter(IOCContext iocContext) {
    return new JreInterceptedSubclassWriter(iocContext);
  }

  @Override
  public AbstractProxyWriter proxyWriter(IOCContext iocContext) {
    return new JreProxyWriter(iocContext);
  }

  @Override
  public List<Task> extraTasks(IOCContext iocContext, TreeLogger logger) {
    return List.of(new JreBeanInfoTask(iocContext, logger));
  }

  /** A WARNING, as before: JRE code is for tests, not for the browser. */
  @Override
  public Diagnostic.Kind modeMessageKind() {
    return Diagnostic.Kind.WARNING;
  }
}
