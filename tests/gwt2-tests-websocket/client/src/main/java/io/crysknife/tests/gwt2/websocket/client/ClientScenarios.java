/*
 * Copyright © 2026 Treblereel
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not
 * use this file except in compliance with the License. You may obtain a copy
 * of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS, WITHOUT
 * WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the
 * License for the specific language governing permissions and limitations under
 * the License.
 */
package io.crysknife.tests.gwt2.websocket.client;

import jakarta.inject.Inject;
import jakarta.inject.Singleton;

import elemental2.dom.DomGlobal;
import io.crysknife.ui.websocket.client.WebSocketConnector;

/** GWT 2 only: binary messages, closing and errors through the generated endpoints. */
@Singleton
public class ClientScenarios {

    @Inject
    WebSocketConnector<BinaryEchoEndpoint> binary;

    @Inject
    WebSocketConnector<UnreachableEndpoint> unreachable;

    public void start() {
        binary.baseUri("ws://" + DomGlobal.window.location.hostname + ":"
                + DomGlobal.window.location.port + "/echo-binary").connect();
        unreachable.baseUri("ws://127.0.0.1:1/nothing").connect();
    }
}
