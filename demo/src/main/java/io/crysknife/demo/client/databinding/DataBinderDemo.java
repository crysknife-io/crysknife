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
package io.crysknife.demo.client.databinding;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;

import jakarta.annotation.PostConstruct;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.inject.Singleton;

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
import io.crysknife.ui.navigation.client.annotation.Page;
import io.crysknife.ui.templates.client.annotation.DataField;
import io.crysknife.ui.templates.client.annotation.EventHandler;
import io.crysknife.ui.templates.client.annotation.ForEvent;
import io.crysknife.ui.templates.client.annotation.Templated;

@Singleton
@Page
@Templated("databinderdemo.html")
public class DataBinderDemo implements IsElement<HTMLDivElement> {

  private static final int EVENT_LOG_SIZE = 8;

  @Inject
  @DataField
  HTMLDivElement root;

  @Inject
  DataBinder<Contact> binder;

  // --- Text, checkbox and several elements bound to one property ---

  @Inject
  @DataField
  @Bound(property = "name")
  HTMLInputElement nameInput;

  @Inject
  @DataField
  @Bound(property = "name")
  @Named("span")
  HTMLElement nameLabel;

  @Inject
  @DataField
  @Bound(property = "email")
  HTMLInputElement emailInput;

  @Inject
  @DataField
  @Bound
  HTMLInputElement active;

  @Inject
  @DataField
  @Bound(property = "notes")
  HTMLTextAreaElement notesArea;

  // --- Conversion ---

  @Inject
  @DataField
  @Bound(property = "age")
  HTMLInputElement ageInput;

  @Inject
  @DataField
  @Bound(property = "age", converter = AgeLabelConverter.class)
  @Named("span")
  HTMLElement ageLabel;

  // --- Choices: radio group, select, select multiple ---

  @Inject
  @DataField
  @Bound(property = "level")
  HTMLInputElement levelJunior;

  @Inject
  @DataField
  @Bound(property = "level")
  HTMLInputElement levelMiddle;

  @Inject
  @DataField
  @Bound(property = "level")
  HTMLInputElement levelSenior;

  @Inject
  @DataField
  @Bound(property = "mainTopic")
  HTMLSelectElement mainTopicSelect;

  @Inject
  @DataField
  @Bound(property = "topics")
  HTMLSelectElement topicsSelect;

  // --- Custom component (HasValue) ---

  @DataField
  @Bound(property = "rating")
  StarRating rating = new StarRating();

  @Inject
  @DataField
  @Bound(property = "rating")
  HTMLInputElement ratingInput;

  // --- Nested bean properties (dot-notation) ---

  @Inject
  @DataField
  @Bound(property = "address.city")
  HTMLInputElement cityInput;

  @Inject
  @DataField
  @Bound(property = "address.zip")
  HTMLInputElement zipInput;

  // --- Collection display ---

  @DataField
  @Bound(property = "tags")
  ListComponent<String> tagsList = ListComponent.simple("ul", "li");

  @Inject
  @DataField
  HTMLInputElement tagInput;

  @Inject
  @DataField
  HTMLButtonElement addTagBtn;

  @Inject
  @DataField
  HTMLButtonElement removeTagBtn;

  // --- Row components (ComponentList) ---

  @Inject
  @DataField
  @Named("ul")
  @Bound(property = "friends")
  ComponentList<Friend, FriendRow> friendsList;

  @Inject
  @DataField
  HTMLButtonElement addFriendBtn;

  @Inject
  @DataField
  HTMLButtonElement removeFirstFriendBtn;

  @Inject
  @DataField
  HTMLButtonElement renameFirstFriendBtn;

  // --- Controls ---

  @Inject
  @DataField
  HTMLButtonElement promoteBtn;

  @Inject
  @DataField
  HTMLButtonElement loadBtn;

  @Inject
  @DataField
  HTMLButtonElement clearBtn;

  @Inject
  @DataField
  HTMLDivElement modelState;

  @Inject
  @DataField
  @Named("pre")
  HTMLElement eventLog;

  private final List<String> events = new ArrayList<>();

  @PostConstruct
  public void init() {
    binder.addPropertyChangeHandler(e -> {
      // a collection mutated in place is both the old and the new value
      String change = Objects.equals(e.getOldValue(), e.getNewValue())
          ? " changed: " + e.getNewValue()
          : ": " + e.getOldValue() + " → " + e.getNewValue();
      events.add(0, e.getPropertyName() + change);
      if (events.size() > EVENT_LOG_SIZE) {
        events.remove(events.size() - 1);
      }
      eventLog.textContent = String.join("\n", events);
      updateModelState();
    });
    updateModelState();
  }

  @EventHandler("addFriendBtn")
  private void onAddFriend(@ForEvent("click") MouseEvent event) {
    Friend friend = new Friend();
    friend.setName("Friend " + (binder.getModel().getFriends().size() + 1));
    binder.getModel().getFriends().add(friend);
  }

  @EventHandler("removeFirstFriendBtn")
  private void onRemoveFirstFriend(@ForEvent("click") MouseEvent event) {
    List<Friend> friends = binder.getModel().getFriends();
    if (!friends.isEmpty()) {
      friends.remove(0);
    }
  }

  @EventHandler("renameFirstFriendBtn")
  private void onRenameFirstFriend(@ForEvent("click") MouseEvent event) {
    List<Friend> friends = binder.getModel().getFriends();
    if (!friends.isEmpty()) {
      friends.get(0).setName(friends.get(0).getName().toUpperCase());
    }
  }

  @EventHandler("promoteBtn")
  private void onPromote(@ForEvent("click") MouseEvent event) {
    binder.getModel().promote();
  }

  @EventHandler("loadBtn")
  private void onLoad(@ForEvent("click") MouseEvent event) {
    Contact sample = new Contact();
    sample.setName("John Doe");
    sample.setEmail("john@example.com");
    sample.setActive(true);
    sample.setAge(34);
    sample.setLevel(Level.MIDDLE);
    sample.setMainTopic(Topic.J2CL);
    sample.setTopics(new LinkedHashSet<>(Arrays.asList(Topic.JAVA, Topic.CDI)));
    sample.setRating(3);
    sample.setNotes("Likes compile-time dependency injection.");

    Address addr = new Address();
    addr.setCity("New York");
    addr.setZip("10001");
    sample.setAddress(addr);

    sample.setTags(new ArrayList<>(Arrays.asList("crysknife", "j2cl", "databinding")));

    binder.setModel(sample);
    updateModelState();
  }

  @EventHandler("clearBtn")
  private void onClear(@ForEvent("click") MouseEvent event) {
    binder.setModel(new Contact());
    updateModelState();
  }

  @EventHandler("addTagBtn")
  private void onAddTag(@ForEvent("click") MouseEvent event) {
    String tag = tagInput.value.trim();
    if (!tag.isEmpty()) {
      binder.getModel().getTags().add(tag);
      tagInput.value = "";
    }
  }

  @EventHandler("removeTagBtn")
  private void onRemoveTag(@ForEvent("click") MouseEvent event) {
    List<String> tags = binder.getModel().getTags();
    if (!tags.isEmpty()) {
      tags.remove(tags.size() - 1);
    }
  }

  private void updateModelState() {
    Contact model = binder.getModel();
    Address addr = model.getAddress();
    modelState.textContent =
        "Name: " + model.getName()
            + " | Email: " + model.getEmail()
            + " | Active: " + model.isActive()
            + " | Age: " + model.getAge()
            + " | Level: " + model.getLevel()
            + " | Main topic: " + model.getMainTopic()
            + " | Topics: " + model.getTopics()
            + " | Rating: " + model.getRating()
            + " | City: " + addr.getCity()
            + ", " + addr.getZip()
            + " | Tags: " + model.getTags()
            + " | Friends: " + model.getFriends()
            + " | Notes: " + model.getNotes();
  }

  @Override
  public HTMLDivElement getElement() {
    return root;
  }
}
