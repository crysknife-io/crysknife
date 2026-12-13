/*
 *
 * Copyright © 2020 ${name}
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
package io.crysknife.generator.context.oracle;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.List;

import javax.annotation.processing.Filer;
import javax.annotation.processing.FilerException;
import javax.lang.model.element.Element;
import javax.lang.model.element.PackageElement;
import javax.tools.FileObject;
import javax.tools.JavaFileManager.Location;
import javax.tools.StandardLocation;

import com.google.auto.common.MoreElements;
import io.crysknife.exception.GenerationException;

/**
 * Finds resources through the class loader of the processor and the {@code Filer}. A resource is
 * read through {@link FileObject#openInputStream()}: with Turbine it is not a file on disk.
 */
public class ResourceOracleImpl implements ResourceOracle {

  private static final String REOPEN = "Attempt to reopen a file for path ";

  private static final List<Location> LOCATIONS = List.of(StandardLocation.SOURCE_PATH,
      StandardLocation.SOURCE_OUTPUT, StandardLocation.CLASS_PATH, StandardLocation.CLASS_OUTPUT,
      StandardLocation.ANNOTATION_PROCESSOR_PATH);

  private final Filer filer;
  private final ClassLoader classLoader;

  public ResourceOracleImpl(Filer filer, ClassLoader classLoader) {
    this.filer = filer;
    this.classLoader = classLoader;
  }

  @Override
  public Resource findResource(Element element, String relativeName) {
    PackageElement packageElement = element instanceof PackageElement ? (PackageElement) element
        : MoreElements.getPackage(element);
    return findResource(packageElement.getQualifiedName().toString(), relativeName);
  }

  Resource findResource(String packageName, String relativeName) {
    String path = new File(packageName.replace('.', '/')).toPath().resolve(relativeName)
        .normalize().toString().replace('\\', '/');
    Resource resource = fromClassLoader(path);
    for (int i = 0; resource == null && i < LOCATIONS.size(); i++) {
      resource = fromFiler(LOCATIONS.get(i), path);
    }
    return resource;
  }

  private Resource fromClassLoader(String path) {
    URL url = classLoader.getResource(path);
    if (url == null) {
      return null;
    }
    try (InputStream in = url.openStream()) {
      return new Resource(path, "processor class loader", in.readAllBytes());
    } catch (IOException e) {
      throw readError(path, url.toString(), e);
    }
  }

  private Resource fromFiler(Location location, String path) {
    FileObject file;
    try {
      file = filer.getResource(location, "", path);
    } catch (IllegalArgumentException e) {
      // a location this Filer does not support: Turbine's SOURCE_PATH
      return null;
    } catch (FilerException e) {
      return reopened(location, path, e);
    } catch (FileNotFoundException | NoSuchFileException e) {
      return null;
    } catch (IOException e) {
      throw readError(path, location.getName(), e);
    }
    try (InputStream in = file.openInputStream()) {
      return new Resource(path, location.getName(), in.readAllBytes());
    } catch (FileNotFoundException | NoSuchFileException e) {
      return null;
    } catch (IOException e) {
      throw readError(path, location.getName(), e);
    }
  }

  /**
   * javac does not let a processor read a file created in the same compilation, by another
   * processor for instance; the message of its exception is the only place it says where the file
   * is.
   */
  private Resource reopened(Location location, String path, FilerException e) {
    String message = String.valueOf(e.getMessage());
    if (!message.startsWith(REOPEN)) {
      throw readError(path, location.getName(), e);
    }
    Path file = new File(message.substring(REOPEN.length())).toPath();
    if (!Files.exists(file)) {
      return null;
    }
    try {
      return new Resource(path, location.getName(), Files.readAllBytes(file));
    } catch (IOException ioe) {
      throw readError(path, file.toString(), ioe);
    }
  }

  private static GenerationException readError(String path, String location, IOException e) {
    return new GenerationException(
        "Unable to read resource " + path + " from " + location + ": " + e.getMessage(), e);
  }
}
