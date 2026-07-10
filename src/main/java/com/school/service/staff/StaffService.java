package com.school.service.staff;

import com.school.domain.staff.Staff;
import com.school.domain.student.Student;
import com.school.dto.staff.StaffForm;
import com.school.repository.staff.StaffRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
public class StaffService {

    public record RoleCount(String role, long count) {}

    public record Stats(long total, long male, long female, long teaching, long nonTeaching,
                        List<RoleCount> byRole) {}

    private final StaffRepository staffRepository;

    public StaffService(StaffRepository staffRepository) {
        this.staffRepository = staffRepository;
    }

    @Transactional(readOnly = true)
    public Stats stats(Staff.Status status) {
        List<RoleCount> byRole = staffRepository.countByRole(status).stream()
                .map(row -> new RoleCount((String) row[0], (Long) row[1]))
                .toList();
        return new Stats(
                staffRepository.countByStatus(status),
                staffRepository.countByStatusAndGender(status, Student.Gender.MALE),
                staffRepository.countByStatusAndGender(status, Student.Gender.FEMALE),
                staffRepository.countByStatusAndEmploymentType(status, Staff.EmploymentType.TEACHING),
                staffRepository.countByStatusAndEmploymentType(status, Staff.EmploymentType.NON_TEACHING),
                byRole);
    }

    @Transactional(readOnly = true)
    public Page<Staff> page(Staff.Status status, String q, String role, Student.Gender gender,
                            Staff.EmploymentType employmentType, int page, int size) {
        Specification<Staff> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("status"), status));
            if (q != null && !q.isBlank()) {
                String like = "%" + q.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("name")), like),
                        cb.like(cb.lower(root.get("idPassport")), like),
                        cb.like(cb.lower(root.get("email")), like)));
            }
            if (role != null && !role.isBlank()) {
                predicates.add(cb.equal(root.get("staffRole"), role));
            }
            if (gender != null) {
                predicates.add(cb.equal(root.get("gender"), gender));
            }
            if (employmentType != null) {
                predicates.add(cb.equal(root.get("employmentType"), employmentType));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        return staffRepository.findAll(spec, PageRequest.of(page, size, Sort.by("name")));
    }

    @Transactional(readOnly = true)
    public List<Staff> list(Staff.Status status, String q, String role, Student.Gender gender,
                            Staff.EmploymentType employmentType) {
        return page(status, q, role, gender, employmentType, 0, Integer.MAX_VALUE).getContent();
    }

    @Transactional
    public Staff create(StaffForm form) {
        Staff staff = new Staff();
        apply(form, staff);
        return staffRepository.save(staff);
    }

    @Transactional
    public Staff update(Long id, StaffForm form) {
        Staff staff = staffRepository.findById(id).orElseThrow();
        apply(form, staff);
        return staff;
    }

    @Transactional
    public void markFormer(Long id, LocalDate date, String remarks) {
        Staff staff = staffRepository.findById(id).orElseThrow();
        staff.setStatus(Staff.Status.FORMER);
        staff.setExitDate(date != null ? date : LocalDate.now());
        staff.setExitRemarks(remarks);
    }

    @Transactional
    public void reinstate(Long id) {
        Staff staff = staffRepository.findById(id).orElseThrow();
        staff.setStatus(Staff.Status.ACTIVE);
        staff.setExitDate(null);
        staff.setExitRemarks(null);
    }

    @Transactional
    public void delete(Long id) {
        staffRepository.deleteById(id);
    }

    private void apply(StaffForm form, Staff staff) {
        staff.setIdPassport(form.getIdPassport().trim());
        staff.setName(form.getName().trim());
        staff.setGender(form.getGender());
        staff.setStaffRole(form.getStaffRole());
        staff.setEmploymentType(form.getEmploymentType());
        staff.setPhone(form.getPhone());
        staff.setEmail(form.getEmail());
        staff.setTscNo(form.getTscNo());
        staff.setHireDate(form.getHireDate());
    }
}
