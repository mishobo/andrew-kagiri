package com.school.domain.core;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "roles")
public class Role extends BaseEntity {

    public static final String SCHOOL_ADMIN = "SCHOOL_ADMIN";
    public static final String TEACHER = "TEACHER";
    public static final String ACCOUNTANT = "ACCOUNTANT";
    public static final String LIBRARIAN = "LIBRARIAN";
    public static final String PARENT = "PARENT";

    @Column(nullable = false, unique = true, length = 40)
    private String name;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String displayName() {
        return switch (name) {
            case SCHOOL_ADMIN -> "School Admin";
            case TEACHER -> "Teacher";
            case ACCOUNTANT -> "Accountant";
            case LIBRARIAN -> "Librarian";
            case PARENT -> "Parent";
            default -> name;
        };
    }
}
