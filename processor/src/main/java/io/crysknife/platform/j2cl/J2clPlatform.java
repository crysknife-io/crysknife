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

import javax.tools.Diagnostic;

import io.crysknife.generator.context.ExecutionEnv;
import io.crysknife.generator.context.IOCContext;
import io.crysknife.platform.AbstractBeanFactoryWriter;
import io.crysknife.platform.AbstractBootstrapWriter;
import io.crysknife.platform.AbstractInterceptedSubclassWriter;
import io.crysknife.platform.AbstractProxyWriter;
import io.crysknife.platform.MemberAccess;
import io.crysknife.platform.Platform;

/** Code for J2CL and the Closure Compiler. */
public class J2clPlatform extends Platform {

  @Override
  public ExecutionEnv env() {
    return ExecutionEnv.J2CL;
  }

  @Override
  public String templateDir() {
    return "j2cl";
  }

  @Override
  public String name() {
    return "j2cl";
  }

  @Override
  public MemberAccess memberAccess(IOCContext iocContext) {
    return new J2clMemberAccess(iocContext);
  }

  @Override
  public AbstractBeanFactoryWriter beanFactoryWriter(IOCContext iocContext) {
    return new J2clBeanFactoryWriter(iocContext);
  }

  @Override
  public AbstractBootstrapWriter bootstrapWriter(IOCContext iocContext) {
    return new J2clBootstrapWriter(iocContext);
  }

  @Override
  public AbstractInterceptedSubclassWriter interceptedSubclassWriter(IOCContext iocContext) {
    return new J2clInterceptedSubclassWriter(iocContext);
  }

  @Override
  public AbstractProxyWriter proxyWriter(IOCContext iocContext) {
    return new J2clProxyWriter(iocContext);
  }

  /** A NOTE: the default platform, nothing to warn about. */
  @Override
  public Diagnostic.Kind modeMessageKind() {
    return Diagnostic.Kind.NOTE;
  }
}
