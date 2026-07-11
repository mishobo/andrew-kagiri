package com.school.service.finance;

import com.school.domain.core.SchoolClass;
import com.school.domain.core.Term;
import com.school.domain.finance.FeeStructure;
import com.school.domain.finance.FeeVotehead;
import com.school.domain.finance.InvoiceRun;
import com.school.domain.finance.StudentInvoiceItem;
import com.school.domain.student.Student;
import com.school.repository.core.SchoolClassRepository;
import com.school.repository.core.TermRepository;
import com.school.repository.finance.FeeStructureRepository;
import com.school.repository.finance.FeeVoteheadRepository;
import com.school.repository.finance.FeePaymentRepository;
import com.school.repository.finance.InvoiceRunRepository;
import com.school.repository.finance.StudentInvoiceItemRepository;
import com.school.repository.student.StudentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class FeesService {

    public record StructureRow(SchoolClass schoolClass, Term term, long voteheads,
                               BigDecimal total, boolean invoiced) {}

    public record BalanceRow(Student student, BigDecimal invoiced, BigDecimal paid, BigDecimal balance) {}

    private final FeeVoteheadRepository voteheadRepository;
    private final FeeStructureRepository structureRepository;
    private final InvoiceRunRepository invoiceRunRepository;
    private final StudentInvoiceItemRepository invoiceItemRepository;
    private final FeePaymentRepository paymentRepository;
    private final StudentRepository studentRepository;
    private final SchoolClassRepository schoolClassRepository;
    private final TermRepository termRepository;

    public FeesService(FeeVoteheadRepository voteheadRepository, FeeStructureRepository structureRepository,
                       InvoiceRunRepository invoiceRunRepository, StudentInvoiceItemRepository invoiceItemRepository,
                       FeePaymentRepository paymentRepository, StudentRepository studentRepository,
                       SchoolClassRepository schoolClassRepository, TermRepository termRepository) {
        this.voteheadRepository = voteheadRepository;
        this.structureRepository = structureRepository;
        this.invoiceRunRepository = invoiceRunRepository;
        this.invoiceItemRepository = invoiceItemRepository;
        this.paymentRepository = paymentRepository;
        this.studentRepository = studentRepository;
        this.schoolClassRepository = schoolClassRepository;
        this.termRepository = termRepository;
    }

    public Term currentTerm() {
        return termRepository.findFirstByCurrentTrue()
                .orElseThrow(() -> new IllegalStateException("No current term configured"));
    }

    // ----- Fee structures -----

    @Transactional
    public void setFee(Long classId, Long termId, Long voteheadId, BigDecimal amount) {
        FeeStructure structure = structureRepository
                .findBySchoolClassIdAndTermIdAndVoteheadId(classId, termId, voteheadId)
                .orElseGet(FeeStructure::new);
        if (structure.getId() == null) {
            structure.setSchoolClass(schoolClassRepository.getReferenceById(classId));
            structure.setTerm(termRepository.getReferenceById(termId));
            structure.setVotehead(voteheadRepository.getReferenceById(voteheadId));
        }
        structure.setAmount(amount);
        structureRepository.save(structure);
    }

    @Transactional(readOnly = true)
    public List<StructureRow> structureRows() {
        Map<Long, SchoolClass> classes = schoolClassRepository.findAll().stream()
                .collect(Collectors.toMap(SchoolClass::getId, Function.identity()));
        Map<Long, Term> terms = termRepository.findAll().stream()
                .collect(Collectors.toMap(Term::getId, Function.identity()));
        List<StructureRow> rows = new ArrayList<>();
        for (Object[] row : structureRepository.summarize()) {
            Long classId = (Long) row[0];
            Long termId = (Long) row[1];
            boolean invoiced = invoiceRunRepository.findBySchoolClassIdAndTermId(classId, termId).isPresent();
            rows.add(new StructureRow(classes.get(classId), terms.get(termId),
                    (Long) row[2], (BigDecimal) row[3], invoiced));
        }
        rows.sort(Comparator.comparing((StructureRow r) -> r.term().getAcademicYear().getYear()).reversed()
                .thenComparing(r -> r.term().getTermNumber())
                .thenComparing(r -> r.schoolClass().getLevelOrder()));
        return rows;
    }

    /**
     * Generates invoice items for every active student in the class from the
     * class/term fee structure. Skips voteheads a student already has (safe to
     * re-run after adding a votehead). Honours votehead applies-to scope.
     */
    @Transactional
    public int generateInvoices(Long classId, Long termId) {
        List<FeeStructure> structures = structureRepository.findByClassAndTerm(classId, termId);
        List<Student> students = studentRepository
                .findByStatusAndSchoolClassIdOrderByName(Student.Status.ACTIVE, classId);
        int created = 0;
        for (Student student : students) {
            for (FeeStructure structure : structures) {
                FeeVotehead votehead = structure.getVotehead();
                if (!votehead.isActive() || !appliesTo(votehead, student)) {
                    continue;
                }
                if (invoiceItemRepository.existsByStudentIdAndTermIdAndVoteheadId(
                        student.getId(), termId, votehead.getId())) {
                    continue;
                }
                StudentInvoiceItem item = new StudentInvoiceItem();
                item.setStudent(student);
                item.setTerm(termRepository.getReferenceById(termId));
                item.setVotehead(votehead);
                item.setAmount(structure.getAmount());
                invoiceItemRepository.save(item);
                created++;
            }
        }
        if (invoiceRunRepository.findBySchoolClassIdAndTermId(classId, termId).isEmpty()) {
            InvoiceRun run = new InvoiceRun();
            run.setSchoolClass(schoolClassRepository.getReferenceById(classId));
            run.setTerm(termRepository.getReferenceById(termId));
            invoiceRunRepository.save(run);
        }
        return created;
    }

    private boolean appliesTo(FeeVotehead votehead, Student student) {
        return switch (votehead.getAppliesTo()) {
            case ALL -> true;
            case BOARDING -> student.getCategory() == Student.Category.BOARDING;
            case DAY -> student.getCategory() == Student.Category.DAY;
        };
    }

    /** Copies fee structures from one term to another (recurring fees). */
    @Transactional
    public int carryForwardStructures(Long fromTermId, Long toTermId) {
        int copied = 0;
        for (SchoolClass schoolClass : schoolClassRepository.findAllByOrderByLevelOrder()) {
            for (FeeStructure structure : structureRepository.findByClassAndTerm(schoolClass.getId(), fromTermId)) {
                if (structureRepository.findBySchoolClassIdAndTermIdAndVoteheadId(
                        schoolClass.getId(), toTermId, structure.getVotehead().getId()).isEmpty()) {
                    setFee(schoolClass.getId(), toTermId, structure.getVotehead().getId(), structure.getAmount());
                    copied++;
                }
            }
        }
        return copied;
    }

    // ----- Adjustments -----

    @Transactional
    public void adjust(Long studentId, Long termId, Long voteheadId, BigDecimal amount) {
        StudentInvoiceItem item = new StudentInvoiceItem();
        item.setStudent(studentRepository.getReferenceById(studentId));
        item.setTerm(termRepository.getReferenceById(termId));
        item.setVotehead(voteheadRepository.getReferenceById(voteheadId));
        item.setAmount(amount);
        item.setSource(StudentInvoiceItem.Source.ADJUSTMENT);
        invoiceItemRepository.save(item);
    }

    // ----- Balances -----

    @Transactional(readOnly = true)
    public BigDecimal balance(Long studentId, Long termId) {
        return invoiceItemRepository.invoicedTotal(studentId, termId)
                .subtract(paymentRepository.paidTotal(studentId, termId));
    }

    @Transactional(readOnly = true)
    public List<BalanceRow> balances(Long termId, Long classId, LocalDate asAt) {
        Map<Long, BigDecimal> invoiced = invoiceItemRepository.invoicedByStudent(termId).stream()
                .collect(Collectors.toMap(r -> (Long) r[0], r -> (BigDecimal) r[1]));
        Map<Long, BigDecimal> paid = (asAt == null
                ? paymentRepository.paidByStudent(termId)
                : paymentRepository.paidByStudentAsAt(termId, asAt)).stream()
                .collect(Collectors.toMap(r -> (Long) r[0], r -> (BigDecimal) r[1]));
        List<Student> students = classId != null
                ? studentRepository.findByStatusAndSchoolClassIdOrderByName(Student.Status.ACTIVE, classId)
                : studentRepository.findAll().stream()
                        .filter(s -> s.getStatus() == Student.Status.ACTIVE)
                        .sorted(Comparator.comparing(Student::getAdmNo)).toList();
        List<BalanceRow> rows = new ArrayList<>();
        for (Student student : students) {
            BigDecimal inv = invoiced.getOrDefault(student.getId(), BigDecimal.ZERO);
            BigDecimal pd = paid.getOrDefault(student.getId(), BigDecimal.ZERO);
            rows.add(new BalanceRow(student, inv, pd, inv.subtract(pd)));
        }
        return rows;
    }

    // ----- Close term -----

    /** Preview of balances that closing the term would carry forward. */
    @Transactional(readOnly = true)
    public List<BalanceRow> closeTermPreview(Long termId) {
        return balances(termId, null, null).stream()
                .filter(r -> r.balance().signum() != 0)
                .toList();
    }

    /**
     * Irreversible: writes each student's outstanding balance to the next term
     * as a "Balance B/F" invoice item (credits carry as negative B/F) and marks
     * the term closed.
     */
    @Transactional
    public int closeTerm(Long termId) {
        Term term = termRepository.findById(termId).orElseThrow();
        if (term.isClosed()) {
            throw new IllegalStateException("Term is already closed");
        }
        Term nextTerm = nextTerm(term).orElseThrow(
                () -> new IllegalStateException("No next term found to carry balances into"));
        FeeVotehead bf = voteheadRepository.findByName(FeeVotehead.BALANCE_BF)
                .orElseGet(() -> {
                    FeeVotehead votehead = new FeeVotehead();
                    votehead.setName(FeeVotehead.BALANCE_BF);
                    votehead.setPriority(0);
                    votehead.setSystem(true);
                    return voteheadRepository.save(votehead);
                });
        int carried = 0;
        for (BalanceRow row : closeTermPreview(termId)) {
            StudentInvoiceItem item = new StudentInvoiceItem();
            item.setStudent(row.student());
            item.setTerm(nextTerm);
            item.setVotehead(bf);
            item.setAmount(row.balance());
            item.setSource(StudentInvoiceItem.Source.BF);
            invoiceItemRepository.save(item);
            carried++;
        }
        term.setClosed(true);
        if (!nextTerm.isCurrent()) {
            term.setCurrent(false);
            nextTerm.setCurrent(true);
        }
        return carried;
    }

    private Optional<Term> nextTerm(Term term) {
        List<Term> sameYear = termRepository.findByAcademicYearIdOrderByTermNumber(
                term.getAcademicYear().getId());
        return sameYear.stream()
                .filter(t -> t.getTermNumber() == term.getTermNumber() + 1)
                .findFirst();
    }

    @Transactional(readOnly = true)
    public Map<String, Object> invoiceForStudent(Long studentId, Long termId) {
        Student student = studentRepository.findById(studentId).orElseThrow();
        List<StudentInvoiceItem> items = invoiceItemRepository.findForStudentTerm(studentId, termId);
        BigDecimal invoiced = items.stream().map(StudentInvoiceItem::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal paid = paymentRepository.paidTotal(studentId, termId);
        Map<String, Object> model = new HashMap<>();
        model.put("student", student);
        model.put("items", items);
        model.put("invoiced", invoiced);
        model.put("paid", paid);
        model.put("balance", invoiced.subtract(paid));
        model.put("payments", paymentRepository.findForStudentTerm(studentId, termId));
        return model;
    }
}
