package com.school.service.core;

import com.school.config.TenantContext;
import com.school.domain.core.Role;
import com.school.domain.core.School;
import com.school.domain.core.SchoolClass;
import com.school.domain.core.Stream;
import com.school.domain.core.User;
import com.school.repository.core.RoleRepository;
import com.school.repository.core.SchoolClassRepository;
import com.school.repository.core.SchoolRepository;
import com.school.repository.core.StreamRepository;
import com.school.repository.core.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Seeds a demo school so every screen renders with data. Idempotent: skipped
 * when the demo school code already exists. Grows with each phase.
 */
@Component
@ConditionalOnProperty(name = "app.seed-demo", havingValue = "true")
public class DemoDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    public static final String DEMO_SCHOOL_CODE = "350";

    private final SchoolRepository schoolRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final SchoolClassRepository schoolClassRepository;
    private final StreamRepository streamRepository;
    private final OnboardingService onboardingService;
    private final PasswordEncoder passwordEncoder;

    public DemoDataSeeder(SchoolRepository schoolRepository, UserRepository userRepository,
                          RoleRepository roleRepository, SchoolClassRepository schoolClassRepository,
                          StreamRepository streamRepository, OnboardingService onboardingService,
                          PasswordEncoder passwordEncoder) {
        this.schoolRepository = schoolRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.schoolClassRepository = schoolClassRepository;
        this.streamRepository = streamRepository;
        this.onboardingService = onboardingService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (schoolRepository.existsByCode(DEMO_SCHOOL_CODE)) {
            return;
        }
        log.info("Seeding demo school (code {})", DEMO_SCHOOL_CODE);

        School school = new School();
        school.setCode(DEMO_SCHOOL_CODE);
        school.setName("Fountain Learning Center Nanyuki Ltd");
        school.setCounty("Laikipia");
        school.setAddress("P.O. Box 1450-10400, Nanyuki");
        school.setPhone("0712345678");
        school.setEmail("info@fountainlearning.ac.ke");
        school.setMotto("Knowledge is Light");
        school = schoolRepository.save(school);

        Map<String, Role> roles = Map.of(
                Role.SCHOOL_ADMIN, role(Role.SCHOOL_ADMIN),
                Role.TEACHER, role(Role.TEACHER),
                Role.ACCOUNTANT, role(Role.ACCOUNTANT),
                Role.LIBRARIAN, role(Role.LIBRARIAN));

        user(school, roles.get(Role.SCHOOL_ADMIN), "Hussein Mishobo", "admin@fountain.ac.ke", "0721358375");
        user(school, roles.get(Role.TEACHER), "Caroline Wanjiru Kamau", "teacher@fountain.ac.ke", "0723697841");
        user(school, roles.get(Role.ACCOUNTANT), "Peter Otieno Odhiambo", "accountant@fountain.ac.ke", "0728559055");
        user(school, roles.get(Role.LIBRARIAN), "Grace Njeri Mwangi", "librarian@fountain.ac.ke", "0727570270");

        TenantContext.set(school.getId());
        try {
            onboardingService.createAcademicCalendar(LocalDate.now().getYear());

            int order = 0;
            for (String className : OnboardingService.DEFAULT_CLASSES) {
                SchoolClass schoolClass = new SchoolClass();
                schoolClass.setName(className);
                schoolClass.setLevelOrder(order++);
                schoolClass = schoolClassRepository.save(schoolClass);

                // PP1–Grade 6 run BLUE/YELLOW streams; junior school (7–9) runs a single JS stream
                List<String> streamNames = schoolClass.getLevelOrder() >= 8
                        ? List.of("JS") : List.of("BLUE", "YELLOW");
                for (String streamName : streamNames) {
                    Stream stream = new Stream();
                    stream.setSchoolClass(schoolClass);
                    stream.setName(streamName);
                    streamRepository.save(stream);
                }
            }
        } finally {
            TenantContext.clear();
        }
        log.info("Demo school seeded — login admin@fountain.ac.ke / admin123");
    }

    private Role role(String name) {
        return roleRepository.findByName(name).orElseThrow();
    }

    private void user(School school, Role role, String name, String email, String phone) {
        User user = new User();
        user.setSchool(school);
        user.setRole(role);
        user.setName(name);
        user.setEmail(email);
        user.setPhone(phone);
        user.setPasswordHash(passwordEncoder.encode("admin123"));
        userRepository.save(user);
    }
}
