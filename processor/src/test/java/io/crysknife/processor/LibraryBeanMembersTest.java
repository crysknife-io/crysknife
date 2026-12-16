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
import java.util.Map;

import io.crysknife.processor.ProcessorTestCompiler.Result;
import org.junit.Test;

import static org.junit.Assert.assertTrue;

/** A bean from a jar dependency is wired like a bean of the application. */
public class LibraryBeanMembersTest {

  private static final String APP = "package test.q;\n"
      + "import jakarta.inject.Inject;\n"
      + "import io.crysknife.annotation.Application;\n"
      + "@Application public class App { @Inject public test.lib.Listener listener; }\n";

  private static final String LISTENER = "package test.lib;\n"
      + "import jakarta.enterprise.context.ApplicationScoped;\n"
      + "import jakarta.enterprise.event.Observes;\n"
      + "@ApplicationScoped public class Listener {\n"
      + "  private void onPrivate(@Observes String event) {}\n"
      + "  void onPackagePrivate(@Observes Integer event) {}\n"
      + "  protected void onProtected(@Observes Long event) {}\n"
      + "}\n";

  private static final String HELPER = "package test.lib;\n"
      + "import jakarta.enterprise.event.Observes;\n"
      + "public class Helper {\n"
      + "  private void onEvent(@Observes String event) {}\n"
      + "}\n";

  @Test
  public void nonPublicObserversOfLibraryBeanAreSubscribed() throws IOException {
    Result result = ProcessorTestCompiler.compileAllWithLibrary(Map.of("App", APP),
        Map.of("test/lib/Listener", LISTENER));
    String factory = result.generated("test/lib/Listener_Factory.java");
    assertTrue(factory, factory.contains("subscribe(java.lang.String.class"));
    assertTrue(factory, factory.contains("subscribe(java.lang.Integer.class"));
    assertTrue(factory, factory.contains("subscribe(java.lang.Long.class"));
  }

  /** A class of a jar that is no bean is left alone, even if it has a private observer. */
  @Test
  public void annotatedMethodsOfLibraryClassThatIsNoBeanAreSkipped() throws IOException {
    Result result = ProcessorTestCompiler.compileAllWithLibrary(Map.of("App", APP),
        Map.of("test/lib/Listener", LISTENER, "test/lib/Helper", HELPER));
    assertTrue(result.failure, result.failure.isEmpty());
    // the generated J2CL code does not resolve on this classpath (javaemul): only the source counts
    assertTrue(result.errors.toString(),
        result.errors.stream().allMatch(e -> e.contains("javaemul.internal")));
    assertTrue(result.generated("test/lib/Listener_Factory.java"),
        !result.generated("test/lib/Listener_Factory.java").contains("Helper"));
  }
}
