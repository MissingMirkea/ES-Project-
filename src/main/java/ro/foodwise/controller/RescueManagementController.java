package ro.foodwise.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ro.foodwise.model.FoodRescueOffer;
import ro.foodwise.service.RescueManagementService;

@RestController
public class RescueManagementController {
    private final RescueManagementService service;
    public RescueManagementController(RescueManagementService service) { this.service = service; }
    @PostMapping("/api/rescue/offers") @ResponseStatus(HttpStatus.CREATED)
    public FoodRescueOffer create(@Valid @RequestBody CreateRescueOfferRequest request) { return service.create(request); }
}