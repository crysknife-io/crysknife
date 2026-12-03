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
package org.treblereel.databinding;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import jakarta.enterprise.context.Dependent;

import io.crysknife.ui.databinding.annotation.Bindable;

/**
 * Model with Set, Map and Collection properties and array-typed business methods.
 */
@Bindable
@Dependent
public class Group {

  private Set<String> roles = new HashSet<>();
  private Map<String, Integer> scores = new HashMap<>();
  private Collection<String> notes = new ArrayList<>();

  public Set<String> getRoles() {
    return roles;
  }

  public void setRoles(Set<String> roles) {
    this.roles = roles;
  }

  public Map<String, Integer> getScores() {
    return scores;
  }

  public void setScores(Map<String, Integer> scores) {
    this.scores = scores;
  }

  public Collection<String> getNotes() {
    return notes;
  }

  public void setNotes(Collection<String> notes) {
    this.notes = notes;
  }

  public void addRole(String role) {
    roles.add(role);
  }

  public void putScore(String key, int value) {
    scores.put(key, value);
  }

  public void addNote(String note) {
    notes.add(note);
  }

  public int sum(int[] values) {
    int sum = 0;
    for (int value : values) {
      sum += value;
    }
    return sum;
  }

  public String[] rolesArray() {
    return roles.toArray(new String[0]);
  }
}
