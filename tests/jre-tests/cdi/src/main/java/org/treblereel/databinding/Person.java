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
import java.util.List;
import java.util.Objects;

import jakarta.enterprise.context.Dependent;

import io.crysknife.ui.databinding.annotation.Bindable;

/**
 * Model with business methods, equals/hashCode/toString and a constructor with side effects.
 */
@Bindable
@Dependent
public class Person {

  public static int constructed;

  private String first;
  private String last;
  private List<String> tags = new ArrayList<>();

  public Person() {
    constructed++;
  }

  public String getFirst() {
    return first;
  }

  public void setFirst(String first) {
    this.first = first;
  }

  public String getLast() {
    return last;
  }

  public void setLast(String last) {
    this.last = last;
  }

  public List<String> getTags() {
    return tags;
  }

  public void setTags(List<String> tags) {
    this.tags = tags;
  }

  public String fullName() {
    return first + " " + last;
  }

  public void rename(String first, String last) {
    this.first = first;
    this.last = last;
  }

  public void addTag(String tag) {
    tags.add(tag);
  }

  public void renameThenFail(String first) {
    this.first = first;
    throw new IllegalStateException("boom");
  }

  public <T extends CharSequence> int countChars(List<? extends T> values, String... extra) {
    int count = 0;
    for (T value : values) {
      count += value.length();
    }
    return count + extra.length;
  }

  @Override
  public boolean equals(Object o) {
    if (!(o instanceof Person)) {
      return false;
    }
    Person other = (Person) o;
    return Objects.equals(first, other.first) && Objects.equals(last, other.last);
  }

  @Override
  public int hashCode() {
    return Objects.hash(first, last);
  }

  @Override
  public String toString() {
    return "Person(" + first + " " + last + ")";
  }
}
