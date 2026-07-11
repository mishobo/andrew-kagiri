package com.school.domain.timetable;

import com.school.domain.core.TenantEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.Filter;

@Entity
@Table(name = "timetable_slots")
@Filter(name = TenantEntity.TENANT_FILTER)
public class TimetableSlot extends TenantEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "version_id")
    private TimetableVersion version;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lesson_card_id")
    private LessonCard lessonCard;

    @Column(nullable = false, length = 3)
    private String day;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "period_id")
    private Period period;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "room_id")
    private Room room;

    @Column(nullable = false)
    private boolean pinned;

    public TimetableVersion getVersion() { return version; }
    public void setVersion(TimetableVersion version) { this.version = version; }
    public LessonCard getLessonCard() { return lessonCard; }
    public void setLessonCard(LessonCard lessonCard) { this.lessonCard = lessonCard; }
    public String getDay() { return day; }
    public void setDay(String day) { this.day = day; }
    public Period getPeriod() { return period; }
    public void setPeriod(Period period) { this.period = period; }
    public Room getRoom() { return room; }
    public void setRoom(Room room) { this.room = room; }
    public boolean isPinned() { return pinned; }
    public void setPinned(boolean pinned) { this.pinned = pinned; }
}
