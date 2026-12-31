package com.smartdesk.dto;

import com.smartdesk.entity.Category;

public record CategoryView(Long id, String name, boolean active) {
  public static CategoryView of(Category c) {
    return new CategoryView(c.getId(), c.getName(), c.isActive());
  }
}
