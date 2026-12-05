package ru.lab1.organization.web;

import jakarta.ejb.EJB;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.component.UIComponent;
import jakarta.faces.context.FacesContext;
import jakarta.faces.validator.ValidatorException;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Named;
import ru.lab1.organization.model.Department;
import ru.lab1.organization.service.BusinessException;
import ru.lab1.organization.service.OrganizationService;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Состояние формы сохраняется между её отправками. */
@Named("departmentView")
@ViewScoped
public class DepartmentView implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = Logger.getLogger(DepartmentView.class.getName());

    @EJB
    private OrganizationService organizationService;

    private Long requestedId;
    private Long departmentId;
    private String name;
    private String description;
    private Long parentId;
    private boolean rootDepartment;
    private boolean formReady;
    private boolean deleteConfirmed;
    private List<Department> parentOptions = List.of();
    private Map<Long, String> parentLabels = Map.of();

    public void load() {
        try {
            // Идентификатор формы фиксируется при первом открытии страницы.
            departmentId = requestedId;
            if (departmentId != null) {
                Department department = organizationService.findDepartment(departmentId);
                name = department.getName();
                description = department.getDescription();
                rootDepartment = department.getParent() == null;
                parentId = rootDepartment ? null : department.getParent().getId();
            }
            parentOptions = organizationService.findParentOptions(departmentId);
            buildParentLabels();
            formReady = true;
        } catch (BusinessException exception) {
            addError(exception.getMessage());
        } catch (RuntimeException exception) {
            LOGGER.log(Level.SEVERE, "Не удалось открыть форму подразделения", exception);
            addError("Не удалось открыть форму. Попробуйте позже.");
        }
    }

    public String save() {
        if (!formReady) {
            return null;
        }
        try {
            if (departmentId == null) {
                organizationService.createDepartment(name, description, parentId);
            } else {
                organizationService.updateDepartment(departmentId, name, description, parentId);
            }
            FacesContext context = FacesContext.getCurrentInstance();
            context.getExternalContext().getFlash().setKeepMessages(true);
            context.addMessage(null, new FacesMessage(FacesMessage.SEVERITY_INFO,
                    departmentId == null ? "Подразделение создано." : "Подразделение сохранено.", null));
            return "/index.xhtml?faces-redirect=true";
        } catch (BusinessException exception) {
            addError(exception.getMessage());
        } catch (RuntimeException exception) {
            LOGGER.log(Level.SEVERE, "Не удалось сохранить подразделение", exception);
            addError("Не удалось сохранить подразделение. Обновите форму и попробуйте ещё раз.");
        }
        return null;
    }

    public String delete() {
        if (!formReady || departmentId == null) {
            return null;
        }
        if (!deleteConfirmed) {
            addError("Подтвердите удаление подразделения.");
            return null;
        }
        try {
            organizationService.deleteDepartment(departmentId);
            FacesContext context = FacesContext.getCurrentInstance();
            context.getExternalContext().getFlash().setKeepMessages(true);
            context.addMessage(null, new FacesMessage(FacesMessage.SEVERITY_INFO,
                    "Подразделение удалено.", null));
            return "/index.xhtml?faces-redirect=true";
        } catch (BusinessException exception) {
            addError(exception.getMessage());
        } catch (RuntimeException exception) {
            LOGGER.log(Level.SEVERE, "Не удалось удалить подразделение", exception);
            addError("Не удалось удалить подразделение. Обновите страницу и попробуйте ещё раз.");
        }
        return null;
    }

    private void buildParentLabels() {
        DepartmentTree tree = new DepartmentTree(parentOptions);
        parentOptions = tree.getDepartments();
        parentLabels = tree.getLabels();
    }

    private void addError(String message) {
        FacesContext.getCurrentInstance().addMessage(null,
                new FacesMessage(FacesMessage.SEVERITY_ERROR, message, null));
    }

    public void validateParentSelection(FacesContext context, UIComponent component, Object value) {
        if (value != null && parentOptions.stream().noneMatch(d -> d.getId().equals(value))) {
            throw new ValidatorException(new FacesMessage(FacesMessage.SEVERITY_ERROR,
                    "Выберите допустимое родительское подразделение.", null));
        }
    }

    public String parentLabel(Department department) {
        return parentLabels.get(department.getId());
    }

    public boolean isEditing() {
        return departmentId != null;
    }

    public boolean isRootDepartment() {
        return rootDepartment;
    }

    public boolean isFormReady() {
        return formReady;
    }

    public List<Department> getParentOptions() {
        return parentOptions;
    }

    public Long getRequestedId() {
        return requestedId;
    }

    public void setRequestedId(Long requestedId) {
        this.requestedId = requestedId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Long getParentId() {
        return parentId;
    }

    public void setParentId(Long parentId) {
        this.parentId = parentId;
    }

    public boolean isDeleteConfirmed() {
        return deleteConfirmed;
    }

    public void setDeleteConfirmed(boolean deleteConfirmed) {
        this.deleteConfirmed = deleteConfirmed;
    }
}
