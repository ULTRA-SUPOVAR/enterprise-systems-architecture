package ru.lab2.organization.web;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Поля формы сотрудника. */
public class EmployeeForm {
    @NotBlank(message = "Поле «ФИО» обязательно.")
    @Size(max = 200, message = "Поле «ФИО»: не более 200 символов.")
    private String fullName;
    @NotBlank(message = "Введите email.")
    @Email(message = "Введите корректный email.")
    @Size(max = 254, message = "Email: не более 254 символов.")
    private String email;
    @NotBlank(message = "Поле «Должность» обязательно.")
    @Size(max = 120, message = "Поле «Должность»: не более 120 символов.")
    private String jobTitle;
    @NotNull(message = "Выберите подразделение сотрудника.")
    private Long departmentId;

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getJobTitle() { return jobTitle; }
    public void setJobTitle(String jobTitle) { this.jobTitle = jobTitle; }
    public Long getDepartmentId() { return departmentId; }
    public void setDepartmentId(Long departmentId) { this.departmentId = departmentId; }
}
