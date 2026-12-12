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
package io.crysknife.samples.multi.client;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.google.j2cl.junit.apt.J2clTestInput;
import io.crysknife.samples.multi.shared.model.Todo;
import io.crysknife.samples.multi.shared.model.Todo_JsonMapperImpl;
import org.junit.Test;

/**
 * Runs in a browser, against the JSON mapper that was generated and compiled to JavaScript. Adding
 * and toggling todos needs the server; {@code TodoResourceTest} in the server module covers it.
 */
@J2clTestInput(TodoJsonTest.class)
public class TodoJsonTest {

  @Test
  public void keepsEveryFieldOfATodo() {
    Todo todo = new Todo("Buy milk");
    todo.setId(7);
    todo.setCompleted(true);

    Todo copy = Todo_JsonMapperImpl.INSTANCE.fromJSON(Todo_JsonMapperImpl.INSTANCE.toJSON(todo));

    assertEquals(7, copy.getId());
    assertEquals("Buy milk", copy.getTitle());
    assertTrue(copy.isCompleted());
  }
}
