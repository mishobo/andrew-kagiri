package com.school.service.core;

import com.school.config.TenantContext;
import com.school.domain.core.Role;
import com.school.domain.core.School;
import com.school.domain.core.SchoolClass;
import com.school.domain.core.Stream;
import com.school.domain.core.User;
import com.school.domain.staff.Staff;
import com.school.domain.student.Student;
import com.school.repository.core.RoleRepository;
import com.school.repository.core.SchoolClassRepository;
import com.school.repository.core.SchoolRepository;
import com.school.repository.core.StreamRepository;
import com.school.repository.core.UserRepository;
import com.school.repository.staff.StaffRepository;
import com.school.repository.student.StudentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Random;

/**
 * Seeds a demo school so every screen renders with data. Idempotent and
 * incremental: each section is skipped when its data already exists, so new
 * phases can extend the demo data on existing databases. Grows with each phase.
 */
@Component
@ConditionalOnProperty(name = "app.seed-demo", havingValue = "true")
public class DemoDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    public static final String DEMO_SCHOOL_CODE = "350";

    private static final List<String> MALE_NAMES = List.of(
            "Brian", "Kevin", "Dennis", "Collins", "Victor", "Ian", "Joel", "Levy", "Lemuel", "Jeff",
            "Samuel", "Daniel", "Elijah", "Emmanuel", "Festus", "George", "Hillary", "Isaac", "James", "Kelvin");
    private static final List<String> FEMALE_NAMES = List.of(
            "Faith", "Mercy", "Joy", "Trisha", "Megan", "Cynthia", "Diana", "Esther", "Gladys", "Hannah",
            "Irene", "Janet", "Catherine", "Lilian", "Miriam", "Naomi", "Purity", "Ruth", "Sarah", "Tabitha");
    private static final List<String> MIDDLE_NAMES = List.of(
            "Nyawira", "Njeri", "Muriuki", "Waweru", "Ndiangui", "Mutethia", "Mwangi", "Wanjiru", "Kamau",
            "Otieno", "Odhiambo", "Wafula", "Kiptoo", "Cherono", "Wambui", "Nyaguthi", "Gachigi", "Karanja",
            "Onyango", "Mutua");
    private static final List<String> SURNAMES = List.of(
            "Njoroge", "Mumbi", "Kamau", "Muchiri", "Nelima", "Maina", "Ochieng", "Barasa", "Koech",
            "Langat", "Mwende", "Nduta", "Wambui", "Githinji", "Omondi", "Simiyu", "Rotich", "Chebet",
            "Auma", "Makau");

    private final SchoolRepository schoolRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final SchoolClassRepository schoolClassRepository;
    private final StreamRepository streamRepository;
    private final StudentRepository studentRepository;
    private final StaffRepository staffRepository;
    private final OnboardingService onboardingService;
    private final PasswordEncoder passwordEncoder;
    private final com.school.repository.core.TermRepository termRepository;
    private final com.school.repository.academic.SubjectRepository subjectRepository;
    private final com.school.repository.academic.ExamRepository examRepository;
    private final com.school.repository.academic.GradeBandRepository gradeBandRepository;
    private final com.school.repository.academic.MarkRepository markRepository;
    private final com.school.repository.timetable.PeriodRepository periodRepository;
    private final com.school.repository.timetable.LessonCardRepository lessonCardRepository;
    private final com.school.repository.library.BookRepository bookRepository;
    private final com.school.service.library.LibraryService libraryService;
    private final com.school.repository.finance.FeeVoteheadRepository voteheadRepository;
    private final com.school.repository.finance.LedgerAccountRepository ledgerAccountRepository;
    private final com.school.repository.finance.BankAccountRepository bankAccountRepository;
    private final com.school.repository.finance.GovAllocationRepository govAllocationRepository;
    private final com.school.repository.finance.SupplierRepository supplierRepository;
    private final com.school.repository.finance.SupplierInvoiceRepository supplierInvoiceRepository;
    private final com.school.repository.finance.ExpenseRepository expenseRepository;
    private final com.school.service.finance.FeesService feesService;
    private final com.school.service.finance.CollectionService collectionService;
    private final com.school.service.payroll.PayrollService payrollService;
    private final com.school.repository.payroll.StaffPayProfileRepository payProfileRepository;
    private final com.school.repository.payroll.AllowanceTypeRepository allowanceTypeRepository;
    private final com.school.repository.payroll.DeductionTypeRepository deductionTypeRepository;
    private final com.school.repository.payroll.StaffAllowanceRepository staffAllowanceRepository;

    public DemoDataSeeder(SchoolRepository schoolRepository, UserRepository userRepository,
                          RoleRepository roleRepository, SchoolClassRepository schoolClassRepository,
                          StreamRepository streamRepository, StudentRepository studentRepository,
                          StaffRepository staffRepository, OnboardingService onboardingService,
                          PasswordEncoder passwordEncoder,
                          com.school.repository.core.TermRepository termRepository,
                          com.school.repository.academic.SubjectRepository subjectRepository,
                          com.school.repository.academic.ExamRepository examRepository,
                          com.school.repository.academic.GradeBandRepository gradeBandRepository,
                          com.school.repository.academic.MarkRepository markRepository,
                          com.school.repository.timetable.PeriodRepository periodRepository,
                          com.school.repository.timetable.LessonCardRepository lessonCardRepository,
                          com.school.repository.library.BookRepository bookRepository,
                          com.school.service.library.LibraryService libraryService,
                          com.school.repository.finance.FeeVoteheadRepository voteheadRepository,
                          com.school.repository.finance.LedgerAccountRepository ledgerAccountRepository,
                          com.school.repository.finance.BankAccountRepository bankAccountRepository,
                          com.school.repository.finance.GovAllocationRepository govAllocationRepository,
                          com.school.repository.finance.SupplierRepository supplierRepository,
                          com.school.repository.finance.SupplierInvoiceRepository supplierInvoiceRepository,
                          com.school.repository.finance.ExpenseRepository expenseRepository,
                          com.school.service.finance.FeesService feesService,
                          com.school.service.finance.CollectionService collectionService,
                          com.school.service.payroll.PayrollService payrollService,
                          com.school.repository.payroll.StaffPayProfileRepository payProfileRepository,
                          com.school.repository.payroll.AllowanceTypeRepository allowanceTypeRepository,
                          com.school.repository.payroll.DeductionTypeRepository deductionTypeRepository,
                          com.school.repository.payroll.StaffAllowanceRepository staffAllowanceRepository) {
        this.schoolRepository = schoolRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.schoolClassRepository = schoolClassRepository;
        this.streamRepository = streamRepository;
        this.studentRepository = studentRepository;
        this.staffRepository = staffRepository;
        this.onboardingService = onboardingService;
        this.passwordEncoder = passwordEncoder;
        this.termRepository = termRepository;
        this.subjectRepository = subjectRepository;
        this.examRepository = examRepository;
        this.gradeBandRepository = gradeBandRepository;
        this.markRepository = markRepository;
        this.periodRepository = periodRepository;
        this.lessonCardRepository = lessonCardRepository;
        this.bookRepository = bookRepository;
        this.libraryService = libraryService;
        this.voteheadRepository = voteheadRepository;
        this.ledgerAccountRepository = ledgerAccountRepository;
        this.bankAccountRepository = bankAccountRepository;
        this.govAllocationRepository = govAllocationRepository;
        this.supplierRepository = supplierRepository;
        this.supplierInvoiceRepository = supplierInvoiceRepository;
        this.expenseRepository = expenseRepository;
        this.feesService = feesService;
        this.collectionService = collectionService;
        this.payrollService = payrollService;
        this.payProfileRepository = payProfileRepository;
        this.allowanceTypeRepository = allowanceTypeRepository;
        this.deductionTypeRepository = deductionTypeRepository;
        this.staffAllowanceRepository = staffAllowanceRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        School school = schoolRepository.findByCode(DEMO_SCHOOL_CODE).orElseGet(this::createSchool);
        TenantContext.set(school.getId());
        try {
            seedCalendarAndClasses();
            seedStudents();
            seedStaff();
            seedAcademics();
            seedTimetable();
            seedLibrary();
            seedFinance();
            seedPayroll();
        } finally {
            TenantContext.clear();
        }
    }

    private School createSchool() {
        log.info("Seeding demo school (code {})", DEMO_SCHOOL_CODE);
        School school = new School();
        school.setCode(DEMO_SCHOOL_CODE);
        school.setName("Fountain Learning Center Nanyuki Ltd");
        school.setCounty("Laikipia");
        school.setAddress("P.O. Box 1450-10400, Nanyuki");
        school.setPhone("0712345678");
        school.setEmail("info@fountainlearning.ac.ke");
        school.setMotto("Knowledge is Light");
        school = schoolRepository.save(school);

        user(school, Role.SCHOOL_ADMIN, "Hussein Mishobo", "admin@fountain.ac.ke", "0721358375");
        user(school, Role.TEACHER, "Caroline Wanjiru Kamau", "teacher@fountain.ac.ke", "0723697841");
        user(school, Role.ACCOUNTANT, "Peter Otieno Odhiambo", "accountant@fountain.ac.ke", "0728559055");
        user(school, Role.LIBRARIAN, "Grace Njeri Mwangi", "librarian@fountain.ac.ke", "0727570270");
        return school;
    }

    private void seedCalendarAndClasses() {
        if (schoolClassRepository.count() > 0) {
            return;
        }
        onboardingService.createAcademicCalendar(LocalDate.now().getYear());
        int order = 0;
        for (String className : OnboardingService.DEFAULT_CLASSES) {
            SchoolClass schoolClass = new SchoolClass();
            schoolClass.setName(className);
            schoolClass.setLevelOrder(order++);
            schoolClass = schoolClassRepository.save(schoolClass);

            // PP1–Grade 6 run BLUE/YELLOW streams; junior school (7–9) runs a single JS stream
            List<String> streamNames = schoolClass.getLevelOrder() >= 8
                    ? List.of("JS") : List.of("BLUE", "YELLOW");
            for (String streamName : streamNames) {
                Stream stream = new Stream();
                stream.setSchoolClass(schoolClass);
                stream.setName(streamName);
                streamRepository.save(stream);
            }
        }
    }

    private void seedStudents() {
        if (studentRepository.count() > 0) {
            return;
        }
        log.info("Seeding demo students");
        Random random = new Random(2026);
        int admSeq = 101;
        for (SchoolClass schoolClass : schoolClassRepository.findAllByOrderByLevelOrder()) {
            List<Stream> streams = streamRepository.findBySchoolClassIdOrderByName(schoolClass.getId());
            int classSize = 15 + random.nextInt(8);
            for (int i = 0; i < classSize; i++) {
                boolean male = random.nextBoolean();
                Student student = new Student();
                student.setAdmNo("FLC-%06d".formatted(admSeq++));
                student.setName((pick(random, male ? MALE_NAMES : FEMALE_NAMES) + " "
                        + pick(random, MIDDLE_NAMES) + " " + pick(random, SURNAMES)).toUpperCase());
                student.setGender(male ? Student.Gender.MALE : Student.Gender.FEMALE);
                student.setDateOfBirth(LocalDate.now()
                        .minusYears(4 + schoolClass.getLevelOrder())
                        .minusDays(random.nextInt(330)));
                student.setSchoolClass(schoolClass);
                student.setStream(streams.isEmpty() ? null : streams.get(random.nextInt(streams.size())));
                student.setCategory(random.nextInt(10) < 2 ? Student.Category.BOARDING : Student.Category.DAY);
                student.setGuardianName(pick(random, random.nextBoolean() ? FEMALE_NAMES : MALE_NAMES)
                        + " " + pick(random, MIDDLE_NAMES));
                student.setGuardianPhone("07" + (10000000 + random.nextInt(89999999)));
                student.setAdmissionDate(LocalDate.now().minusMonths(random.nextInt(36)));
                studentRepository.save(student);
            }
        }
        log.info("Seeded {} demo students", studentRepository.count());
    }

    private void seedStaff() {
        if (staffRepository.count() > 0) {
            return;
        }
        log.info("Seeding demo staff");
        Random random = new Random(1450);
        record Member(String role, Staff.EmploymentType type, int count) {}
        List<Member> plan = List.of(
                new Member("Director / Principal", Staff.EmploymentType.TEACHING, 1),
                new Member("Deputy Principal / Manager", Staff.EmploymentType.TEACHING, 1),
                new Member("Dean of Studies", Staff.EmploymentType.TEACHING, 1),
                new Member("Teacher", Staff.EmploymentType.TEACHING, 11),
                new Member("Secretary", Staff.EmploymentType.NON_TEACHING, 1),
                new Member("Accountant", Staff.EmploymentType.NON_TEACHING, 1),
                new Member("Librarian", Staff.EmploymentType.NON_TEACHING, 1),
                new Member("Head Cook", Staff.EmploymentType.NON_TEACHING, 1),
                new Member("Cook", Staff.EmploymentType.NON_TEACHING, 2),
                new Member("Driver", Staff.EmploymentType.NON_TEACHING, 2),
                new Member("Watchman", Staff.EmploymentType.NON_TEACHING, 1));
        for (Member member : plan) {
            for (int i = 0; i < member.count(); i++) {
                boolean male = random.nextBoolean();
                Staff staff = new Staff();
                staff.setIdPassport(String.valueOf(20000000 + random.nextInt(19999999)));
                staff.setName(pick(random, male ? MALE_NAMES : FEMALE_NAMES) + " "
                        + pick(random, MIDDLE_NAMES) + " " + pick(random, SURNAMES));
                staff.setGender(male ? Student.Gender.MALE : Student.Gender.FEMALE);
                staff.setStaffRole(member.role());
                staff.setEmploymentType(member.type());
                staff.setPhone("07" + (10000000 + random.nextInt(89999999)));
                staff.setEmail(staff.getName().toLowerCase().replace(" ", ".") + "@fountain.ac.ke");
                if (member.type() == Staff.EmploymentType.TEACHING) {
                    staff.setTscNo(String.valueOf(300000 + random.nextInt(699999)));
                }
                staff.setHireDate(LocalDate.now().minusMonths(6 + random.nextInt(90)));
                staffRepository.save(staff);
            }
        }
        log.info("Seeded {} demo staff", staffRepository.count());
    }

    private void seedAcademics() {
        if (subjectRepository.count() > 0) {
            return;
        }
        log.info("Seeding demo academics");
        List<String> subjectNames = List.of(
                "MATHEMATICS", "ENGLISH", "KISWAHILI", "INTEGRATED SCIENCE", "SOCIAL STUDIES",
                "C.R.E", "CREATIVE ARTS", "AGRICULTURE", "PRE-TECHNICAL STUDIES");
        List<com.school.domain.academic.Subject> subjects = new java.util.ArrayList<>();
        for (String name : subjectNames) {
            com.school.domain.academic.Subject subject = new com.school.domain.academic.Subject();
            subject.setName(name);
            subject.setCode(name.substring(0, Math.min(3, name.length())));
            subjects.add(subjectRepository.save(subject));
        }

        com.school.domain.core.Term currentTerm = termRepository.findFirstByCurrentTrue().orElseThrow();
        com.school.domain.academic.Exam midTerm = exam("MidTerm", currentTerm, 100,
                java.math.BigDecimal.valueOf(40));
        exam("End Term", currentTerm, 100, java.math.BigDecimal.valueOf(60));

        // CBC performance levels
        gradeBand("EE", 80, 100, "Exceeding Expectation");
        gradeBand("ME", 65, 79, "Meeting Expectation");
        gradeBand("AE", 50, 64, "Approaching Expectation");
        gradeBand("BE", 0, 49, "Below Expectation");

        // MidTerm marks for every student in the first five subjects
        Random random = new Random(707);
        for (Student student : studentRepository.findAll()) {
            for (com.school.domain.academic.Subject subject : subjects.subList(0, 5)) {
                com.school.domain.academic.Mark mark = new com.school.domain.academic.Mark();
                mark.setStudent(student);
                mark.setSubject(subject);
                mark.setExam(midTerm);
                mark.setScore(java.math.BigDecimal.valueOf(25 + random.nextInt(74)));
                markRepository.save(mark);
            }
        }
        log.info("Seeded {} subjects, 2 exams and MidTerm marks", subjects.size());
    }

    private com.school.domain.academic.Exam exam(String name, com.school.domain.core.Term term,
                                                 int outOf, java.math.BigDecimal percentage) {
        com.school.domain.academic.Exam exam = new com.school.domain.academic.Exam();
        exam.setName(name);
        exam.setTerm(term);
        exam.setOutOf(outOf);
        exam.setPercentage(percentage);
        return examRepository.save(exam);
    }

    private void gradeBand(String grade, int min, int max, String remark) {
        com.school.domain.academic.GradeBand band = new com.school.domain.academic.GradeBand();
        band.setGrade(grade);
        band.setMinScore(min);
        band.setMaxScore(max);
        band.setRemark(remark);
        gradeBandRepository.save(band);
    }

    private void seedTimetable() {
        if (periodRepository.count() > 0) {
            return;
        }
        log.info("Seeding demo timetable setup");
        // 8-period KICD-style day with two breaks and lunch
        record Slot(String label, int startHour, int startMin, int minutes,
                    com.school.domain.timetable.Period.Type type) {}
        List<Slot> daySlots = List.of(
                new Slot("Period 1", 8, 20, 35, com.school.domain.timetable.Period.Type.LESSON),
                new Slot("Period 2", 8, 55, 35, com.school.domain.timetable.Period.Type.LESSON),
                new Slot("Break", 9, 30, 20, com.school.domain.timetable.Period.Type.BREAK),
                new Slot("Period 3", 9, 50, 35, com.school.domain.timetable.Period.Type.LESSON),
                new Slot("Period 4", 10, 25, 35, com.school.domain.timetable.Period.Type.LESSON),
                new Slot("Break", 11, 0, 30, com.school.domain.timetable.Period.Type.BREAK),
                new Slot("Period 5", 11, 30, 35, com.school.domain.timetable.Period.Type.LESSON),
                new Slot("Period 6", 12, 5, 35, com.school.domain.timetable.Period.Type.LESSON),
                new Slot("Lunch", 12, 40, 60, com.school.domain.timetable.Period.Type.LUNCH),
                new Slot("Period 7", 13, 40, 40, com.school.domain.timetable.Period.Type.LESSON),
                new Slot("Period 8", 14, 20, 40, com.school.domain.timetable.Period.Type.LESSON));
        int position = 0;
        for (Slot slot : daySlots) {
            com.school.domain.timetable.Period period = new com.school.domain.timetable.Period();
            period.setLabel(slot.label());
            period.setStartTime(java.time.LocalTime.of(slot.startHour(), slot.startMin()));
            period.setEndTime(java.time.LocalTime.of(slot.startHour(), slot.startMin()).plusMinutes(slot.minutes()));
            period.setType(slot.type());
            period.setPosition(position++);
            periodRepository.save(period);
        }

        // Lesson cards: 5 subjects per class group, teachers round-robin by load
        com.school.domain.core.Term currentTerm = termRepository.findFirstByCurrentTrue().orElseThrow();
        List<Staff> teachers = staffRepository.findByStatusOrderByName(Staff.Status.ACTIVE).stream()
                .filter(s -> s.getEmploymentType() == Staff.EmploymentType.TEACHING)
                .toList();
        List<com.school.domain.academic.Subject> subjects = subjectRepository.findAllByOrderByName();
        java.util.Map<Long, Integer> teacherLoad = new java.util.HashMap<>();
        Random random = new Random(88);
        int cardCount = 0;
        for (SchoolClass schoolClass : schoolClassRepository.findAllByOrderByLevelOrder()) {
            for (Stream stream : streamRepository.findBySchoolClassIdOrderByName(schoolClass.getId())) {
                for (com.school.domain.academic.Subject subject : subjects.subList(0, 5)) {
                    Staff teacher = teachers.stream()
                            .min(java.util.Comparator.comparingInt(t ->
                                    teacherLoad.getOrDefault(t.getId(), 0) + random.nextInt(3)))
                            .orElseThrow();
                    com.school.domain.timetable.LessonCard card = new com.school.domain.timetable.LessonCard();
                    card.setTeacher(teacher);
                    card.setSubject(subject);
                    card.setSchoolClass(schoolClass);
                    card.setStream(stream);
                    card.setTerm(currentTerm);
                    card.setPeriodsPerWeek(4);
                    card.setAllowDouble(subject.getName().contains("SCIENCE"));
                    lessonCardRepository.save(card);
                    teacherLoad.merge(teacher.getId(), 4, Integer::sum);
                    cardCount++;
                }
            }
        }
        log.info("Seeded {} periods and {} lesson cards", daySlots.size(), cardCount);
    }

    private void seedLibrary() {
        if (bookRepository.count() > 0) {
            return;
        }
        log.info("Seeding demo library");
        record Title(String title, String author, com.school.domain.library.Book.Category category,
                     String level, int price, int copies) {}
        List<Title> titles = List.of(
                new Title("Tusome English Activities Grade 3", "KICD", com.school.domain.library.Book.Category.TEXTBOOK, "Grade 3", 450, 20),
                new Title("Kiswahili Dadisi Gredi 4", "KICD", com.school.domain.library.Book.Category.TEXTBOOK, "Grade 4", 480, 18),
                new Title("Primary Mathematics Grade 5", "KLB", com.school.domain.library.Book.Category.TEXTBOOK, "Grade 5", 520, 22),
                new Title("Integrated Science Grade 7", "KLB", com.school.domain.library.Book.Category.TEXTBOOK, "Grade 7", 600, 15),
                new Title("Social Studies Grade 6", "Oxford", com.school.domain.library.Book.Category.TEXTBOOK, "Grade 6", 550, 16),
                new Title("The River and the Source", "Margaret Ogola", com.school.domain.library.Book.Category.STORYBOOK, "Grade 8", 650, 10),
                new Title("Moses Series: Moses in Trouble", "Barbara Kimenye", com.school.domain.library.Book.Category.STORYBOOK, "Grade 5", 350, 8),
                new Title("Hadithi za Abunuwasi", "Anon", com.school.domain.library.Book.Category.STORYBOOK, "Grade 4", 300, 12),
                new Title("Kamusi ya Kiswahili Sanifu", "TUKI", com.school.domain.library.Book.Category.REFERENCE, null, 1200, 5),
                new Title("Oxford Advanced Learner's Dictionary", "Oxford", com.school.domain.library.Book.Category.REFERENCE, null, 2500, 4),
                new Title("KCPE Revision Mathematics", "Spotlight", com.school.domain.library.Book.Category.REVISION, "Grade 6", 400, 14),
                new Title("Grade 9 Pre-Technical Studies Revision", "Mentor", com.school.domain.library.Book.Category.REVISION, "Grade 9", 420, 10));
        for (Title t : titles) {
            libraryService.addBook(t.title(), t.author(), null, t.category(), t.level(),
                    java.math.BigDecimal.valueOf(t.price()), t.copies());
        }
        // Circulation: 15 active issues (3 overdue), 5 returned
        Random random = new Random(55);
        List<Student> students = studentRepository.findAll();
        List<com.school.domain.library.Book> books = bookRepository.findAll();
        for (int i = 0; i < 20; i++) {
            Student student = students.get(random.nextInt(students.size()));
            com.school.domain.library.Book book = books.get(random.nextInt(books.size()));
            try {
                com.school.domain.library.BookIssue issue = libraryService.issue(book.getId(), student.getId());
                if (i < 3) {
                    // overdue: backdate
                    issue.setIssuedDate(java.time.LocalDate.now().minusDays(30));
                    issue.setDueDate(java.time.LocalDate.now().minusDays(16));
                } else if (i < 8) {
                    issue.setIssuedDate(java.time.LocalDate.now().minusDays(5 + random.nextInt(5)));
                }
                if (i >= 15) {
                    libraryService.returnBook(issue.getId(), false);
                }
            } catch (IllegalStateException ignored) {
                // no copies left — fine for seed data
            }
        }
        log.info("Seeded {} library titles with circulation", titles.size());
    }

    private void seedFinance() {
        if (voteheadRepository.count() > 0) {
            return;
        }
        log.info("Seeding demo finance");
        // Voteheads mirroring the reference school
        record Vote(String name, int priority, com.school.domain.finance.FeeVotehead.AppliesTo applies) {}
        List<Vote> votes = List.of(
                new Vote("ADMISSION FEE", 1, com.school.domain.finance.FeeVotehead.AppliesTo.ALL),
                new Vote("TUITION FEES", 2, com.school.domain.finance.FeeVotehead.AppliesTo.ALL),
                new Vote("TRANSPORT", 3, com.school.domain.finance.FeeVotehead.AppliesTo.DAY),
                new Vote("BOARDING FEES", 3, com.school.domain.finance.FeeVotehead.AppliesTo.BOARDING),
                new Vote("BOOK FUND", 4, com.school.domain.finance.FeeVotehead.AppliesTo.ALL),
                new Vote("STATIONERY FUND- ANNUAL", 5, com.school.domain.finance.FeeVotehead.AppliesTo.ALL),
                new Vote("LEARNING ACTIVITIES- ANNUAL", 6, com.school.domain.finance.FeeVotehead.AppliesTo.ALL),
                new Vote("LUNCH PROGRAMME", 7, com.school.domain.finance.FeeVotehead.AppliesTo.DAY));
        java.util.Map<String, com.school.domain.finance.FeeVotehead> byName = new java.util.HashMap<>();
        for (Vote vote : votes) {
            com.school.domain.finance.FeeVotehead votehead = new com.school.domain.finance.FeeVotehead();
            votehead.setName(vote.name());
            votehead.setPriority(vote.priority());
            votehead.setAppliesTo(vote.applies());
            byName.put(vote.name(), voteheadRepository.save(votehead));
        }

        // Chart of accounts (minimal Kenyan school set)
        record Ledger(String code, String name, com.school.domain.finance.LedgerAccount.Type type) {}
        for (Ledger l : List.of(
                new Ledger("4000", "School Fees Income", com.school.domain.finance.LedgerAccount.Type.INCOME),
                new Ledger("4100", "Government Capitation", com.school.domain.finance.LedgerAccount.Type.INCOME),
                new Ledger("4200", "Rental & Other Income", com.school.domain.finance.LedgerAccount.Type.INCOME),
                new Ledger("5000", "Salaries & Wages", com.school.domain.finance.LedgerAccount.Type.EXPENSE),
                new Ledger("5100", "Utilities", com.school.domain.finance.LedgerAccount.Type.EXPENSE),
                new Ledger("5200", "Food & Catering", com.school.domain.finance.LedgerAccount.Type.EXPENSE),
                new Ledger("5300", "Transport & Fuel", com.school.domain.finance.LedgerAccount.Type.EXPENSE),
                new Ledger("5400", "Repairs & Maintenance", com.school.domain.finance.LedgerAccount.Type.EXPENSE),
                new Ledger("1000", "Cash & Bank", com.school.domain.finance.LedgerAccount.Type.ASSET))) {
            com.school.domain.finance.LedgerAccount account = new com.school.domain.finance.LedgerAccount();
            account.setCode(l.code());
            account.setName(l.name());
            account.setType(l.type());
            ledgerAccountRepository.save(account);
        }

        com.school.domain.finance.BankAccount bank = new com.school.domain.finance.BankAccount();
        bank.setName("School Fees Collection");
        bank.setBank("Equity Bank");
        bank.setAccountNo("0250198765432");
        bank.setBranch("Nanyuki");
        bankAccountRepository.save(bank);

        // Fee structure for the current term, invoiced for all classes
        com.school.domain.core.Term term = termRepository.findFirstByCurrentTrue().orElseThrow();
        for (SchoolClass schoolClass : schoolClassRepository.findAllByOrderByLevelOrder()) {
            int level = schoolClass.getLevelOrder();
            feesService.setFee(schoolClass.getId(), term.getId(), byName.get("TUITION FEES").getId(),
                    java.math.BigDecimal.valueOf(6500 + level * 500L));
            feesService.setFee(schoolClass.getId(), term.getId(), byName.get("TRANSPORT").getId(),
                    java.math.BigDecimal.valueOf(3000));
            feesService.setFee(schoolClass.getId(), term.getId(), byName.get("BOOK FUND").getId(),
                    java.math.BigDecimal.valueOf(1200));
            feesService.setFee(schoolClass.getId(), term.getId(), byName.get("STATIONERY FUND- ANNUAL").getId(),
                    java.math.BigDecimal.valueOf(800));
            feesService.setFee(schoolClass.getId(), term.getId(), byName.get("LUNCH PROGRAMME").getId(),
                    java.math.BigDecimal.valueOf(2500));
            feesService.generateInvoices(schoolClass.getId(), term.getId());
        }

        // Payments: ~70% of students pay 40–100% of their bill
        Random random = new Random(4040);
        for (Student student : studentRepository.findAll()) {
            if (student.getStatus() != Student.Status.ACTIVE || random.nextInt(10) >= 7) {
                continue;
            }
            java.math.BigDecimal balance = feesService.balance(student.getId(), term.getId());
            if (balance.signum() <= 0) {
                continue;
            }
            double fraction = 0.4 + random.nextDouble() * 0.6;
            java.math.BigDecimal amount = balance.multiply(java.math.BigDecimal.valueOf(fraction))
                    .setScale(0, java.math.RoundingMode.DOWN);
            com.school.domain.finance.FeePayment.Mode mode = switch (random.nextInt(3)) {
                case 0 -> com.school.domain.finance.FeePayment.Mode.CASH;
                case 1 -> com.school.domain.finance.FeePayment.Mode.MPESA;
                default -> com.school.domain.finance.FeePayment.Mode.BANK;
            };
            collectionService.collect(student.getId(), term.getId(), amount,
                    java.time.LocalDate.now().minusDays(random.nextInt(45)), mode,
                    mode == com.school.domain.finance.FeePayment.Mode.MPESA
                            ? "S" + (10000000 + random.nextInt(89999999)) : null,
                    null);
        }

        // Capitation, income, expenses, suppliers
        com.school.domain.finance.GovAllocation allocation = new com.school.domain.finance.GovAllocation();
        allocation.setTerm(term);
        allocation.setAmount(java.math.BigDecimal.valueOf(295000));
        allocation.setStudentsCount(210);
        allocation.setRemarks("FPE capitation tranche 1");
        govAllocationRepository.save(allocation);

        com.school.domain.finance.Supplier supplier = new com.school.domain.finance.Supplier();
        supplier.setName("Text Book Centre Ltd");
        supplier.setPhone("0722000111");
        supplier.setKraPin("P051234567A");
        supplier = supplierRepository.save(supplier);
        com.school.domain.finance.SupplierInvoice supplierInvoice = new com.school.domain.finance.SupplierInvoice();
        supplierInvoice.setSupplier(supplier);
        supplierInvoice.setInvoiceNo("TBC-8891");
        supplierInvoice.setAmount(java.math.BigDecimal.valueOf(86500));
        supplierInvoice.setDescription("Grade 7-9 course books");
        supplierInvoiceRepository.save(supplierInvoice);

        var utilityLedger = ledgerAccountRepository.findAllByOrderByCode().stream()
                .filter(l -> l.getCode().equals("5100")).findFirst().orElse(null);
        for (int i = 0; i < 6; i++) {
            com.school.domain.finance.Expense expense = new com.school.domain.finance.Expense();
            expense.setVoucherNo(collectionService.nextVoucherNo());
            expense.setPayee(List.of("Kenya Power", "Nanyuki Water Co", "Naivas Wholesale",
                    "Shell Nanyuki", "Jua Kali Repairs", "Safaricom PLC").get(i));
            expense.setLedgerAccount(utilityLedger);
            expense.setAmount(java.math.BigDecimal.valueOf(4500 + random.nextInt(30000)));
            expense.setDate(java.time.LocalDate.now().minusDays(random.nextInt(60)));
            expenseRepository.save(expense);
        }
        log.info("Seeded finance: voteheads, structures, invoices and payments");
    }

    private void seedPayroll() {
        if (payProfileRepository.count() > 0) {
            return;
        }
        log.info("Seeding demo payroll");
        payrollService.resetPayeBandsToDefault();
        var settings = payrollService.settings();
        settings.setKraPin("P051445566K");
        settings.setNssfEmployerNo("EMP-88221");
        settings.setShifEmployerNo("SHF-40876");
        settings.setAddress("P.O. Box 1450-10400, Nanyuki");

        com.school.domain.payroll.PayTypes.AllowanceType house = new com.school.domain.payroll.PayTypes.AllowanceType();
        house.setName("House Allowance");
        house.setTaxable(true);
        house = allowanceTypeRepository.save(house);
        com.school.domain.payroll.PayTypes.AllowanceType commuter = new com.school.domain.payroll.PayTypes.AllowanceType();
        commuter.setName("Commuter Allowance");
        commuter.setTaxable(true);
        commuter = allowanceTypeRepository.save(commuter);
        com.school.domain.payroll.PayTypes.DeductionType sacco = new com.school.domain.payroll.PayTypes.DeductionType();
        sacco.setName("SACCO Loan");
        sacco = deductionTypeRepository.save(sacco);

        Random random = new Random(9090);
        List<String> banks = List.of("Equity Bank", "KCB", "Co-operative Bank", "Absa Kenya");
        for (Staff staff : staffRepository.findByStatusOrderByName(Staff.Status.ACTIVE)) {
            com.school.domain.payroll.StaffPayProfile profile = new com.school.domain.payroll.StaffPayProfile();
            profile.setStaff(staff);
            int base = switch (staff.getStaffRole()) {
                case "Director / Principal" -> 85000;
                case "Deputy Principal / Manager" -> 65000;
                case "Dean of Studies" -> 55000;
                case "Teacher" -> 32000 + random.nextInt(15000);
                case "Accountant", "Secretary", "Librarian" -> 28000 + random.nextInt(8000);
                default -> 16000 + random.nextInt(6000);
            };
            profile.setBasicSalary(java.math.BigDecimal.valueOf(base));
            profile.setKraPin("A" + (100000000 + random.nextInt(899999999)) + "Z");
            profile.setNssfNo(String.valueOf(200000000 + random.nextInt(99999999)));
            profile.setShifNo(String.valueOf(300000000 + random.nextInt(99999999)));
            profile.setBankName(banks.get(random.nextInt(banks.size())));
            profile.setBankAccount(String.valueOf(1000000000L + random.nextInt(999999999)));
            payProfileRepository.save(profile);

            if (staff.getEmploymentType() == Staff.EmploymentType.TEACHING) {
                com.school.domain.payroll.PayTypes.StaffAllowance allowance =
                        new com.school.domain.payroll.PayTypes.StaffAllowance();
                allowance.setStaff(staff);
                allowance.setType(house);
                allowance.setAmount(java.math.BigDecimal.valueOf(5000 + random.nextInt(5000)));
                staffAllowanceRepository.save(allowance);
            }
        }
        log.info("Seeded payroll settings and pay profiles");
    }

    private String pick(Random random, List<String> options) {
        return options.get(random.nextInt(options.size()));
    }

    private void user(School school, String roleName, String name, String email, String phone) {
        Role role = roleRepository.findByName(roleName).orElseThrow();
        User user = new User();
        user.setSchool(school);
        user.setRole(role);
        user.setName(name);
        user.setEmail(email);
        user.setPhone(phone);
        user.setPasswordHash(passwordEncoder.encode("admin123"));
        userRepository.save(user);
    }
}
