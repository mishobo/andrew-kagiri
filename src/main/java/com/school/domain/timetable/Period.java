package com.school.domain.timetable;

import com.school.domain.core.TenantEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import org.hibernate.annotations.Filter;

import java.time.LocalTime;
import java.util.Arrays;
import java.util.List;

@Entity
@Table(name = "periods")
@Filter(name = TenantEntity.TENANT_FILTER)
public class Period extends TenantEntity {

    public enum Type { LESSON, BREAK, LUNCH }

    public static final List<String> ALL_DAYS = List.of("MON", "TUE", "WED", "THU", "FRI");

    @Column(nullable = false, length = 40)
    private String label;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Type type = Type.LESSON;

    @Column(nullable = false)
    private int position;

    @Column(nullable = false, length = 40)
    private String days = "MON,TUE,WED,THU,FRI";

    public List<String> activeDays() {
        return Arrays.asList(days.split(","));
    }

    public boolean activeOn(String day) {
        return days.contains(day);
    }

    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }
    public LocalTime getStartTime() { return startTime; }
    public void setStartTime(LocalTime startTime) { this.startTime = startTime; }
    public LocalTime getEndTime() { return endTime; }
    public void setEndTime(LocalTime endTime) { this.endTime = endTime; }
    public Type getType() { return type; }
    public void setType(Type type) { this.type = type; }
    public int getPosition() { return position; }
    public void setPosition(int position) { this.position = position; }
    public String getDays() { return days; }
    public void setDays(String days) { this.days = days; }
}
