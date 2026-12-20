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

package io.crysknife.tests.library.server;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.ForbiddenException;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

import io.crysknife.tests.library.shared.Greeting;
import io.crysknife.tests.library.shared.GreetingApi;

/** JSON only, as {@link GreetingApi} declares: a greeting is never written back as HTML. */
@Path(GreetingApi.PATH)
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class GreetingResource {

  private static final List<Greeting> GREETINGS =
      new CopyOnWriteArrayList<>(List.of(new Greeting("Hello", "server")));

  @GET
  public List<Greeting> list() {
    return GREETINGS;
  }

  /** Only the library's caller, which sends the header, may add a greeting. */
  @POST
  public Greeting add(@HeaderParam(GreetingApi.HEADER) String header, Greeting greeting) {
    if (!GreetingApi.HEADER_VALUE.equals(header)) {
      throw new ForbiddenException("Send " + GreetingApi.HEADER);
    }
    if (greeting == null || greeting.getText() == null || greeting.getText().isBlank()) {
      throw new BadRequestException("Send a greeting");
    }
    GREETINGS.add(greeting);
    return greeting;
  }
}
