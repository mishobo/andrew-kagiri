package com.school.domain.library;

import com.school.domain.core.TenantEntity;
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
@Table(name = "book_copies")
@Filter(name = TenantEntity.TENANT_FILTER)
public class BookCopy extends TenantEntity {

    public enum Status { AVAILABLE, ISSUED, LOST, DAMAGED }

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "book_id")
    private Book book;

    @Column(name = "copy_number", nullable = false, length = 30)
    private String copyNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private Status status = Status.AVAILABLE;

    public Book getBook() { return book; }
    public void setBook(Book book) { this.book = book; }
    public String getCopyNumber() { return copyNumber; }
    public void setCopyNumber(String copyNumber) { this.copyNumber = copyNumber; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
}
