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

import java.util.Arrays;

import jakarta.inject.Singleton;
import jakarta.websocket.ClientEndpoint;
import jakarta.websocket.CloseReason;
import jakarta.websocket.OnClose;
import jakarta.websocket.OnMessage;
import jakarta.websocket.OnOpen;
import jakarta.websocket.Session;

/** GWT 2 only: sends bytes to /echo-binary, reports the echo, then closes the session. */
@ClientEndpoint
@Singleton
public class BinaryEchoEndpoint {

    static final byte[] SENT = {1, 2, 3, (byte) 255, 0};

    @OnOpen
    public void onOpen(Session session) {
        session.getBasicRemote().sendBinary(SENT);
    }

    @OnMessage
    public void onMessage(byte[] data, Session session) {
        Report.write("binaryEcho", Arrays.toString(data));
        session.close();
    }

    @OnClose
    public void onClose(CloseReason reason) {
        Report.write("binaryClose", "CLOSED:" + reason.getCloseCode().getCode());
    }
}
