/*
 * Copyright © 2025 Treblereel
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

import java.util.ArrayList;
import java.util.List;

import jakarta.annotation.PostConstruct;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;

import elemental2.dom.DomGlobal;
import elemental2.dom.HTMLButtonElement;
import elemental2.dom.HTMLDivElement;
import elemental2.dom.HTMLInputElement;
import elemental2.dom.MouseEvent;
import io.crysknife.client.IsElement;
import io.crysknife.samples.multi.client.service.TodoService;
import io.crysknife.samples.multi.shared.api.TodoApi;
import io.crysknife.samples.multi.shared.model.Todo;
import io.crysknife.ui.templates.client.annotation.DataField;
import io.crysknife.ui.templates.client.annotation.EventHandler;
import io.crysknife.ui.templates.client.annotation.ForEvent;
import io.crysknife.ui.templates.client.annotation.Templated;

@Singleton
@Templated("todocomponent.html")
public class TodoComponent implements IsElement<HTMLDivElement> {

  @Inject
  @DataField
  private HTMLDivElement root;

  @Inject
  @DataField
  private HTMLInputElement todoInput;

  @Inject
  @DataField
  private HTMLButtonElement addBtn;

  @Inject
  @DataField
  private HTMLDivElement todoList;

  @Inject
  @DataField
  private HTMLDivElement message;

  @Inject
  private TodoService todoService;

  private final List<Todo> todos = new ArrayList<>();

  @PostConstruct
  public void init() {
    todoInput.placeholder = "What needs to be done?";
    todoService.getTodos().then(loaded -> {
      todos.addAll(loaded);
      renderList();
    }).catchError(this::fail);
  }

  @EventHandler("addBtn")
  private void onAdd(@ForEvent("click") MouseEvent event) {
    String error = TodoApi.checkTitle(todoInput.value);
    message.textContent = error == null ? "" : error;
    if (error != null) {
      return;
    }
    todoService.addTodo(todoInput.value).then(created -> {
      todos.add(created);
      todoInput.value = "";
      renderList();
    }).catchError(this::fail);
  }

  private void renderList() {
    while (todoList.firstChild != null) {
      todoList.removeChild(todoList.firstChild);
    }
    for (int i = 0; i < todos.size(); i++) {
      Todo todo = todos.get(i);
      int index = i;
      HTMLDivElement item = (HTMLDivElement) DomGlobal.document.createElement("div");
      item.textContent = todo.toString();
      item.className = todo.isCompleted() ? "todo-item todo-done" : "todo-item";
      item.addEventListener("click", e -> todoService.toggleTodo(todo).then(updated -> {
        todos.set(index, updated);
        message.textContent = "";
        renderList();
      }).catchError(this::fail));
      todoList.appendChild(item);
    }
  }

  private void fail(Throwable error) {
    message.textContent = "Request failed: " + error.getMessage();
  }

  @Override
  public HTMLDivElement getElement() {
    return root;
  }
}
