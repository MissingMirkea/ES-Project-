package ro.foodwise.controller;

import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;
import ro.foodwise.model.*;
import ro.foodwise.repository.StoreRepository;
import ro.foodwise.service.*;
import java.util.*;

@RestController
@RequestMapping("/api")
public class CatalogController {
    private final StoreRepository stores;
    private final BasketService baskets;
    public CatalogController(StoreRepository stores, BasketService baskets) {
        this.stores = stores; this.baskets = baskets;
    }
    @GetMapping("/stores") public List<Store> stores() { return stores.findAll(); }
    @GetMapping("/basket") public BasketSummary basket(@RequestParam Goal goal, @RequestParam double budget) {
        return baskets.calculate(goal, budget);
    }
    @GetMapping("/session") public Map<String,Object> session(Authentication auth, CsrfToken csrf) {
        return Map.of("username", auth.getName(), "roles", auth.getAuthorities(),
                "csrfToken", csrf.getToken(), "csrfHeader", csrf.getHeaderName());
    }
}