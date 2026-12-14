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

package io.crysknife.processor;

import java.io.IOException;
import java.util.List;
import java.util.Map;

import io.crysknife.processor.ProcessorTestCompiler.Result;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * The generation mode follows the classpath of the application being compiled, not the classpath
 * the processor itself was loaded from: AspectJ among the compiled types means JRE, otherwise
 * J2CL. The processor's own classpath has no AspectJ in these tests.
 */
public class ExecutionEnvDetectionTest {

  private static final String JRE_MODE = "JRE generation mode";
  private static final String J2CL_MODE = "J2CL generation mode";

  private static final String APP = "package test.q;\n"
      + "import io.crysknife.annotation.Application;\n"
      + "@Application public class App {}\n";

  private static final String JOIN_POINT = "package org.aspectj.lang;\n"
      + "public interface ProceedingJoinPoint {}\n";

  @Test
  public void aspectjVisibleToTheCompilationSelectsJre() throws IOException {
    Result result = ProcessorTestCompiler
        .compile(Map.of("App", APP, "org/aspectj/lang/ProceedingJoinPoint", JOIN_POINT));

    assertTrue(result.warnings.toString(), result.hasWarning(JRE_MODE));
  }

  @Test
  public void noAspectjSelectsJ2cl() throws IOException {
    Result result = ProcessorTestCompiler.compile(Map.of("App", APP));

    assertFalse(result.warnings.toString(), result.hasWarning(JRE_MODE));
    // a J2CL build stays free of warnings, so -Werror builds keep compiling
    assertFalse(result.warnings.toString(), result.hasWarning(J2CL_MODE));
  }

  @Test
  public void optionSelectsJreWithoutAspectj() throws IOException {
    Result result = ProcessorTestCompiler.compileWithOptions(Map.of("App", APP),
        List.of("-Acrysknife.platform=jre"));

    assertTrue(result.warnings.toString(), result.hasWarning(JRE_MODE));
  }

  @Test
  public void optionWinsOverAspectj() throws IOException {
    Result result = ProcessorTestCompiler.compileWithOptions(
        Map.of("App", APP, "org/aspectj/lang/ProceedingJoinPoint", JOIN_POINT),
        List.of("-Acrysknife.platform=j2cl"));

    assertFalse(result.warnings.toString(), result.hasWarning(JRE_MODE));
    // a J2CL build stays free of warnings, so -Werror builds keep compiling
    assertFalse(result.warnings.toString(), result.hasWarning(J2CL_MODE));
  }

  @Test
  public void unknownPlatformIsAnError() throws IOException {
    Result result = ProcessorTestCompiler.compileWithOptions(Map.of("App", APP),
        List.of("-Acrysknife.platform=gwt3"));

    assertTrue(result.errors.toString(), result.errors.stream()
        .anyMatch(error -> error.contains("gwt3") && error.contains("j2cl, jre")));
  }
}
