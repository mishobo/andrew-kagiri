package com.school.domain.library;

import com.school.domain.core.TenantEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.Filter;

@Entity
@Table(name = "stocktake_items")
@Filter(name = TenantEntity.TENANT_FILTER)
public class StocktakeItem extends TenantEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "stocktake_id")
    private Stocktake stocktake;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "book_id")
    private Book book;

    @Column(nullable = false)
    private int expected;

    @Column(nullable = false)
    private int counted;

    public int variance() {
        return counted - expected;
    }

    public Stocktake getStocktake() { return stocktake; }
    public void setStocktake(Stocktake stocktake) { this.stocktake = stocktake; }
    public Book getBook() { return book; }
    public void setBook(Book book) { this.book = book; }
    public int getExpected() { return expected; }
    public void setExpected(int expected) { this.expected = expected; }
    public int getCounted() { return counted; }
    public void setCounted(int counted) { this.counted = counted; }
}
