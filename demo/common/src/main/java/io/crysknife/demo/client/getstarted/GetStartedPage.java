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
package io.crysknife.demo.client.getstarted;

import jakarta.annotation.PostConstruct;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;

import elemental2.dom.DomGlobal;
import elemental2.dom.HTMLAnchorElement;
import elemental2.dom.HTMLButtonElement;
import elemental2.dom.HTMLDivElement;
import elemental2.dom.HTMLParagraphElement;
import elemental2.dom.MouseEvent;
import elemental2.dom.URL;
import io.crysknife.client.IsElement;
import io.crysknife.demo.client.DemoPlatform;
import io.crysknife.ui.navigation.client.annotation.Page;
import io.crysknife.ui.templates.client.annotation.DataField;
import io.crysknife.ui.templates.client.annotation.EventHandler;
import io.crysknife.ui.templates.client.annotation.ForEvent;
import io.crysknife.ui.templates.client.annotation.Templated;

@Singleton
@Page(path = "GetStarted")
@Templated("getstartedpage.html")
public class GetStartedPage implements IsElement<HTMLDivElement> {

  private static final String GWT2_README =
      "https://github.com/treblereel/crysknife#133-gwt-2";

  @Inject
  StarterLinks starterLinks;

  @Inject
  DemoPlatform platform;

  @Inject
  @DataField
  HTMLParagraphElement platformNote;

  @Inject
  @DataField
  HTMLDivElement root;

  @Inject
  @DataField
  HTMLButtonElement downloadSingle;

  @Inject
  @DataField
  HTMLButtonElement downloadMulti;

  @PostConstruct
  void init() {
    String note = platform.gettingStartedNote();
    if (note.isEmpty()) {
      return;
    }
    HTMLAnchorElement readme = (HTMLAnchorElement) DomGlobal.document.createElement("a");
    readme.href = GWT2_README;
    readme.textContent = "GWT 2 section of the README";
    platformNote.textContent = note;
    platformNote.appendChild(readme);
    platformNote.appendChild(DomGlobal.document.createTextNode("."));
    platformNote.removeAttribute("hidden");
  }

  @Override
  public HTMLDivElement getElement() {
    return root;
  }

  @EventHandler("downloadSingle")
  public void onDownloadSingle(@ForEvent("click") final MouseEvent e) {
    downloadFile(starterLinks.singleModule(),
        "crysknife-single-module-starter.zip");
  }

  @EventHandler("downloadMulti")
  public void onDownloadMulti(@ForEvent("click") final MouseEvent e) {
    downloadFile(starterLinks.multiModule(),
        "crysknife-multi-module-starter.zip");
  }

  private void downloadFile(String dataUri, String filename) {
    DomGlobal.fetch(dataUri)
        .then(response -> {
          // a data URI cannot fail, a starter file served next to the page can (GWT 2)
          if (!response.ok) {
            DomGlobal.alert("Could not download " + filename + " (HTTP " + response.status + ")");
            return null;
          }
          return response.blob().then(blob -> {
            String url = URL.createObjectURL(blob);
            HTMLAnchorElement a =
                (HTMLAnchorElement) DomGlobal.document.createElement("a");
            a.href = url;
            a.download = filename;
            DomGlobal.document.body.appendChild(a);
            a.click();
            a.remove();
            URL.revokeObjectURL(url);
            return null;
          });
        });
  }
}
