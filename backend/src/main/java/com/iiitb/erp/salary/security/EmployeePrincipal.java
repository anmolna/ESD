package com.iiitb.erp.salary.security;

import com.iiitb.erp.salary.entity.Employee;
import com.iiitb.erp.salary.entity.Role;
import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

@Getter
public class EmployeePrincipal implements UserDetails {

    private final Long employeeId;
    private final String email;
    private final String fullName;
    private final Role role;
    private final String departmentName;
    private final Collection<? extends GrantedAuthority> authorities;

    public EmployeePrincipal(Employee employee) {
        this.employeeId = employee.getEmployeeId();
        this.email = employee.getEmail();
        this.fullName = employee.getFirstName() + " " + employee.getLastName();
        this.role = employee.getRole();
        this.departmentName = employee.getDepartment().getName();
        this.authorities = List.of(new SimpleGrantedAuthority("ROLE_" + employee.getRole().name()));
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return "";
    }

    @Override
    public String getUsername() {
        return email;
    }
}
