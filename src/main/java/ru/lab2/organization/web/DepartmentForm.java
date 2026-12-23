package ru.lab2.organization.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Поля формы подразделения. */
public class DepartmentForm {
    @NotBlank(message = "Введите название подразделения.")
    @Size(max = 120, message = "Название не должно быть длиннее 120 символов.")
    private String name;
    @Size(max = 500, message = "Описание не должно быть длиннее 500 символов.")
    private String description;
    private Long parentId;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Long getParentId() { return parentId; }
    public void setParentId(Long parentId) { this.parentId = parentId; }
}
