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
package io.crysknife.generator.context.oracle;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.Reader;
import java.io.Writer;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Map;

import javax.annotation.processing.Filer;
import javax.annotation.processing.FilerException;
import javax.lang.model.element.Element;
import javax.tools.FileObject;
import javax.tools.JavaFileManager.Location;
import javax.tools.JavaFileObject;
import javax.tools.StandardLocation;

import io.crysknife.exception.GenerationException;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * Resource lookup with the Filers of javac and Turbine: a resource is read through
 * {@link FileObject#openInputStream()}, it need not be a file on disk.
 */
public class ResourceOracleImplTest {

  private static final String TEMPLATE = "test/r/Widget.html";

  /** Like Turbine's: SOURCE_PATH is unsupported, a class path resource is only in memory. */
  private final FakeFiler filer = new FakeFiler();

  private ClassLoader loader = new ClassLoader(null) {};

  private ResourceOracleImpl oracle() {
    return new ResourceOracleImpl(filer, loader);
  }

  @Test
  public void aResourceTheFilerHasOnlyInMemoryIsRead() {
    filer.add(StandardLocation.CLASS_PATH, TEMPLATE, "<div>jar</div>");

    Resource resource = oracle().findResource("test.r", "Widget.html");

    assertEquals("<div>jar</div>", resource.readUtf8());
    assertEquals(TEMPLATE, resource.getPath());
  }

  @Test
  public void anUnsupportedLocationDoesNotStopTheSearch() {
    filer.unsupported(StandardLocation.SOURCE_PATH);
    filer.add(StandardLocation.ANNOTATION_PROCESSOR_PATH, TEMPLATE, "<div>processor path</div>");

    assertEquals("<div>processor path</div>",
        oracle().findResource("test.r", "Widget.html").readUtf8());
  }

  @Test
  public void aMissingResourceIsNull() {
    filer.unsupported(StandardLocation.SOURCE_PATH);

    assertNull(oracle().findResource("test.r", "Widget.html"));
  }

  @Test
  public void aRelativePathIsResolvedAgainstThePackage() {
    filer.add(StandardLocation.CLASS_PATH, "test/shared/Common.html", "<p>shared</p>");

    assertEquals("<p>shared</p>",
        oracle().findResource("test.r", "../shared/Common.html").readUtf8());
  }

  @Test
  public void anErrorReadingAResourceIsReported() {
    filer.broken(StandardLocation.CLASS_PATH, TEMPLATE, new IOException("disk failure"));

    try {
      oracle().findResource("test.r", "Widget.html");
      fail("the read error is not reported");
    } catch (GenerationException e) {
      assertTrue(e.getMessage(), e.getMessage().contains(TEMPLATE));
      assertTrue(e.getMessage(), e.getMessage().contains("disk failure"));
    }
  }

  @Test
  public void theProcessorClassLoaderComesFirst() throws IOException {
    File file = Files.createTempFile("template", ".html").toFile();
    file.deleteOnExit();
    Files.writeString(file.toPath(), "<div>class loader</div>");
    loader = new ClassLoader(null) {
      @Override
      public URL getResource(String name) {
        try {
          return TEMPLATE.equals(name) ? file.toURI().toURL() : null;
        } catch (MalformedURLException e) {
          throw new AssertionError(e);
        }
      }
    };
    filer.add(StandardLocation.CLASS_PATH, TEMPLATE, "<div>class path</div>");

    assertEquals("<div>class loader</div>",
        oracle().findResource("test.r", "Widget.html").readUtf8());
  }

  @Test
  public void aFileJavacCreatedInThisCompilationIsReadFromItsPath() throws IOException {
    File file = Files.createTempFile("generated", ".html").toFile();
    file.deleteOnExit();
    Files.writeString(file.toPath(), "<div>generated</div>");
    filer.reopen(StandardLocation.CLASS_OUTPUT, TEMPLATE, file);

    assertEquals("<div>generated</div>",
        oracle().findResource("test.r", "Widget.html").readUtf8());
  }

  private static final class FakeFiler implements Filer {

    private final Map<String, Object> resources = new HashMap<>();

    void add(Location location, String path, String content) {
      resources.put(location.getName() + ":" + path, content);
    }

    void unsupported(Location location) {
      resources.put(location.getName(), new IllegalArgumentException(location.getName()));
    }

    void broken(Location location, String path, IOException error) {
      resources.put(location.getName() + ":" + path, error);
    }

    void reopen(Location location, String path, File file) {
      resources.put(location.getName() + ":" + path,
          new FilerException("Attempt to reopen a file for path " + file.getAbsolutePath()));
    }

    @Override
    public FileObject getResource(Location location, CharSequence pkg, CharSequence name)
        throws IOException {
      Object unsupported = resources.get(location.getName());
      if (unsupported instanceof RuntimeException) {
        throw (RuntimeException) unsupported;
      }
      Object resource = resources.get(location.getName() + ":" + name);
      if (resource instanceof FilerException) {
        throw (FilerException) resource;
      }
      if (resource == null) {
        throw new FileNotFoundException(name.toString());
      }
      // in memory, like Turbine's: no file behind getName() or toUri()
      return new InMemoryFileObject(name.toString(), resource);
    }

    @Override
    public JavaFileObject createSourceFile(CharSequence name, Element... originatingElements) {
      throw new UnsupportedOperationException();
    }

    @Override
    public JavaFileObject createClassFile(CharSequence name, Element... originatingElements) {
      throw new UnsupportedOperationException();
    }

    @Override
    public FileObject createResource(Location location, CharSequence pkg, CharSequence name,
        Element... originatingElements) {
      throw new UnsupportedOperationException();
    }
  }

  private static final class InMemoryFileObject implements FileObject {

    private final String name;
    private final Object content;

    InMemoryFileObject(String name, Object content) {
      this.name = name;
      this.content = content;
    }

    @Override
    public URI toUri() {
      return URI.create(name);
    }

    @Override
    public String getName() {
      return name;
    }

    @Override
    public InputStream openInputStream() throws IOException {
      if (content instanceof IOException) {
        throw (IOException) content;
      }
      return new ByteArrayInputStream(((String) content).getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public OutputStream openOutputStream() {
      throw new UnsupportedOperationException();
    }

    @Override
    public Reader openReader(boolean ignoreEncodingErrors) {
      throw new UnsupportedOperationException();
    }

    @Override
    public CharSequence getCharContent(boolean ignoreEncodingErrors) {
      throw new UnsupportedOperationException();
    }

    @Override
    public Writer openWriter() {
      throw new UnsupportedOperationException();
    }

    @Override
    public long getLastModified() {
      return 0;
    }

    @Override
    public boolean delete() {
      return false;
    }
  }
}
