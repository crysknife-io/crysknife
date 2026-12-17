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
package io.crysknife.tests.gwt2.client.binding;

import java.util.ArrayList;
import java.util.List;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;
import jakarta.inject.Named;

import elemental2.dom.HTMLButtonElement;
import elemental2.dom.HTMLDivElement;
import elemental2.dom.HTMLElement;
import elemental2.dom.HTMLInputElement;
import elemental2.dom.HTMLSelectElement;
import elemental2.dom.HTMLTextAreaElement;
import elemental2.dom.MouseEvent;
import io.crysknife.client.IsElement;
import io.crysknife.ui.databinding.annotation.Bound;
import io.crysknife.ui.databinding.api.ComponentList;
import io.crysknife.ui.databinding.api.DataBinder;
import io.crysknife.ui.databinding.api.ListComponent;
import io.crysknife.ui.databinding.api.StateSync;
import io.crysknife.ui.templates.client.annotation.DataField;
import io.crysknife.ui.templates.client.annotation.EventHandler;
import io.crysknife.ui.templates.client.annotation.ForEvent;
import io.crysknife.ui.templates.client.annotation.Templated;

/** A fresh page per scenario, as the J2CL test reloads the page for every test. */
@Dependent
@Templated
public class DataBindingPage implements IsElement<HTMLDivElement> {

  @Inject
  @DataField
  HTMLDivElement root;

  @Inject
  DataBinder<Profile> binder;

  @Inject
  @DataField
  @Bound(property = "name")
  HTMLInputElement nameInput;

  @Inject
  @DataField
  @Bound(property = "name")
  HTMLInputElement nameInput2;

  @Inject
  @DataField
  @Bound(property = "name")
  @Named("span")
  HTMLElement nameLabel;

  @Inject
  @DataField
  @Bound(property = "age")
  HTMLInputElement ageInput;

  @Inject
  @DataField
  @Bound(property = "age", converter = AgeLabelConverter.class)
  @Named("span")
  HTMLElement ageLabel;

  @Inject
  @DataField
  @Bound(property = "active")
  HTMLInputElement activeCheckbox;

  @Inject
  @DataField
  @Bound(property = "role")
  HTMLSelectElement roleSelect;

  @Inject
  @DataField
  @Bound(property = "bio")
  HTMLTextAreaElement bioArea;

  @Inject
  @DataField
  @Bound(property = "address.city")
  HTMLInputElement cityInput;

  @Inject
  @DataField
  @Bound(property = "role")
  HTMLInputElement roleAdmin;

  @Inject
  @DataField
  @Bound(property = "role")
  HTMLInputElement roleUser;

  @Inject
  @DataField
  @Bound(property = "permissions")
  HTMLSelectElement permissionsSelect;

  @Inject
  @DataField
  @Bound(property = "bio", onKeyUp = false)
  HTMLInputElement bioOnChange;

  @Inject
  @DataField
  @Bound(property = "birthday")
  HTMLInputElement birthdayInput;

  @Inject
  @DataField
  @Bound(property = "birthday")
  @Named("span")
  HTMLElement birthdayLabel;

  @Inject
  @DataField
  HTMLButtonElement pauseBtn;

  @Inject
  @DataField
  HTMLButtonElement resumeBtn;

  @Inject
  @DataField
  HTMLButtonElement resumeFromUiBtn;

  @DataField
  @Bound(property = "age")
  StepperComponent ageStepper = new StepperComponent();

  @Inject
  @DataField
  @Named("ul")
  @Bound(property = "members")
  ComponentList<Member, MemberRow> membersList;

  @Inject
  @DataField
  HTMLButtonElement addMemberBtn;

  @Inject
  @DataField
  HTMLButtonElement removeFirstMemberBtn;

  @Inject
  @DataField
  HTMLButtonElement renameSecondMemberBtn;

  @DataField
  @Bound(property = "tags")
  ListComponent<String> tagsList = ListComponent.simple("ul", "li");

  @Inject
  @DataField
  @Named("pre")
  HTMLElement state;

  @Inject
  @DataField
  @Named("pre")
  HTMLElement events;

  @Inject
  @DataField
  HTMLButtonElement renameBtn;

  @Inject
  @DataField
  HTMLButtonElement addTagBtn;

  @Inject
  @DataField
  HTMLButtonElement addLabelBtn;

  @Inject
  @DataField
  HTMLButtonElement putScoreBtn;

  @Inject
  @DataField
  HTMLButtonElement replaceAddressBtn;

  @Inject
  @DataField
  HTMLButtonElement loadBtn;

  @Inject
  @DataField
  HTMLButtonElement resetEventsBtn;

  private final List<String> received = new ArrayList<>();
  private int counter;

  @PostConstruct
  void init() {
    binder.addPropertyChangeHandler(e -> {
      received.add(e.getPropertyName());
      render();
    });
    render();
  }

  private void render() {
    state.textContent = binder.getModel().summary();
    events.textContent = String.join(",", received);
  }

  @EventHandler("renameBtn")
  void onRename(@ForEvent("click") MouseEvent e) {
    binder.getModel().rename("Renamed");
  }

  @EventHandler("addTagBtn")
  void onAddTag(@ForEvent("click") MouseEvent e) {
    binder.getModel().addTag("tag" + (++counter));
  }

  @EventHandler("addLabelBtn")
  void onAddLabel(@ForEvent("click") MouseEvent e) {
    binder.getModel().getLabels().add("label" + (++counter));
  }

  @EventHandler("putScoreBtn")
  void onPutScore(@ForEvent("click") MouseEvent e) {
    binder.getModel().getScores().merge("score", 1, Integer::sum);
  }

  @EventHandler("replaceAddressBtn")
  void onReplaceAddress(@ForEvent("click") MouseEvent e) {
    Address address = new Address();
    address.setCity("Replaced City");
    binder.getModel().setAddress(address);
  }

  @EventHandler("loadBtn")
  void onLoad(@ForEvent("click") MouseEvent e) {
    Profile profile = new Profile();
    profile.setName("Loaded");
    profile.setAge(30);
    profile.setActive(true);
    profile.setRole(Role.USER);
    profile.setBio("Loaded bio");
    profile.getAddress().setCity("Loaded City");
    profile.getTags().add("a");
    profile.getTags().add("b");
    profile.getPermissions().add(Role.USER);
    binder.setModel(profile);
    render();
  }

  @EventHandler("addMemberBtn")
  void onAddMember(@ForEvent("click") MouseEvent e) {
    Member member = new Member();
    member.setName("m" + (++counter));
    binder.getModel().getMembers().add(member);
  }

  @EventHandler("removeFirstMemberBtn")
  void onRemoveFirstMember(@ForEvent("click") MouseEvent e) {
    binder.getModel().getMembers().remove(0);
  }

  @EventHandler("renameSecondMemberBtn")
  void onRenameSecondMember(@ForEvent("click") MouseEvent e) {
    binder.getModel().getMembers().get(1).setName("Renamed member");
  }

  @EventHandler("pauseBtn")
  void onPause(@ForEvent("click") MouseEvent e) {
    binder.pause();
  }

  @EventHandler("resumeBtn")
  void onResume(@ForEvent("click") MouseEvent e) {
    binder.resume();
    render();
  }

  @EventHandler("resumeFromUiBtn")
  void onResumeFromUi(@ForEvent("click") MouseEvent e) {
    binder.resume(StateSync.FROM_UI);
    render();
  }

  @EventHandler("resetEventsBtn")
  void onResetEvents(@ForEvent("click") MouseEvent e) {
    received.clear();
    render();
  }

  @Override
  public HTMLDivElement getElement() {
    return root;
  }
}
