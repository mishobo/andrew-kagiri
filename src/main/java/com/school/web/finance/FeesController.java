package com.school.web.finance;

import com.school.domain.core.Term;
import com.school.domain.finance.FeeVotehead;
import com.school.repository.core.SchoolClassRepository;
import com.school.repository.core.TermRepository;
import com.school.repository.finance.FeeStructureRepository;
import com.school.repository.finance.FeeVoteheadRepository;
import com.school.repository.student.StudentRepository;
import com.school.service.finance.FeesService;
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
import java.util.Comparator;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/finance/fees")
@PreAuthorize("hasAnyRole('SCHOOL_ADMIN','ACCOUNTANT')")
public class FeesController {

    private final FeesService feesService;
    private final FeeVoteheadRepository voteheadRepository;
    private final FeeStructureRepository structureRepository;
    private final SchoolClassRepository schoolClassRepository;
    private final TermRepository termRepository;
    private final StudentRepository studentRepository;

    public FeesController(FeesService feesService, FeeVoteheadRepository voteheadRepository,
                          FeeStructureRepository structureRepository,
                          SchoolClassRepository schoolClassRepository, TermRepository termRepository,
                          StudentRepository studentRepository) {
        this.feesService = feesService;
        this.voteheadRepository = voteheadRepository;
        this.structureRepository = structureRepository;
        this.schoolClassRepository = schoolClassRepository;
        this.termRepository = termRepository;
        this.studentRepository = studentRepository;
    }

    @GetMapping
    public String fees(@RequestParam(defaultValue = "voteheads") String tab,
                       @RequestParam(required = false) Long classId,
                       @RequestParam(required = false) Long termId,
                       @RequestParam(required = false) Long studentId,
                       Model model) {
        model.addAttribute("tab", tab);
        model.addAttribute("voteheads", voteheadRepository.findAllByOrderByPriority());
        model.addAttribute("classes", schoolClassRepository.findAllByOrderByLevelOrder());
        List<Term> terms = termRepository.findAll().stream()
                .sorted(Comparator.comparing((Term t) -> t.getAcademicYear().getYear()).reversed()
                        .thenComparing(Term::getTermNumber))
                .toList();
        model.addAttribute("terms", terms);
        model.addAttribute("currentTerm", feesService.currentTerm());
        switch (tab) {
            case "set-fees" -> {
                model.addAttribute("rows", feesService.structureRows());
                if (classId != null && termId != null) {
                    model.addAttribute("editClassId", classId);
                    model.addAttribute("editTermId", termId);
                    model.addAttribute("structures", structureRepository.findByClassAndTerm(classId, termId));
                }
            }
            case "invoice-student", "adjustment" -> {
                model.addAttribute("students", activeStudents());
                Long effectiveTerm = termId != null ? termId : feesService.currentTerm().getId();
                model.addAttribute("selectedTermId", effectiveTerm);
                if (studentId != null) {
                    model.addAttribute("selectedStudentId", studentId);
                    model.addAllAttributes(feesService.invoiceForStudent(studentId, effectiveTerm));
                }
            }
            case "close-term" -> {
                Term current = feesService.currentTerm();
                model.addAttribute("closeTermTarget", current);
                model.addAttribute("preview", feesService.closeTermPreview(current.getId()));
            }
            default -> { }
        }
        return "finance/fees";
    }

    private List<com.school.domain.student.Student> activeStudents() {
        return studentRepository.findAll().stream()
                .filter(s -> s.getStatus() == com.school.domain.student.Student.Status.ACTIVE)
                .sorted(Comparator.comparing(com.school.domain.student.Student::getAdmNo))
                .toList();
    }

    // ----- Voteheads -----

    @PostMapping("/voteheads")
    public String addVotehead(@RequestParam String name, @RequestParam int priority,
                              @RequestParam FeeVotehead.AppliesTo appliesTo, RedirectAttributes redirect) {
        FeeVotehead votehead = new FeeVotehead();
        votehead.setName(name.trim());
        votehead.setPriority(priority);
        votehead.setAppliesTo(appliesTo);
        voteheadRepository.save(votehead);
        redirect.addFlashAttribute("toast", "Votehead added");
        return "redirect:/finance/fees?tab=voteheads";
    }

    @PostMapping("/voteheads/{id}/toggle")
    public String toggleVotehead(@PathVariable Long id, RedirectAttributes redirect) {
        FeeVotehead votehead = voteheadRepository.findById(id).orElseThrow();
        votehead.setActive(!votehead.isActive());
        voteheadRepository.save(votehead);
        redirect.addFlashAttribute("toast", votehead.isActive() ? "Votehead activated" : "Votehead deactivated");
        return "redirect:/finance/fees?tab=voteheads";
    }

    @PostMapping("/voteheads/{id}/delete")
    public String deleteVotehead(@PathVariable Long id, RedirectAttributes redirect) {
        FeeVotehead votehead = voteheadRepository.findById(id).orElseThrow();
        if (votehead.isSystem()) {
            redirect.addFlashAttribute("toast", "System voteheads cannot be deleted");
        } else {
            voteheadRepository.deleteById(id);
            redirect.addFlashAttribute("toast", "Votehead deleted");
        }
        return "redirect:/finance/fees?tab=voteheads";
    }

    // ----- Set fees & invoice -----

    @PostMapping("/set-fees")
    public String setFees(@RequestParam Long classId, @RequestParam Long termId,
                          @RequestParam Map<String, String> params, RedirectAttributes redirect) {
        int saved = 0;
        for (Map.Entry<String, String> entry : params.entrySet()) {
            if (entry.getKey().startsWith("amount_") && !entry.getValue().isBlank()) {
                Long voteheadId = Long.valueOf(entry.getKey().substring("amount_".length()));
                BigDecimal amount = new BigDecimal(entry.getValue());
                if (amount.signum() > 0) {
                    feesService.setFee(classId, termId, voteheadId, amount);
                    saved++;
                }
            }
        }
        redirect.addFlashAttribute("toast", saved + " fee amounts saved");
        return "redirect:/finance/fees?tab=set-fees&classId=" + classId + "&termId=" + termId;
    }

    @PostMapping("/generate")
    public String generate(@RequestParam Long classId, @RequestParam Long termId, RedirectAttributes redirect) {
        int created = feesService.generateInvoices(classId, termId);
        redirect.addFlashAttribute("toast", created + " invoice items generated");
        return "redirect:/finance/fees?tab=set-fees";
    }

    @PostMapping("/recurring")
    public String recurring(@RequestParam Long fromTermId, @RequestParam Long toTermId,
                            RedirectAttributes redirect) {
        int copied = feesService.carryForwardStructures(fromTermId, toTermId);
        redirect.addFlashAttribute("toast", copied + " fee amounts carried forward");
        return "redirect:/finance/fees?tab=recurring";
    }

    // ----- Adjustment -----

    @PostMapping("/adjustment")
    public String adjust(@RequestParam Long studentId, @RequestParam Long termId,
                         @RequestParam Long voteheadId, @RequestParam BigDecimal amount,
                         RedirectAttributes redirect) {
        feesService.adjust(studentId, termId, voteheadId, amount);
        redirect.addFlashAttribute("toast", "Adjustment posted");
        return "redirect:/finance/fees?tab=adjustment&studentId=" + studentId + "&termId=" + termId;
    }

    // ----- Close term -----

    @PostMapping("/close-term")
    public String closeTerm(@RequestParam Long termId, RedirectAttributes redirect) {
        try {
            int carried = feesService.closeTerm(termId);
            redirect.addFlashAttribute("toast",
                    "Term closed — " + carried + " balances carried forward. This cannot be undone.");
        } catch (IllegalStateException e) {
            redirect.addFlashAttribute("toast", e.getMessage());
        }
        return "redirect:/finance/fees?tab=close-term";
    }
}
