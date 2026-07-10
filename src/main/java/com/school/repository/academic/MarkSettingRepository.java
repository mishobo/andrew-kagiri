package com.school.repository.academic;

import com.school.domain.academic.MarkSetting;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MarkSettingRepository extends JpaRepository<MarkSetting, Long> {

    List<MarkSetting> findAllByOrderByIdDesc();

    Optional<MarkSetting> findBySubjectIdAndSchoolClassIdAndStreamIdAndExamId(
            Long subjectId, Long classId, Long streamId, Long examId);

    Optional<MarkSetting> findBySubjectIdAndSchoolClassIdAndStreamIsNullAndExamId(
            Long subjectId, Long classId, Long examId);
}
