package com.school.web;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Placeholder target for sidebar links whose modules are not yet built, so the
 * full navigation renders without dead links. Removed as phases land.
 */
@Controller
public class ComingSoonController {

    @GetMapping("/coming-soon")
    public String comingSoon(@RequestParam(defaultValue = "This module") String module, Model model) {
        model.addAttribute("module", module);
        return "coming-soon";
    }
}
