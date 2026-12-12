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
package io.crysknife.samples.multi.server;

import java.util.Collection;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.atomic.AtomicLong;

import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;

import io.crysknife.samples.multi.shared.api.TodoApi;
import io.crysknife.samples.multi.shared.model.Todo;

/** Keeps the todos in memory; replace the map with a database in a real application. */
@Path(TodoApi.TODOS)
public class TodoResource {

  private static final ConcurrentSkipListMap<Long, Todo> TODOS = new ConcurrentSkipListMap<>();
  private static final AtomicLong IDS = new AtomicLong();

  @GET
  public Collection<Todo> list() {
    return TODOS.values();
  }

  @POST
  public Todo create(Todo todo) {
    check(todo);
    todo.setId(IDS.incrementAndGet());
    TODOS.put(todo.getId(), todo);
    return todo;
  }

  @PUT
  @Path(TodoApi.BY_ID)
  public Todo update(long id, Todo todo) {
    check(todo);
    todo.setId(id);
    if (TODOS.replace(id, todo) == null) {
      throw new NotFoundException();
    }
    return todo;
  }

  private static void check(Todo todo) {
    String error = todo == null ? "Send a todo" : TodoApi.checkTitle(todo.getTitle());
    if (error != null) {
      throw new BadRequestException(error);
    }
  }
}
