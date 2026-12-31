package dev.kubesandbox.clinic;

import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class BookingPageController {

    private final BookingService service;
    private final String environment;
    private final String commit;

    public BookingPageController(BookingService service,
                                 @Value("${app.environment}") String environment,
                                 @Value("${app.commit}") String commit) {
        this.service = service;
        this.environment = environment;
        this.commit = commit;
    }

    @GetMapping("/")
    public String index(Model model) {
        model.addAttribute("slots", service.upcomingSlots());
        model.addAttribute("environment", environment);
        model.addAttribute("commit", commit);
        return "index";
    }

    @PostMapping("/book")
    public String book(@Valid @ModelAttribute BookingRequest request, BindingResult errors,
                       RedirectAttributes redirect) {
        if (errors.hasErrors()) {
            redirect.addFlashAttribute("error", "Choose a slot and enter your name.");
            return "redirect:/";
        }
        try {
            redirect.addFlashAttribute("reference", service.book(request));
        } catch (BookingException e) {
            redirect.addFlashAttribute("error", e.getReason());
        }
        return "redirect:/";
    }

    @PostMapping("/cancel")
    public String cancel(@RequestParam String reference, RedirectAttributes redirect) {
        try {
            service.cancel(UUID.fromString(reference.trim()));
            redirect.addFlashAttribute("notice", "Your appointment is cancelled.");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", "This is not a valid reference.");
        } catch (BookingException e) {
            redirect.addFlashAttribute("error", e.getReason());
        }
        return "redirect:/";
    }
}
