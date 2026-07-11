package com.school.service.core;

import com.school.config.TenantContext;
import com.school.domain.core.AcademicYear;
import com.school.domain.core.Role;
import com.school.domain.core.School;
import com.school.domain.core.SchoolClass;
import com.school.domain.core.Term;
import com.school.domain.core.User;
import com.school.dto.core.OnboardingForm;
import com.school.repository.core.AcademicYearRepository;
import com.school.repository.core.RoleRepository;
import com.school.repository.core.SchoolClassRepository;
import com.school.repository.core.SchoolRepository;
import com.school.repository.core.TermRepository;
import com.school.repository.core.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class OnboardingService {

    public static final List<String> DEFAULT_CLASSES = List.of(
            "PP1", "PP2", "GRADE 1", "GRADE 2", "GRADE 3", "GRADE 4", "GRADE 5",
            "GRADE 6", "GRADE 7", "GRADE 8", "GRADE 9");

    private final SchoolRepository schoolRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final AcademicYearRepository academicYearRepository;
    private final TermRepository termRepository;
    private final SchoolClassRepository schoolClassRepository;
    private final PasswordEncoder passwordEncoder;

    public OnboardingService(SchoolRepository schoolRepository, UserRepository userRepository,
                             RoleRepository roleRepository, AcademicYearRepository academicYearRepository,
                             TermRepository termRepository, SchoolClassRepository schoolClassRepository,
                             PasswordEncoder passwordEncoder) {
        this.schoolRepository = schoolRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.academicYearRepository = academicYearRepository;
        this.termRepository = termRepository;
        this.schoolClassRepository = schoolClassRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public boolean codeTaken(String code) {
        return schoolRepository.existsByCode(code);
    }

    public boolean emailTaken(String email) {
        return userRepository.existsByEmailIgnoreCase(email);
    }

    /**
     * Creates the school tenant, its admin user, the current academic year with
     * three terms, and the default CBC class list. Runs before any tenant is
     * bound, so it binds TenantContext itself for the tenant-scoped inserts.
     */
    @Transactional
    public School onboard(OnboardingForm form) {
        School school = new School();
        school.setCode(form.getSchoolCode().trim());
        school.setName(form.getSchoolName().trim());
        school.setCounty(form.getCounty());
        school.setPhone(form.getSchoolPhone());
        school = schoolRepository.save(school);

        Role adminRole = roleRepository.findByName(Role.SCHOOL_ADMIN).orElseThrow();
        User admin = new User();
        admin.setSchool(school);
        admin.setRole(adminRole);
        admin.setName(form.getAdminName().trim());
        admin.setEmail(form.getAdminEmail().trim().toLowerCase());
        admin.setPasswordHash(passwordEncoder.encode(form.getAdminPassword()));
        userRepository.save(admin);

        Long previousTenant = TenantContext.get();
        TenantContext.set(school.getId());
        try {
            createAcademicCalendar(LocalDate.now().getYear());
            int order = 0;
            for (String className : DEFAULT_CLASSES) {
                SchoolClass schoolClass = new SchoolClass();
                schoolClass.setName(className);
                schoolClass.setLevelOrder(order++);
                schoolClassRepository.save(schoolClass);
            }
        } finally {
            if (previousTenant != null) {
                TenantContext.set(previousTenant);
            } else {
                TenantContext.clear();
            }
        }
        return school;
    }

    @Transactional
    public void createAcademicCalendarIfAbsent(int year) {
        if (academicYearRepository.findAllByOrderByYearDesc().stream()
                .anyMatch(y -> y.getYear() == year)) {
            return;
        }
        createAcademicCalendar(year);
    }

    /**
     * Standard Kenyan school calendar: Term 1 Jan–Apr, Term 2 May–Aug, Term 3 Sep–Nov.
     * The term containing today's date is marked current.
     */
    public void createAcademicCalendar(int year) {
        AcademicYear academicYear = new AcademicYear();
        academicYear.setYear(year);
        academicYear.setCurrent(year == LocalDate.now().getYear());
        academicYearRepository.save(academicYear);

        LocalDate today = LocalDate.now();
        record TermDates(int number, LocalDate start, LocalDate end) {}
        List<TermDates> termDates = List.of(
                new TermDates(1, LocalDate.of(year, 1, 6), LocalDate.of(year, 4, 10)),
                new TermDates(2, LocalDate.of(year, 5, 4), LocalDate.of(year, 8, 7)),
                new TermDates(3, LocalDate.of(year, 9, 1), LocalDate.of(year, 11, 20)));

        for (TermDates dates : termDates) {
            Term term = new Term();
            term.setAcademicYear(academicYear);
            term.setTermNumber(dates.number());
            term.setName("Term " + dates.number());
            term.setStartDate(dates.start());
            term.setEndDate(dates.end());
            term.setCurrent(!today.isBefore(dates.start()) && !today.isAfter(dates.end()));
            termRepository.save(term);
        }
    }
}
