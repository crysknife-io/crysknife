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

package io.crysknife;

import java.net.URI;
import java.nio.file.Files;
import java.util.List;
import java.util.Set;

import javax.annotation.processing.AbstractProcessor;
import javax.annotation.processing.RoundEnvironment;
import javax.lang.model.SourceVersion;
import javax.lang.model.element.TypeElement;
import javax.tools.JavaFileObject;
import javax.tools.SimpleJavaFileObject;
import javax.tools.ToolProvider;

import io.crysknife.generator.context.IOCContext;
import io.github.classgraph.ScanResult;
import org.junit.Test;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/** The context is static, so it must not outlive the compilation it belongs to. */
public class ContextHolderTest {

  @Test
  public void contextIsReleasedInTheLastRound() throws Exception {
    Recorder recorder = new Recorder();
    String source = "package test.q; @io.crysknife.annotation.Application public class App {}";
    JavaFileObject app = new SimpleJavaFileObject(URI.create("string:///test/q/App.java"),
        JavaFileObject.Kind.SOURCE) {
      @Override
      public CharSequence getCharContent(boolean ignoreEncodingErrors) {
        return source;
      }
    };
    String out = Files.createTempDirectory("crysknife-context-holder").toString();
    var task = ToolProvider.getSystemJavaCompiler().getTask(null, null, diagnostic -> { },
        List.of("-proc:only", "-d", out, "-s", out, "-classpath",
            System.getProperty("java.class.path")),
        null, List.of(app));
    task.setProcessors(List.of(new ApplicationProcessor(), new AfterBurnFactoryProcessor(),
        new BeanManagerGeneratorProcessor(), recorder));
    task.call();

    assertNotNull("the context is there while the rounds run", recorder.context);
    assertNull(ContextHolder.getInstance().getContext());
    ScanResult scan = recorder.context.getGenerationContext().getScanResult();
    try {
      scan.getAllClasses();
    } catch (IllegalArgumentException e) {
      assertTrue(e.getMessage(), e.getMessage().contains("closed"));
      return;
    }
    fail("the class path scan must be closed");
  }

  /** Sees every round after the crysknife processors and keeps the context they shared. */
  private static class Recorder extends AbstractProcessor {
    private IOCContext context;

    @Override
    public SourceVersion getSupportedSourceVersion() {
      return SourceVersion.latestSupported();
    }

    @Override
    public Set<String> getSupportedAnnotationTypes() {
      return Set.of("*");
    }

    @Override
    public boolean process(Set<? extends TypeElement> annotations, RoundEnvironment round) {
      if (context == null) {
        context = ContextHolder.getInstance().getContext();
      }
      return false;
    }
  }
}
