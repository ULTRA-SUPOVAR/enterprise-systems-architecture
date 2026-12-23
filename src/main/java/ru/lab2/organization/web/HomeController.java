package ru.lab2.organization.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import ru.lab2.organization.service.OrganizationService;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Controller
public class HomeController {
    private final OrganizationService service;

    public HomeController(OrganizationService service) {
        this.service = service;
    }

    @GetMapping("/")
    public String index(Model model) {
        DepartmentTree tree = new DepartmentTree(service.findDepartments());
        model.addAttribute("departments", tree.getDepartments());
        model.addAttribute("depths", tree.getDepths());
        model.addAttribute("employees", service.findEmployees());
        model.addAttribute("updatedAt",
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss")));
        return "index";
    }
}
