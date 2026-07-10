package com.school.web;

import com.school.repository.core.SchoolClassRepository;
import com.school.repository.core.StreamRepository;
import com.school.repository.core.TermRepository;
import com.school.repository.core.UserRepository;
import com.school.security.AppUserDetails;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DashboardController {

    private final SchoolClassRepository schoolClassRepository;
    private final StreamRepository streamRepository;
    private final TermRepository termRepository;
    private final UserRepository userRepository;

    public DashboardController(SchoolClassRepository schoolClassRepository, StreamRepository streamRepository,
                               TermRepository termRepository, UserRepository userRepository) {
        this.schoolClassRepository = schoolClassRepository;
        this.streamRepository = streamRepository;
        this.termRepository = termRepository;
        this.userRepository = userRepository;
    }

    @GetMapping({"/", "/dashboard"})
    public String dashboard(@AuthenticationPrincipal AppUserDetails user, Model model) {
        model.addAttribute("classCount", schoolClassRepository.count());
        model.addAttribute("streamCount", streamRepository.count());
        model.addAttribute("userCount", userRepository.countBySchoolId(user.getSchoolId()));
        model.addAttribute("currentTerm", termRepository.findFirstByCurrentTrue().orElse(null));
        return "dashboard/index";
    }
}
