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

import static io.restassured.RestAssured.given;
import static io.restassured.RestAssured.when;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;

import io.crysknife.samples.multi.shared.api.TodoApi;
import io.crysknife.samples.multi.shared.model.Todo;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

@QuarkusTest
class TodoResourceTest {

  private static final String BY_ID = TodoApi.TODOS + TodoApi.BY_ID;

  @Test
  void createsAndTogglesATodo() {
    Todo todo = given().contentType(ContentType.JSON).body(new Todo("Buy milk"))
        .when().post(TodoApi.TODOS)
        .then().statusCode(200).body("title", is("Buy milk")).body("completed", is(false))
        .extract().as(Todo.class);
    int id = (int) todo.getId();

    todo.setCompleted(true);
    given().contentType(ContentType.JSON).body(todo)
        .when().put(BY_ID, id)
        .then().statusCode(200).body("completed", is(true));
    when().get(TodoApi.TODOS).then().statusCode(200).body("id", hasItem(id));

    given().contentType(ContentType.JSON).body(todo)
        .when().put(BY_ID, 999_999)
        .then().statusCode(404);
  }

  @Test
  void rejectsAnEmptyTitle() {
    given().contentType(ContentType.JSON).body(new Todo(" "))
        .when().post(TodoApi.TODOS)
        .then().statusCode(400);
  }

  @Test
  void servesTheClient() {
    when().get("/").then().statusCode(200).body(containsString("multi-module-client.js"));
    when().get("/multi-module-client.js").then().statusCode(200)
        .header("Cache-Control", containsString("max-age=0"));
  }
}
