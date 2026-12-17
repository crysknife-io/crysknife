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
package io.crysknife.platform;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import javax.tools.Diagnostic;

import io.crysknife.generator.api.Generator;
import io.crysknife.generator.context.ExecutionEnv;
import io.crysknife.generator.context.IOCContext;
import io.crysknife.logger.TreeLogger;
import io.crysknife.task.Task;

/**
 * A target platform of the generated code. It is chosen once per compilation by
 * {@link PlatformSelector} and is the only place that knows how code is generated for its target:
 * everything platform-specific is produced by the backends it creates.
 */
public abstract class Platform {

  /** The identifier of this platform. */
  public abstract ExecutionEnv env();

  /** The directory of this platform's templates, under {@code templates/}. */
  public abstract String templateDir();

  /** The value of the {@code crysknife.platform} option that selects this platform. */
  public abstract String name();

  /** How generated code reaches the members of a bean. */
  public abstract MemberAccess memberAccess(IOCContext iocContext);

  /** Renders the factories of managed beans. */
  public abstract AbstractBeanFactoryWriter beanFactoryWriter(IOCContext iocContext);

  /** Renders the bootstrap of the application. */
  public abstract AbstractBootstrapWriter bootstrapWriter(IOCContext iocContext);

  /** Renders the subclass of a bean that runs its interceptors. */
  public abstract AbstractInterceptedSubclassWriter interceptedSubclassWriter(
      IOCContext iocContext);

  /** Renders the proxy of a {@code @CircularDependency} bean. */
  public abstract AbstractProxyWriter proxyWriter(IOCContext iocContext);

  /**
   * How the processor reports that it generates for this platform. J2CL builds stay free of
   * warnings, so that builds failing on warnings keep compiling.
   */
  public abstract Diagnostic.Kind modeMessageKind();

  /** Tasks only this platform runs, after the factories are generated. */
  public List<Task> extraTasks(IOCContext iocContext, TreeLogger logger) {
    return List.of();
  }

  /**
   * Tasks only this platform runs, last, from the bean manager step: after every factory, the
   * bootstrap and every generator's after-step are generated.
   */
  public List<Task> finalTasks(IOCContext iocContext, TreeLogger logger) {
    return List.of();
  }

  /**
   * Why a generator is skipped on this platform: present when its {@code @Generator(platforms)}
   * lists others only; empty when it lists none or this one.
   */
  public Optional<String> unsupportedGenerator(Class<?> generatorType) {
    Generator generator = generatorType.getAnnotation(Generator.class);
    if (generator == null || generator.platforms().length == 0
        || Arrays.asList(generator.platforms()).contains(name())) {
      return Optional.empty();
    }
    return Optional.of("Generator " + generatorType.getName() + " does not support the " + name()
        + " platform, only: " + String.join(", ", generator.platforms()) + "; skipped");
  }
}
