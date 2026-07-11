package com.school.web.library;

import com.school.domain.library.Book;
import com.school.domain.student.Student;
import com.school.repository.library.AcquisitionRepository;
import com.school.repository.library.BookIssueRepository;
import com.school.repository.library.BookRepository;
import com.school.repository.library.StocktakeRepository;
import com.school.repository.student.StudentRepository;
import com.school.service.library.LibraryService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/library")
@PreAuthorize("hasAnyRole('SCHOOL_ADMIN','LIBRARIAN')")
public class LibraryController {

    private final LibraryService libraryService;
    private final BookRepository bookRepository;
    private final com.school.util.ListExporter listExporter;
    private final BookIssueRepository issueRepository;
    private final StocktakeRepository stocktakeRepository;
    private final AcquisitionRepository acquisitionRepository;
    private final StudentRepository studentRepository;

    public LibraryController(LibraryService libraryService, BookRepository bookRepository,
                             BookIssueRepository issueRepository, StocktakeRepository stocktakeRepository,
                             AcquisitionRepository acquisitionRepository, StudentRepository studentRepository,
                             com.school.util.ListExporter listExporter) {
        this.listExporter = listExporter;
        this.libraryService = libraryService;
        this.bookRepository = bookRepository;
        this.issueRepository = issueRepository;
        this.stocktakeRepository = stocktakeRepository;
        this.acquisitionRepository = acquisitionRepository;
        this.studentRepository = studentRepository;
    }

    // ----- Dashboard -----

    @GetMapping
    public String dashboard(Model model) {
        model.addAttribute("stats", libraryService.dashboardStats());
        model.addAttribute("recent", issueRepository.findRecent());
        model.addAttribute("overdueIssues", issueRepository.findOpen().stream()
                .filter(i -> i.isOverdue()).toList());
        model.addAttribute("mostBorrowed", issueRepository.mostBorrowed());
        model.addAttribute("byCategory", bookRepository.countByCategory());
        return "library/dashboard";
    }

    // ----- Books inventory -----

    @GetMapping("/books")
    public String books(@RequestParam(required = false) String q,
                        @RequestParam(required = false) Book.Category category,
                        Model model) {
        List<Book> books = bookRepository.findAllByOrderByTitle().stream()
                .filter(b -> q == null || q.isBlank()
                        || b.getTitle().toLowerCase().contains(q.toLowerCase())
                        || (b.getAuthor() != null && b.getAuthor().toLowerCase().contains(q.toLowerCase()))
                        || (b.getIsbn() != null && b.getIsbn().contains(q)))
                .filter(b -> category == null || b.getCategory() == category)
                .toList();
        model.addAttribute("books", books);
        model.addAttribute("copyStats", libraryService.copyStats(books));
        return "library/books";
    }

    @PostMapping("/books")
    public String addBook(@RequestParam String title, @RequestParam(required = false) String author,
                          @RequestParam(required = false) String isbn, @RequestParam Book.Category category,
                          @RequestParam(required = false) String classLevel,
                          @RequestParam(required = false) BigDecimal price,
                          @RequestParam(defaultValue = "1") int copies,
                          RedirectAttributes redirect) {
        libraryService.addBook(title, author, isbn, category, classLevel, price, copies);
        redirect.addFlashAttribute("toast", "Book added with " + copies + " copies");
        return "redirect:/library/books";
    }

    @PostMapping("/books/{id}/copies")
    public String addCopies(@PathVariable Long id, @RequestParam int copies, RedirectAttributes redirect) {
        libraryService.addCopies(bookRepository.findById(id).orElseThrow(), copies);
        redirect.addFlashAttribute("toast", copies + " copies added");
        return "redirect:/library/books";
    }

    @PostMapping("/books/{id}/delete")
    public String deleteBook(@PathVariable Long id, RedirectAttributes redirect) {
        bookRepository.deleteById(id);
        redirect.addFlashAttribute("toast", "Book deleted");
        return "redirect:/library/books";
    }

    @GetMapping("/books/export")
    public void exportBooks(@RequestParam(defaultValue = "csv") String format,
                            @org.springframework.security.core.annotation.AuthenticationPrincipal com.school.security.AppUserDetails user,
                            HttpServletResponse response) {
        List<Book> books = bookRepository.findAllByOrderByTitle();
        Map<Long, long[]> stats = libraryService.copyStats(books);
        listExporter.write(response, format, "books", "Books Inventory", user.getSchoolName(),
                List.of("Title", "Author", "ISBN", "Category", "Class Level", "Price", "Copies", "Available"),
                books, b -> List.of(b.getTitle(),
                        b.getAuthor() != null ? b.getAuthor() : "",
                        b.getIsbn() != null ? b.getIsbn() : "",
                        b.getCategory(), b.getClassLevel() != null ? b.getClassLevel() : "",
                        b.getPrice() != null ? b.getPrice() : "",
                        stats.get(b.getId())[0], stats.get(b.getId())[1]));
    }

    // ----- Circulation -----

    @GetMapping("/circulation")
    public String circulation(@RequestParam(defaultValue = "circulation") String tab, Model model) {
        model.addAttribute("tab", tab);
        model.addAttribute("openIssues", issueRepository.findOpen());
        model.addAttribute("fines", issueRepository.findWithFines());
        model.addAttribute("todayCount", issueRepository.countByIssuedDate(LocalDate.now()));
        model.addAttribute("overdueCount",
                issueRepository.countByReturnedDateIsNullAndDueDateBefore(LocalDate.now()));
        model.addAttribute("books", bookRepository.findAllByOrderByTitle());
        model.addAttribute("students",
                studentRepository.findAll().stream()
                        .filter(s -> s.getStatus() == Student.Status.ACTIVE)
                        .sorted(java.util.Comparator.comparing(Student::getAdmNo)).toList());
        return "library/circulation";
    }

    @PostMapping("/circulation/issue")
    public String issue(@RequestParam Long bookId, @RequestParam Long studentId, RedirectAttributes redirect) {
        try {
            libraryService.issue(bookId, studentId);
            redirect.addFlashAttribute("toast", "Book issued — due in " + LibraryService.LOAN_DAYS + " days");
        } catch (IllegalStateException e) {
            redirect.addFlashAttribute("toast", e.getMessage());
        }
        return "redirect:/library/circulation";
    }

    @PostMapping("/circulation/{id}/return")
    public String returnBook(@PathVariable Long id, @RequestParam(defaultValue = "false") boolean lost,
                             RedirectAttributes redirect) {
        var issue = libraryService.returnBook(id, lost);
        redirect.addFlashAttribute("toast", issue.getFineAmount().signum() > 0
                ? "Returned with fine KES " + issue.getFineAmount() : "Book returned");
        return "redirect:/library/circulation";
    }

    @PostMapping("/circulation/{id}/renew")
    public String renew(@PathVariable Long id, RedirectAttributes redirect) {
        var issue = libraryService.renew(id);
        redirect.addFlashAttribute("toast", "Renewed — new due date " + issue.getDueDate());
        return "redirect:/library/circulation";
    }

    @PostMapping("/circulation/{id}/pay-fine")
    public String payFine(@PathVariable Long id, RedirectAttributes redirect) {
        libraryService.payFine(id);
        redirect.addFlashAttribute("toast", "Fine marked as paid");
        return "redirect:/library/circulation?tab=fines";
    }

    @PostMapping("/circulation/{id}/waive-fine")
    public String waiveFine(@PathVariable Long id, RedirectAttributes redirect) {
        libraryService.waiveFine(id);
        redirect.addFlashAttribute("toast", "Fine waived");
        return "redirect:/library/circulation?tab=fines";
    }

    // ----- Reports -----

    @GetMapping("/reports")
    public String reports(@RequestParam(defaultValue = "accession") String tab,
                          @RequestParam(required = false) LocalDate from,
                          @RequestParam(required = false) LocalDate to,
                          Model model) {
        model.addAttribute("tab", tab);
        LocalDate effectiveTo = to != null ? to : LocalDate.now();
        LocalDate effectiveFrom = from != null ? from : effectiveTo.minusDays(90);
        model.addAttribute("from", effectiveFrom);
        model.addAttribute("to", effectiveTo);
        switch (tab) {
            case "accession" -> {
                List<Book> books = bookRepository.findAllByOrderByTitle();
                model.addAttribute("books", books);
                model.addAttribute("copyStats", libraryService.copyStats(books));
            }
            case "circulation" -> model.addAttribute("issues",
                    issueRepository.findByIssuedBetween(effectiveFrom, effectiveTo));
            case "overdue" -> model.addAttribute("issues", issueRepository.findOpen().stream()
                    .filter(i -> i.isOverdue()).toList());
            case "category" -> model.addAttribute("byCategory", bookRepository.countByCategory());
            default -> { }
        }
        return "library/reports";
    }

    // ----- Stocktake -----

    @GetMapping("/stocktake")
    public String stocktake(Model model) {
        List<Book> books = bookRepository.findAllByOrderByTitle();
        model.addAttribute("books", books);
        model.addAttribute("copyStats", libraryService.copyStats(books));
        model.addAttribute("history", stocktakeRepository.findAllByOrderByTakenOnDesc());
        return "library/stocktake";
    }

    @PostMapping("/stocktake")
    public String recordStocktake(@RequestParam(required = false) String notes,
                                  @RequestParam Map<String, String> params,
                                  RedirectAttributes redirect) {
        Map<Long, Integer> counted = new HashMap<>();
        params.forEach((key, value) -> {
            if (key.startsWith("counted_") && !value.isBlank()) {
                counted.put(Long.valueOf(key.substring("counted_".length())), Integer.valueOf(value));
            }
        });
        libraryService.recordStocktake(notes, counted);
        redirect.addFlashAttribute("toast", "Stocktake recorded for " + counted.size() + " titles");
        return "redirect:/library/stocktake";
    }

    // ----- Acquisitions -----

    @GetMapping("/acquisitions")
    public String acquisitions(Model model) {
        model.addAttribute("acquisitions", acquisitionRepository.findAllByOrderByDateDesc());
        model.addAttribute("books", bookRepository.findAllByOrderByTitle());
        return "library/acquisitions";
    }

    @PostMapping("/acquisitions")
    public String addAcquisition(@RequestParam Long bookId, @RequestParam int quantity,
                                 @RequestParam(required = false) BigDecimal unitCost,
                                 @RequestParam(required = false) String supplier,
                                 RedirectAttributes redirect) {
        Book book = bookRepository.findById(bookId).orElseThrow();
        com.school.domain.library.Acquisition acquisition = new com.school.domain.library.Acquisition();
        acquisition.setBook(book);
        acquisition.setQuantity(quantity);
        acquisition.setUnitCost(unitCost);
        acquisition.setSupplier(supplier);
        acquisitionRepository.save(acquisition);
        libraryService.addCopies(book, quantity);
        redirect.addFlashAttribute("toast", "Acquisition recorded — " + quantity + " copies added to stock");
        return "redirect:/library/acquisitions";
    }
}
