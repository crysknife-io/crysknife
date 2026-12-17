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
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import jakarta.enterprise.context.Dependent;

import io.crysknife.ui.databinding.annotation.Bindable;

@Bindable
@Dependent
public class Profile {

  private String name = "";
  private int age;
  private boolean active;
  private Role role;
  private String bio = "";
  private Address address = new Address();
  private List<String> tags = new ArrayList<>();
  private Set<String> labels = new HashSet<>();
  private Map<String, Integer> scores = new HashMap<>();
  private Set<Role> permissions = new LinkedHashSet<>();
  private Date birthday;
  private List<Member> members = new ArrayList<>();

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
  }

  public int getAge() {
    return age;
  }

  public void setAge(int age) {
    this.age = age;
  }

  public boolean isActive() {
    return active;
  }

  public void setActive(boolean active) {
    this.active = active;
  }

  public Role getRole() {
    return role;
  }

  public void setRole(Role role) {
    this.role = role;
  }

  public String getBio() {
    return bio;
  }

  public void setBio(String bio) {
    this.bio = bio;
  }

  public Address getAddress() {
    return address;
  }

  public void setAddress(Address address) {
    this.address = address;
  }

  public List<String> getTags() {
    return tags;
  }

  public void setTags(List<String> tags) {
    this.tags = tags;
  }

  public Set<String> getLabels() {
    return labels;
  }

  public void setLabels(Set<String> labels) {
    this.labels = labels;
  }

  public Map<String, Integer> getScores() {
    return scores;
  }

  public void setScores(Map<String, Integer> scores) {
    this.scores = scores;
  }

  public void rename(String newName) {
    this.name = newName;
  }

  public void addTag(String tag) {
    tags.add(tag);
  }

  public String summary() {
    return name + "|" + age + "|" + active + "|" + role + "|" + bio + "|" + address.getCity()
        + "|" + tags + "|" + labels.size() + "|" + scores + "|" + permissions + "|" + members;
  }

  public List<Member> getMembers() {
    return members;
  }

  public void setMembers(List<Member> members) {
    this.members = members;
  }

  public Date getBirthday() {
    return birthday;
  }

  public void setBirthday(Date birthday) {
    this.birthday = birthday;
  }

  public Set<Role> getPermissions() {
    return permissions;
  }

  public void setPermissions(Set<Role> permissions) {
    this.permissions = permissions;
  }
}
