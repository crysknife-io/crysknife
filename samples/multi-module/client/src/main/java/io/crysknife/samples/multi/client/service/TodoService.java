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
package io.crysknife.samples.multi.client.service;

import java.util.List;

import jakarta.inject.Singleton;

import io.crysknife.samples.multi.shared.model.Todo;
import org.treblereel.gwt.rest.client.RestConfig;
import org.treblereel.gwt.rest.client.RestPromise;

/** The todos on the server. Crysknife injects the single instance wherever it is needed. */
@Singleton
public class TodoService {

  private final TodoClient client = new TodoClient_RestCaller(RestConfig.builder().build());

  public RestPromise<List<Todo>> getTodos() {
    return client.list();
  }

  public RestPromise<Todo> addTodo(String title) {
    return client.create(new Todo(title));
  }

  public RestPromise<Todo> toggleTodo(Todo todo) {
    Todo toggled = new Todo(todo.getTitle());
    toggled.setCompleted(!todo.isCompleted());
    return client.update(todo.getId(), toggled);
  }
}
