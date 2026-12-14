package com.bpcalculator;

import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.UUID;

@Controller
public class BloodPressureController {
    @GetMapping("/")
    public String index(Model model) {
        model.addAttribute("bloodPressure", new BloodPressure(100, 60));
        model.addAttribute("title", "BP Category Calculator CA1 December");
        return "index";
    }

    @PostMapping("/")
    public String calculate(@Valid BloodPressure bloodPressure,
                            BindingResult bindingResult,
                            @RequestParam(name = "historyEntryId", required = false) String historyEntryId,
                            Model model) {
        model.addAttribute("title", "BP Category Calculator CA1 December");
        model.addAttribute("bloodPressure", bloodPressure);

        if (!bindingResult.hasErrors() && bloodPressure.getCategory() != null) {
            model.addAttribute("historyEntryId",
                    historyEntryId == null || historyEntryId.isBlank()
                            ? UUID.randomUUID().toString()
                            : historyEntryId);
        }

        return "index";
    }

    @GetMapping("/Privacy")
    public String privacy(Model model) {
        model.addAttribute("title", "Privacy Policy");
        return "privacy";
    }

    @GetMapping("/Error")
    public String error(Model model) {
        model.addAttribute("title", "Error");
        return "error";
    }
}
