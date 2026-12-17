package ro.foodwise.controller;

import org.springframework.web.bind.annotation.*;
import ro.foodwise.model.Reservation;
import ro.foodwise.service.FoodRescueService;
import java.util.List;

@RestController
@RequestMapping("/api/reservations")
public class ReservationController {
    private final FoodRescueService rescue;
    public ReservationController(FoodRescueService rescue) { this.rescue = rescue; }

    @GetMapping
    public List<Reservation> all() { return rescue.visibleReservations(); }
    @PostMapping("/{id}/cancel") public Reservation cancel(@PathVariable Long id) { return rescue.cancel(id); }
    @PostMapping("/{id}/collect") public Reservation collect(@PathVariable Long id, @RequestParam String code) { return rescue.collect(id, code); }
}
