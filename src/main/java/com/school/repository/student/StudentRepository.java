package com.school.repository.student;

import com.school.domain.student.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Long>, JpaSpecificationExecutor<Student> {

    long countByStatus(Student.Status status);

    long countByStatusAndGender(Student.Status status, Student.Gender gender);

    long countByStatusAndCategory(Student.Status status, Student.Category category);

    @Query("select s.schoolClass.name, count(s) from Student s where s.status = :status " +
            "group by s.schoolClass.name, s.schoolClass.levelOrder order by s.schoolClass.levelOrder")
    List<Object[]> countByClass(@Param("status") Student.Status status);

    @Query("select max(s.admNo) from Student s")
    Optional<String> maxAdmNo();

    List<Student> findByStatusAndSchoolClassIdOrderByName(Student.Status status, Long classId);

    List<Student> findByStatusAndSchoolClassIdAndStreamIdOrderByName(Student.Status status, Long classId, Long streamId);
}
