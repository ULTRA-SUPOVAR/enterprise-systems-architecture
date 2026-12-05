package ru.lab1.organization.web;

import jakarta.ejb.EJB;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.component.UIComponent;
import jakarta.faces.context.FacesContext;
import jakarta.faces.validator.ValidatorException;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import ru.lab1.organization.model.Department;
import ru.lab1.organization.model.Employee;
import ru.lab1.organization.service.BusinessException;
import ru.lab1.organization.service.OrganizationService;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Форма создания, редактирования и удаления сотрудника. */
@Named("employeeView")
@ViewScoped
public class EmployeeView implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = Logger.getLogger(EmployeeView.class.getName());

    @EJB
    private OrganizationService organizationService;

    private Long requestedId;
    private Long employeeId;
    private String fullName;
    private String email;
    private String jobTitle;
    private Long departmentId;
    private boolean formReady;
    private boolean deleteConfirmed;
    private List<Department> departments = List.of();
    private Map<Long, String> departmentLabels = Map.of();

    public void load() {
        try {
            employeeId = requestedId;
            if (employeeId != null) {
                Employee employee = organizationService.findEmployee(employeeId);
                fullName = employee.getFullName();
                email = employee.getEmail();
                jobTitle = employee.getJobTitle();
                departmentId = employee.getDepartment().getId();
            }
            DepartmentTree tree = new DepartmentTree(organizationService.findDepartments());
            departments = tree.getDepartments();
            departmentLabels = tree.getLabels();
            formReady = true;
        } catch (BusinessException exception) {
            addError(exception.getMessage());
        } catch (RuntimeException exception) {
            LOGGER.log(Level.SEVERE, "Не удалось открыть карточку сотрудника", exception);
            addError("Не удалось открыть карточку. Попробуйте позже.");
        }
    }

    public String save() {
        if (!formReady) {
            return null;
        }
        try {
            if (employeeId == null) {
                organizationService.createEmployee(fullName, email, jobTitle, departmentId);
            } else {
                organizationService.updateEmployee(employeeId, fullName, email, jobTitle, departmentId);
            }
            return success(employeeId == null ? "Сотрудник создан." : "Сотрудник сохранён.");
        } catch (BusinessException exception) {
            addError(exception.getMessage());
        } catch (RuntimeException exception) {
            LOGGER.log(Level.SEVERE, "Не удалось сохранить сотрудника", exception);
            addError("Не удалось сохранить сотрудника. Обновите форму и попробуйте ещё раз.");
        }
        return null;
    }

    public String delete() {
        if (!formReady || employeeId == null) {
            return null;
        }
        if (!deleteConfirmed) {
            addError("Подтвердите удаление сотрудника.");
            return null;
        }
        try {
            organizationService.deleteEmployee(employeeId);
            return success("Сотрудник удалён.");
        } catch (BusinessException exception) {
            addError(exception.getMessage());
        } catch (RuntimeException exception) {
            LOGGER.log(Level.SEVERE, "Не удалось удалить сотрудника", exception);
            addError("Не удалось удалить сотрудника. Обновите страницу и попробуйте ещё раз.");
        }
        return null;
    }

    private String success(String message) {
        FacesContext context = FacesContext.getCurrentInstance();
        context.getExternalContext().getFlash().setKeepMessages(true);
        context.addMessage(null, new FacesMessage(FacesMessage.SEVERITY_INFO, message, null));
        return "/index.xhtml?faces-redirect=true";
    }

    private void addError(String message) {
        FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_ERROR, message, null));
    }

    public void validateDepartmentSelection(FacesContext context, UIComponent component, Object value) {
        if (value != null && departments.stream().noneMatch(d -> d.getId().equals(value))) {
            throw new ValidatorException(new FacesMessage(FacesMessage.SEVERITY_ERROR,
                    "Выберите допустимое подразделение сотрудника.", null));
        }
    }

    public String departmentLabel(Department department) {
        return departmentLabels.get(department.getId());
    }

    public boolean isEditing() {
        return employeeId != null;
    }

    public boolean isFormReady() {
        return formReady;
    }

    public List<Department> getDepartments() {
        return departments;
    }

    public Long getRequestedId() {
        return requestedId;
    }

    public void setRequestedId(Long requestedId) {
        this.requestedId = requestedId;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getJobTitle() {
        return jobTitle;
    }

    public void setJobTitle(String jobTitle) {
        this.jobTitle = jobTitle;
    }

    public Long getDepartmentId() {
        return departmentId;
    }

    public void setDepartmentId(Long departmentId) {
        this.departmentId = departmentId;
    }

    public boolean isDeleteConfirmed() {
        return deleteConfirmed;
    }

    public void setDeleteConfirmed(boolean deleteConfirmed) {
        this.deleteConfirmed = deleteConfirmed;
    }
}
