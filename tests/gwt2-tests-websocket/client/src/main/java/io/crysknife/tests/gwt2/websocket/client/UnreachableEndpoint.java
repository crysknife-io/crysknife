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

import jakarta.inject.Singleton;
import jakarta.websocket.ClientEndpoint;
import jakarta.websocket.CloseReason;
import jakarta.websocket.OnClose;
import jakarta.websocket.OnError;

/** GWT 2 only: connected to a port nobody listens on, so the browser reports an error. */
@ClientEndpoint
@Singleton
public class UnreachableEndpoint {

    @OnError
    public void onError(Throwable error) {
        Report.write("unreachableError", "ERROR");
    }

    @OnClose
    public void onClose(CloseReason reason) {
        Report.write("unreachableClose", "CLOSED:" + reason.getCloseCode().getCode());
    }
}
