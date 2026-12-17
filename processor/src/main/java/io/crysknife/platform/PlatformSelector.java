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

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import javax.annotation.processing.ProcessingEnvironment;
import javax.tools.Diagnostic;

import io.crysknife.exception.GenerationException;
import io.crysknife.platform.gwt2.Gwt2Platform;
import io.crysknife.platform.j2cl.J2clPlatform;
import io.crysknife.platform.jre.JrePlatform;

/**
 * Chooses the target platform: the {@value #OPTION} processor option if it is set, otherwise the
 * classpath of the application being compiled (not the classpath the processor was loaded from:
 * the two differ once annotationProcessorPaths is used). GWT there means GWT2, else AspectJ means
 * JRE, otherwise J2CL.
 */
public final class PlatformSelector {

  public static final String OPTION = "crysknife.platform";

  private static final List<Supplier<Platform>> PLATFORMS =
      List.of(J2clPlatform::new, JrePlatform::new, Gwt2Platform::new);

  private static final String NAMES = PLATFORMS.stream().map(p -> p.get().name()).sorted()
      .collect(Collectors.joining(", "));

  private PlatformSelector() {}

  public static Platform select(ProcessingEnvironment env) {
    Platform platform = fromOption(env);
    if (platform == null) {
      platform = detect(env);
    }
    env.getMessager().printMessage(platform.modeMessageKind(),
        platform.env() + " generation mode.");
    return platform;
  }

  private static Platform fromOption(ProcessingEnvironment env) {
    String value = env.getOptions().get(OPTION);
    if (value == null) {
      return null;
    }
    String name = value.trim().toLowerCase(Locale.ROOT);
    Optional<Platform> platform =
        PLATFORMS.stream().map(Supplier::get).filter(p -> p.name().equals(name)).findFirst();
    if (platform.isEmpty()) {
      String message = "Unknown " + OPTION + " '" + value + "', expected one of: " + NAMES;
      env.getMessager().printMessage(Diagnostic.Kind.ERROR, message);
      throw new GenerationException(message);
    }
    return platform.get();
  }

  private static Platform detect(ProcessingEnvironment env) {
    if (env.getElementUtils().getTypeElement("com.google.gwt.core.client.GWT") != null) {
      return new Gwt2Platform();
    }
    if (env.getElementUtils().getTypeElement("org.aspectj.lang.ProceedingJoinPoint") != null) {
      return new JrePlatform();
    }
    return new J2clPlatform();
  }
}
