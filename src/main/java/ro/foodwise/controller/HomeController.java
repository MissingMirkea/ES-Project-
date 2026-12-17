package ro.foodwise.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.security.web.csrf.CsrfToken;
import ro.foodwise.model.*;
import ro.foodwise.service.*;
import java.io.IOException;
import java.security.Principal;
import java.util.Set;

@Controller
public class HomeController {
    private final OfferService offers;
    private final FileDataService files;
    private final BasketService baskets;
    private final FoodRescueService rescue;
    private final RoleAccessService access;

    public HomeController(OfferService offers, FileDataService files, BasketService baskets,
                          FoodRescueService rescue, RoleAccessService access) {
        this.offers=offers; this.files=files; this.baskets=baskets; this.rescue=rescue; this.access=access;
    }

    private void account(Model model, Principal principal, CsrfToken csrf) {
        // Create the CSRF session before rendering can commit the response.
        csrf.getToken();
        model.addAttribute("account", principal == null ? null : principal.getName());
        model.addAttribute("canManage", access.canManageOffers(access.currentRole()));
    }

    @GetMapping("/")
    public String home(@RequestParam(required=false) String query, @RequestParam(required=false) BagCategory category,
                       @RequestParam(required=false) String city, @RequestParam(required=false) Double maxPrice,
                       @RequestParam(defaultValue="pickup") String sort, Model model, Principal principal, CsrfToken csrf) {
        account(model, principal, csrf);
        var available = rescue.available();
        model.addAttribute("rescueOffers", rescue.discover(query, category, city, maxPrice, sort));
        model.addAttribute("categories", BagCategory.values());
        model.addAttribute("cities", available.stream().map(o -> o.getStore().getCity()).distinct().sorted().toList());
        model.addAttribute("searchQuery", query == null ? "" : query);
        model.addAttribute("category", category);
        model.addAttribute("city", city);
        model.addAttribute("maxPrice", maxPrice);
        model.addAttribute("sort", sort);
        model.addAttribute("availableCount", available.size());
        return "index";
    }

    @GetMapping("/compare")
    public String compare(@RequestParam(required=false) String query, @RequestParam(required=false) Set<String> store,
                          Model model, Principal principal, CsrfToken csrf) {
        account(model, principal, csrf);
        model.addAttribute("offers", offers.hunt(query, store));
        model.addAttribute("searchQuery", query == null ? "" : query);
        model.addAttribute("selectedStores", store);
        return "compare";
    }

    @GetMapping("/planner")
    public String planner(Model model, Principal principal, CsrfToken csrf) {
        account(model, principal, csrf);
        try { model.addAttribute("savedPreferences", files.readPreferences()); }
        catch (IOException | NumberFormatException e) { model.addAttribute("preferencesMessage", "Alege preferințele pentru coș."); }
        return "planner";
    }

    @GetMapping({"/bags/{id}", "/checkout/{id}"})
    public String bag(@PathVariable Long id, Model model, Principal principal, CsrfToken csrf) {
        account(model, principal, csrf);
        model.addAttribute("bag", rescue.one(id));
        return "bag";
    }

    @GetMapping("/reservations")
    public String reservations(Model model, Principal principal, CsrfToken csrf) {
        account(model, principal, csrf);
        var list = rescue.visibleReservations();
        model.addAttribute("reservations", list);
        model.addAttribute("activeCount", list.stream().filter(Reservation::isCancellable).count());
        model.addAttribute("collectedCount", list.stream().filter(r -> r.getStatus() == ReservationStatus.COLLECTED).mapToInt(Reservation::getPortions).sum());
        model.addAttribute("savings", list.stream().filter(r -> r.getStatus() == ReservationStatus.COLLECTED).mapToDouble(Reservation::getSavings).sum());
        return "reservations";
    }

    @GetMapping("/login")
    public String login(Model model, Principal principal, CsrfToken csrf) {
        account(model, principal, csrf);
        return "login";
    }

    @PostMapping("/basket")
    public String basket(@RequestParam Goal goal, @RequestParam double budget, RedirectAttributes redirect) {
        try {
            var summary = baskets.calculate(goal, budget);
            redirect.addFlashAttribute("summary", summary);
            redirect.addFlashAttribute("selectedGoal", goal);
            redirect.addFlashAttribute("budget", budget);
            redirect.addFlashAttribute("message", "Coșul pentru " + goal.name().toLowerCase() + " a fost generat.");
            try { files.writePreferences(goal.name(), budget); }
            catch (IOException e) { redirect.addFlashAttribute("fileError", "Preferințele nu au putut fi salvate."); }
        } catch (ro.foodwise.exception.InvalidBasketException e) {
            redirect.addFlashAttribute("basketError", e.getMessage());
        }
        return "redirect:/planner#basket";
    }

    @PostMapping("/reserve")
    public String reserve(@RequestParam Long offerId, @RequestParam String customerName, @RequestParam String email,
                          @RequestParam int portions, RedirectAttributes redirect) {
        try {
            var reservation = rescue.reserve(offerId, customerName, rescue.reservationEmail(email), portions);
            redirect.addFlashAttribute("rescueMessage", "Pachetul este rezervat! Prezintă codul " + reservation.getPickupCode() + " la ridicare.");
            return "redirect:/reservations";
        } catch (ro.foodwise.exception.InvalidBasketException | ro.foodwise.exception.OfferNotFoundException e) {
            redirect.addFlashAttribute("rescueError", e.getMessage());
            return "redirect:/bags/" + offerId;
        }
    }

    @PostMapping("/reservations/{id}/cancel")
    public String cancel(@PathVariable Long id, RedirectAttributes redirect) {
        try { rescue.cancel(id); redirect.addFlashAttribute("rescueMessage", "Rezervarea a fost anulată. Pachetele sunt din nou disponibile."); }
        catch (ro.foodwise.exception.InvalidBasketException | ro.foodwise.exception.OfferNotFoundException | SecurityException e) {
            redirect.addFlashAttribute("rescueError", e.getMessage());
        }
        return "redirect:/reservations";
    }

    @PostMapping("/reservations/{id}/collect")
    public String collect(@PathVariable Long id, @RequestParam String code, RedirectAttributes redirect) {
        try { rescue.collect(id, code); redirect.addFlashAttribute("rescueMessage", "Ridicare confirmată. Mulțumim că ai salvat un pachet!"); }
        catch (ro.foodwise.exception.InvalidBasketException | ro.foodwise.exception.OfferNotFoundException | SecurityException e) {
            redirect.addFlashAttribute("rescueError", e.getMessage());
        }
        return "redirect:/reservations";
    }

    @GetMapping("/manage")
    public String manage(Model model) {
        model.addAttribute("canManageProducts", access.canManageProducts(access.currentRole()));
        return "manage";
    }
}