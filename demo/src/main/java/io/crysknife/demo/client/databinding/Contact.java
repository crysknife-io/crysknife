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

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import jakarta.enterprise.context.Dependent;

import io.crysknife.ui.databinding.annotation.Bindable;

@Bindable
@Dependent
public class Contact {

  private String name = "";
  private String email = "";
  private boolean active = true;
  private int age;
  private Level level = Level.JUNIOR;
  private Topic mainTopic;
  private Set<Topic> topics = new LinkedHashSet<>();
  private int rating;
  private String notes = "";
  private String nickname = "";
  private Date birthday;
  private BigDecimal salary;
  private char initial;
  private Address address = new Address();
  private List<String> tags = new ArrayList<>();
  private List<Friend> friends = new ArrayList<>();

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public String getEmail() {
    return email;
  }

  public void setEmail(String email) {
    this.email = email;
  }

  public boolean isActive() {
    return active;
  }

  public void setActive(boolean active) {
    this.active = active;
  }

  public int getAge() {
    return age;
  }

  public void setAge(int age) {
    this.age = age;
  }

  public Level getLevel() {
    return level;
  }

  public void setLevel(Level level) {
    this.level = level;
  }

  public Topic getMainTopic() {
    return mainTopic;
  }

  public void setMainTopic(Topic mainTopic) {
    this.mainTopic = mainTopic;
  }

  public Set<Topic> getTopics() {
    return topics;
  }

  public void setTopics(Set<Topic> topics) {
    this.topics = topics;
  }

  public int getRating() {
    return rating;
  }

  public void setRating(int rating) {
    this.rating = rating;
  }

  public String getNotes() {
    return notes;
  }

  public void setNotes(String notes) {
    this.notes = notes;
  }

  public String getNickname() {
    return nickname;
  }

  public void setNickname(String nickname) {
    this.nickname = nickname;
  }

  public Date getBirthday() {
    return birthday;
  }

  public void setBirthday(Date birthday) {
    this.birthday = birthday;
  }

  public BigDecimal getSalary() {
    return salary;
  }

  public void setSalary(BigDecimal salary) {
    this.salary = salary;
  }

  public char getInitial() {
    return initial;
  }

  public void setInitial(char initial) {
    this.initial = initial;
  }

  public Address getAddress() {
    return address;
  }

  public void setAddress(Address address) {
    this.address = address;
  }

  public List<Friend> getFriends() {
    return friends;
  }

  public void setFriends(List<Friend> friends) {
    this.friends = friends;
  }

  public List<String> getTags() {
    return tags;
  }

  public void setTags(List<String> tags) {
    this.tags = tags;
  }

  /**
   * A business method: changes several properties at once. Called on the binder's model, every
   * change it makes is published to the bound elements when it returns.
   */
  public void promote() {
    if (level != Level.SENIOR) {
      level = Level.values()[level.ordinal() + 1];
    }
    rating = Math.min(5, rating + 1);
    if (!tags.contains("promoted")) {
      tags.add("promoted");
    }
  }
}
