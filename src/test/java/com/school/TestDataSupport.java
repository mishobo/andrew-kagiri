package com.school;

import com.school.domain.core.Role;
import com.school.domain.core.School;
import com.school.domain.core.User;
import com.school.repository.core.RoleRepository;
import com.school.repository.core.SchoolRepository;
import com.school.repository.core.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

public abstract class TestDataSupport {

    @Autowired protected SchoolRepository schoolRepository;
    @Autowired protected UserRepository userRepository;
    @Autowired protected RoleRepository roleRepository;
    @Autowired protected PasswordEncoder passwordEncoder;
    @Autowired protected JdbcTemplate jdbcTemplate;

    protected void wipeTenantData() {
        // cascades to users, academic_years, terms, classes, streams; roles are reference data
        jdbcTemplate.execute("truncate table schools cascade");
    }

    protected School school(String code, String name) {
        School school = new School();
        school.setCode(code);
        school.setName(name);
        return schoolRepository.save(school);
    }

    protected User user(School school, String roleName, String name, String email, String password) {
        Role role = roleRepository.findByName(roleName).orElseThrow();
        User user = new User();
        user.setSchool(school);
        user.setRole(role);
        user.setName(name);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(password));
        return userRepository.save(user);
    }
}
