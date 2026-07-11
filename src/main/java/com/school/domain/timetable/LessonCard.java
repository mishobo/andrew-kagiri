package com.school.domain.timetable;

import com.school.domain.academic.Subject;
import com.school.domain.core.SchoolClass;
import com.school.domain.core.Stream;
import com.school.domain.core.Term;
import com.school.domain.core.TenantEntity;
import com.school.domain.staff.Staff;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.Filter;

@Entity
@Table(name = "lesson_cards")
@Filter(name = TenantEntity.TENANT_FILTER)
public class LessonCard extends TenantEntity {

    public enum Priority { NORMAL, HIGH }

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "teacher_id")
    private Staff teacher;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "subject_id")
    private Subject subject;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "class_id")
    private SchoolClass schoolClass;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "stream_id")
    private Stream stream;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "term_id")
    private Term term;

    @Column(name = "periods_per_week", nullable = false)
    private int periodsPerWeek = 4;

    @Column(name = "allow_double", nullable = false)
    private boolean allowDouble;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Priority priority = Priority.NORMAL;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "room_id")
    private Room room;

    /** Class-group key: class + stream identifies the student group. */
    public String groupKey() {
        return schoolClass.getId() + ":" + (stream != null ? stream.getId() : 0);
    }

    public String groupLabel() {
        return schoolClass.getName() + (stream != null ? " " + stream.getName() : "");
    }

    public Staff getTeacher() { return teacher; }
    public void setTeacher(Staff teacher) { this.teacher = teacher; }
    public Subject getSubject() { return subject; }
    public void setSubject(Subject subject) { this.subject = subject; }
    public SchoolClass getSchoolClass() { return schoolClass; }
    public void setSchoolClass(SchoolClass schoolClass) { this.schoolClass = schoolClass; }
    public Stream getStream() { return stream; }
    public void setStream(Stream stream) { this.stream = stream; }
    public Term getTerm() { return term; }
    public void setTerm(Term term) { this.term = term; }
    public int getPeriodsPerWeek() { return periodsPerWeek; }
    public void setPeriodsPerWeek(int periodsPerWeek) { this.periodsPerWeek = periodsPerWeek; }
    public boolean isAllowDouble() { return allowDouble; }
    public void setAllowDouble(boolean allowDouble) { this.allowDouble = allowDouble; }
    public Priority getPriority() { return priority; }
    public void setPriority(Priority priority) { this.priority = priority; }
    public Room getRoom() { return room; }
    public void setRoom(Room room) { this.room = room; }
}
