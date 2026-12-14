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

package io.crysknife.platform;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.Test;

import static org.junit.Assert.assertTrue;

/**
 * Keeps the code of each target platform in its own package: nothing outside
 * {@code io.crysknife.platform} checks which platform it generates for, the platform packages do
 * not depend on each other, and no template branches on the platform.
 */
public class PlatformBoundaryTest {

  private static final Path SOURCES = Paths.get("src/main/java/io/crysknife");
  private static final Path TEMPLATES = Paths.get("src/main/resources/templates");
  private static final String PLATFORM = "platform/";
  private static final List<String> PLATFORMS = List.of("j2cl", "jre", "gwt2");

  /** Where the platform is chosen: the only places outside the platform packages that name it. */
  private static final Set<String> SELECTION =
      Set.of("generator/context/ExecutionEnv.java", "generator/context/GenerationContext.java");

  /** Files still to be split into platform backends; emptied as the split progresses. */
  private static final Set<String> KNOWN_OFFENDERS = Set.of("generator/ManagedBeanGenerator.java",
      "generator/BootstrapperGenerator.java", "generator/ProxyGenerator.java",
      "generator/InterceptedSubclassGenerator.java", "generator/helpers/MethodCallGenerator.java",
      "util/GenerationUtils.java", "task/BeanInfoGenerator.java", "managedbean.ftlh",
      "bootstrap.ftlh", "methodcall.ftlh", "intercepted.ftlh");

  private static final Pattern PLATFORM_CHECK = Pattern.compile(
      "\\bExecutionEnv\\b|getExecutionEnv|\\bJ2CLUtils\\b|io\\.crysknife\\.platform\\.(j2cl|jre|gwt2)");

  private static final Pattern TEMPLATE_FLAG = Pattern.compile("<#if !?jre|\\$\\{jre");

  @Test
  public void noPlatformChecksOutsidePlatformPackages() {
    List<String> offenders = files(SOURCES, ".java").stream()
        .filter(file -> !relative(SOURCES, file).startsWith(PLATFORM))
        .filter(file -> !SELECTION.contains(relative(SOURCES, file)))
        .filter(file -> !KNOWN_OFFENDERS.contains(relative(SOURCES, file)))
        .filter(file -> PLATFORM_CHECK.matcher(read(file)).find())
        .map(file -> relative(SOURCES, file)).collect(Collectors.toList());

    assertTrue("Platform checks outside io.crysknife.platform: " + offenders,
        offenders.isEmpty());
  }

  /** io.crysknife.platform itself chooses the platform, so it may name every one of them. */
  @Test
  public void platformPackagesDoNotImportEachOther() {
    List<String> offenders = files(SOURCES, ".java").stream()
        .filter(file -> PLATFORMS.stream()
            .anyMatch(own -> relative(SOURCES, file).startsWith(PLATFORM + own + "/")))
        .filter(file -> PLATFORMS.stream().anyMatch(other -> {
          String own = relative(SOURCES, file).substring(PLATFORM.length());
          return !own.startsWith(other + "/")
              && read(file).contains("io.crysknife.platform." + other + ".");
        })).map(file -> relative(SOURCES, file)).collect(Collectors.toList());

    assertTrue("Platform packages that use another platform: " + offenders,
        offenders.isEmpty());
  }

  @Test
  public void templatesHaveNoPlatformFlag() {
    List<String> offenders = files(TEMPLATES, ".ftlh").stream()
        .filter(file -> !KNOWN_OFFENDERS.contains(relative(TEMPLATES, file)))
        .filter(file -> TEMPLATE_FLAG.matcher(read(file)).find())
        .map(file -> relative(TEMPLATES, file)).collect(Collectors.toList());

    assertTrue("Templates that branch on the platform: " + offenders, offenders.isEmpty());
  }

  private static List<Path> files(Path root, String extension) {
    try (Stream<Path> walk = Files.walk(root)) {
      return walk.filter(Files::isRegularFile)
          .filter(file -> file.toString().endsWith(extension)).collect(Collectors.toList());
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  private static String relative(Path root, Path file) {
    return root.relativize(file).toString().replace('\\', '/');
  }

  private static String read(Path file) {
    try {
      return Files.readString(file);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }
}
