package com.aircargo.authservice.domain.model;

/**
 * Rol de usuario del dominio.
 * Define los niveles de permiso del sistema.
 */
public enum UserRole {
    READ_ONLY,
    WAREHOUSE_ASSISTANT,
    OPERATIONS,
    TRAFFIC,
    LOAD_PLANNER,
    ADMIN,
    SUPER_USER,
    BI_USER
}
