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
package io.crysknife.tests.gwt2.rest.client;

import java.util.Arrays;

import jakarta.inject.Inject;
import jakarta.inject.Singleton;

import elemental2.dom.DomGlobal;
import elemental2.dom.HTMLDivElement;
import org.treblereel.gwt.rest.client.Caller;

/**
 * GWT 2 only: sends a {@link Measurement} through the server and back, and writes PASS or the
 * values that came back into the div {@code roundTrip}.
 */
@Singleton
public class RoundTripCheck {

    static final long BIG = 9007199254740991L;

    @Inject
    Caller<MeasurementService> service;

    public void start() {
        Measurement sent = new Measurement();
        sent.setBig(BIG);
        sent.setBoxed(7L);
        sent.setRatio(0.1);
        sent.setTags(Arrays.asList("a", "b"));
        sent.setReadings(Arrays.asList(new Reading("kg", 2.5), new Reading("m", -0.75)));
        service.onError((response, error) -> report("ERROR " + error))
                .call(r -> report(check((Measurement) r))).echo(sent);
    }

    private static String check(Measurement m) {
        boolean ok = m.getBig() == BIG && Long.valueOf(7L).equals(m.getBoxed())
                && m.getAbsent() == null && m.getRatio() == 0.1
                && Arrays.asList("a", "b").equals(m.getTags()) && m.getReadings() != null
                && m.getReadings().size() == 2 && "kg".equals(m.getReadings().get(0).getUnit())
                && m.getReadings().get(0).getValue() == 2.5
                && "m".equals(m.getReadings().get(1).getUnit())
                && m.getReadings().get(1).getValue() == -0.75;
        return ok ? "PASS" : "FAIL big=" + m.getBig() + " boxed=" + m.getBoxed() + " absent="
                + m.getAbsent() + " ratio=" + m.getRatio() + " tags=" + m.getTags();
    }

    private static void report(String text) {
        HTMLDivElement div = (HTMLDivElement) DomGlobal.document.createElement("div");
        div.id = "roundTrip";
        div.textContent = text;
        DomGlobal.document.body.appendChild(div);
    }
}
