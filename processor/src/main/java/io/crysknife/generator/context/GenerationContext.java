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

package io.crysknife.generator.context;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import javax.annotation.processing.ProcessingEnvironment;
import javax.annotation.processing.RoundEnvironment;
import javax.lang.model.element.TypeElement;
import javax.lang.model.util.Elements;
import javax.lang.model.util.Types;

import io.crysknife.annotation.Application;
import io.crysknife.generator.context.oracle.ResourceOracle;
import io.crysknife.generator.context.oracle.ResourceOracleImpl;
import io.crysknife.logger.TreeLogger;
import io.crysknife.platform.Platform;
import io.crysknife.platform.PlatformSelector;
import io.github.classgraph.ClassGraph;
import io.github.classgraph.ScanResult;


/**
 * @author Dmitrii Tikhomirov Created by treblereel 2/21/19
 */
public class GenerationContext {

  private final TypeElement application;
  private final RoundEnvironment roundEnvironment;
  private final ProcessingEnvironment processingEnvironment;
  private final ScanResult scanResult;
  private final ResourceOracle resourceOracle;
  private final Platform platform;

  private final String[] disabled = {"io.crysknife.generator", "io.crysknife.validation",
      "io.crysknife.util", "io.crysknife.task", "io.crysknife.processor", "io.crysknife.logger",
      "io.crysknife.definition", "io.crysknife.com.google", "io.crysknife.client.utils",
      "io.crysknife.platform"};

  private final String[] enabled = {"io.crysknife"};

  public GenerationContext(TypeElement application, RoundEnvironment roundEnvironment,
      ProcessingEnvironment processingEnvironment, TreeLogger logger) {
    this.application = application;
    this.roundEnvironment = roundEnvironment;
    this.processingEnvironment = processingEnvironment;
    this.resourceOracle = new ResourceOracleImpl(processingEnvironment.getFiler(),
        GenerationContext.class.getClassLoader());

    Application applicationAnnotation = application.getAnnotation(Application.class);

    if (applicationAnnotation.packages().length > 0) {
      List<String> packages = new ArrayList<>(Arrays.asList(applicationAnnotation.packages()));
      packages.addAll(Arrays.asList(enabled));
      scanResult = scan().acceptPackages(packages.toArray(new String[packages.size()]))
          .rejectPackages(disabled).scan();
    } else {
      scanResult = scan().rejectPackages(disabled).scan();
    }

    logger.log(TreeLogger.Type.DEBUG,
        String.format("found classes   : %s", scanResult.getAllClasses().size()));
    logger.log(TreeLogger.Type.DEBUG,
        String.format("found resources : %s", scanResult.getAllResources().size()));
    logger.log(TreeLogger.Type.DEBUG,
        String.format("found interfaces: %s", scanResult.getAllInterfaces().size()));

    platform = PlatformSelector.select(processingEnvironment);
    logger.log(TreeLogger.INFO, "Current generation mode: " + platform.env());
  }

  /** The target platform; ask it for the platform's backends instead of checking which it is. */
  public Platform getPlatform() {
    return platform;
  }

  /** @deprecated ask {@link #getPlatform()} for a backend instead of checking the platform. */
  @Deprecated
  public ExecutionEnv getExecutionEnv() {
    return platform.env();
  }

  /**
   * The class path scan. Annotated members of any visibility count: a bean from a jar dependency
   * has private observers, package-private bound fields and protected lifecycle methods, which the
   * compiler's model of the round does not list.
   */
  private static ClassGraph scan() {
    return new ClassGraph().enableClassInfo().enableMethodInfo().enableFieldInfo()
        .ignoreMethodVisibility().ignoreFieldVisibility().enableAnnotationInfo();
  }

  public Elements getElements() {
    return processingEnvironment.getElementUtils();
  }

  public Types getTypes() {
    return processingEnvironment.getTypeUtils();
  }

  public RoundEnvironment getRoundEnvironment() {
    return roundEnvironment;
  }

  public ProcessingEnvironment getProcessingEnvironment() {
    return processingEnvironment;
  }

  public ResourceOracle getResourceOracle() {
    return resourceOracle;
  }

  public ScanResult getScanResult() {
    return scanResult;
  }

  public TypeElement getApplication() {
    return application;
  }
}
