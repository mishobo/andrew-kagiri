package com.school.domain.academic;

import com.school.domain.core.TenantEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import org.hibernate.annotations.Filter;

@Entity
@Table(name = "grade_bands")
@Filter(name = TenantEntity.TENANT_FILTER)
public class GradeBand extends TenantEntity {

    @Column(nullable = false, length = 10)
    private String grade;

    @Column(name = "min_score", nullable = false)
    private int minScore;

    @Column(name = "max_score", nullable = false)
    private int maxScore;

    @Column(length = 80)
    private String remark;

    public String getGrade() { return grade; }
    public void setGrade(String grade) { this.grade = grade; }
    public int getMinScore() { return minScore; }
    public void setMinScore(int minScore) { this.minScore = minScore; }
    public int getMaxScore() { return maxScore; }
    public void setMaxScore(int maxScore) { this.maxScore = maxScore; }
    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
