package com.iiitb.erp.salary.entity;

/**
 * RBAC roles enforced across the Academic ERP application.
 * ADMIN corresponds to authorized Accounts department personnel;
 * USER corresponds to all other non-Accounts employees.
 */
public enum Role {
    ADMIN,
    USER
}
