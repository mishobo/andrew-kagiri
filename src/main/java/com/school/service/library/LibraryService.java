package com.school.service.library;

import com.school.domain.library.Book;
import com.school.domain.library.BookCopy;
import com.school.domain.library.BookIssue;
import com.school.domain.library.Stocktake;
import com.school.domain.library.StocktakeItem;
import com.school.repository.library.BookCopyRepository;
import com.school.repository.library.BookIssueRepository;
import com.school.repository.library.BookRepository;
import com.school.repository.library.StocktakeRepository;
import com.school.repository.student.StudentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

@Service
public class LibraryService {

    /** KES per day for overdue returns. */
    public static final BigDecimal FINE_PER_DAY = BigDecimal.valueOf(5);
    public static final int LOAN_DAYS = 14;

    public record DashboardStats(long totalBooks, long available, long issued, long overdue,
                                 long reservations, BigDecimal outstandingFines) {}

    private final BookRepository bookRepository;
    private final BookCopyRepository copyRepository;
    private final BookIssueRepository issueRepository;
    private final StocktakeRepository stocktakeRepository;
    private final StudentRepository studentRepository;

    public LibraryService(BookRepository bookRepository, BookCopyRepository copyRepository,
                          BookIssueRepository issueRepository, StocktakeRepository stocktakeRepository,
                          StudentRepository studentRepository) {
        this.bookRepository = bookRepository;
        this.copyRepository = copyRepository;
        this.issueRepository = issueRepository;
        this.stocktakeRepository = stocktakeRepository;
        this.studentRepository = studentRepository;
    }

    @Transactional(readOnly = true)
    public DashboardStats dashboardStats() {
        return new DashboardStats(
                copyRepository.count(),
                copyRepository.countByStatus(BookCopy.Status.AVAILABLE),
                issueRepository.countByReturnedDateIsNull(),
                issueRepository.countByReturnedDateIsNullAndDueDateBefore(LocalDate.now()),
                0,
                issueRepository.outstandingFines());
    }

    @Transactional
    public Book addBook(String title, String author, String isbn, Book.Category category,
                        String classLevel, BigDecimal price, int copies) {
        Book book = new Book();
        book.setTitle(title.trim());
        book.setAuthor(author);
        book.setIsbn(isbn);
        book.setCategory(category);
        book.setClassLevel(classLevel);
        book.setPrice(price);
        book = bookRepository.save(book);
        addCopies(book, copies);
        return book;
    }

    @Transactional
    public void addCopies(Book book, int count) {
        long existing = copyRepository.countByBookId(book.getId());
        for (int i = 1; i <= count; i++) {
            BookCopy copy = new BookCopy();
            copy.setBook(book);
            copy.setCopyNumber("B%d-%03d".formatted(book.getId(), existing + i));
            copyRepository.save(copy);
        }
    }

    @Transactional
    public BookIssue issue(Long bookId, Long studentId) {
        BookCopy copy = copyRepository
                .findFirstByBookIdAndStatusOrderByCopyNumber(bookId, BookCopy.Status.AVAILABLE)
                .orElseThrow(() -> new IllegalStateException("No available copies of this book"));
        copy.setStatus(BookCopy.Status.ISSUED);
        BookIssue issue = new BookIssue();
        issue.setCopy(copy);
        issue.setStudent(studentRepository.getReferenceById(studentId));
        issue.setDueDate(LocalDate.now().plusDays(LOAN_DAYS));
        return issueRepository.save(issue);
    }

    @Transactional
    public BookIssue returnBook(Long issueId, boolean lost) {
        BookIssue issue = issueRepository.findById(issueId).orElseThrow();
        issue.setReturnedDate(LocalDate.now());
        BookCopy copy = issue.getCopy();
        copy.setStatus(lost ? BookCopy.Status.LOST : BookCopy.Status.AVAILABLE);
        if (issue.getDueDate().isBefore(LocalDate.now())) {
            long daysLate = ChronoUnit.DAYS.between(issue.getDueDate(), LocalDate.now());
            issue.setFineAmount(FINE_PER_DAY.multiply(BigDecimal.valueOf(daysLate)));
        }
        if (lost) {
            BigDecimal price = copy.getBook().getPrice();
            issue.setFineAmount(issue.getFineAmount().add(price != null ? price : BigDecimal.ZERO));
            issue.setRemarks("Book lost");
        }
        return issue;
    }

    @Transactional
    public BookIssue renew(Long issueId) {
        BookIssue issue = issueRepository.findById(issueId).orElseThrow();
        issue.setDueDate(issue.getDueDate().plusDays(LOAN_DAYS));
        issue.setRenewals(issue.getRenewals() + 1);
        return issue;
    }

    @Transactional
    public void payFine(Long issueId) {
        BookIssue issue = issueRepository.findById(issueId).orElseThrow();
        issue.setFinePaid(true);
    }

    @Transactional
    public void waiveFine(Long issueId) {
        BookIssue issue = issueRepository.findById(issueId).orElseThrow();
        issue.setFineAmount(BigDecimal.ZERO);
        issue.setFinePaid(true);
        issue.setRemarks((issue.getRemarks() != null ? issue.getRemarks() + " · " : "") + "Fine waived");
    }

    @Transactional
    public Stocktake recordStocktake(String notes, Map<Long, Integer> countedByBook) {
        Stocktake stocktake = new Stocktake();
        stocktake.setNotes(notes);
        for (Book book : bookRepository.findAllByOrderByTitle()) {
            Integer counted = countedByBook.get(book.getId());
            if (counted == null) {
                continue;
            }
            StocktakeItem item = new StocktakeItem();
            item.setStocktake(stocktake);
            item.setBook(book);
            item.setExpected((int) copyRepository.countByBookId(book.getId()));
            item.setCounted(counted);
            stocktake.getItems().add(item);
        }
        return stocktakeRepository.save(stocktake);
    }

    @Transactional(readOnly = true)
    public Map<Long, long[]> copyStats(List<Book> books) {
        return books.stream().collect(java.util.stream.Collectors.toMap(Book::getId,
                b -> new long[]{
                        copyRepository.countByBookId(b.getId()),
                        copyRepository.countByBookIdAndStatus(b.getId(), BookCopy.Status.AVAILABLE)}));
    }
}
