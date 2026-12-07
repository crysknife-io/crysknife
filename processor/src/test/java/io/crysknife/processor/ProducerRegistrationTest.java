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

import static org.junit.Assert.assertEquals;

/** Every bean and producer is registered with the bean manager exactly once. */
public class ProducerRegistrationTest {

  private static final String APP = "package test.q;\n"
      + "import jakarta.inject.Inject;\n"
      + "import io.crysknife.annotation.Application;\n"
      + "@Application public class App { @Inject public Holder holder; }\n";

  private static final String WIDGET = "package test.q;\n"
      + "public interface Widget {}\n";

  private static final String SPECIAL = "package test.q;\n"
      + "import java.lang.annotation.*;\n"
      + "import jakarta.inject.Qualifier;\n"
      + "@Qualifier @Retention(RetentionPolicy.RUNTIME)\n"
      + "@Target({ElementType.FIELD, ElementType.METHOD, ElementType.PARAMETER, ElementType.TYPE})\n"
      + "public @interface Special {}\n";

  private static final String PRODUCER = "package test.q;\n"
      + "import jakarta.enterprise.context.Dependent;\n"
      + "import jakarta.enterprise.inject.Produces;\n"
      + "public class WidgetProducer {\n"
      + "  @Produces @Dependent public Widget plain() { return new Widget() {}; }\n"
      + "  @Produces @Dependent @Special public Widget special() { return new Widget() {}; }\n"
      + "}\n";

  private static final String HOLDER = "package test.q;\n"
      + "import jakarta.enterprise.context.ApplicationScoped;\n"
      + "import jakarta.inject.Inject;\n"
      + "@ApplicationScoped public class Holder {\n"
      + "  @Inject public Widget one;\n"
      + "  @Inject public Widget two;\n"
      + "  @Inject @Special public Widget three;\n"
      + "  @Inject @Special public Widget four;\n"
      + "}\n";

  @Test
  public void producerInjectedSeveralTimesIsRegisteredOncePerMethod() throws IOException {
    Result result = ProcessorTestCompiler.compileAll(Map.of("App", APP, "Widget", WIDGET, "Special",
        SPECIAL, "WidgetProducer", PRODUCER, "Holder", HOLDER));
    // the generated J2CL code does not resolve on this classpath (javaemul): only the source counts
    String beanManager = result.generated("io/crysknife/client/BeanManagerImpl.java");
    assertEquals(beanManager, 2, count(beanManager, "register(new Builder(test.q.Widget.class"));
    assertEquals(beanManager, 1, count(beanManager, "register(new Builder(test.q.Holder.class"));
  }

  private static int count(String text, String fragment) {
    int count = 0;
    for (int i = text.indexOf(fragment); i >= 0; i = text.indexOf(fragment, i + 1)) {
      count++;
    }
    return count;
  }
}
