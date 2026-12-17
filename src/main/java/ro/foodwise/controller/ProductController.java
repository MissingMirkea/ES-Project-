package ro.foodwise.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ro.foodwise.exception.OfferNotFoundException;
import ro.foodwise.model.Product;
import ro.foodwise.repository.ProductRepository;
import ro.foodwise.service.RoleAccessService;
import java.util.List;

@RestController
@RequestMapping("/api/products")
public class ProductController {
    private final ProductRepository repository;
    private final RoleAccessService access;

    public ProductController(ProductRepository repository, RoleAccessService access) {
        this.repository = repository;
        this.access = access;
    }

    @GetMapping public List<Product> all() { return repository.findAll(); }
    @GetMapping("/{id}") public Product one(@PathVariable Long id) {
        return repository.findById(id).orElseThrow(() -> new OfferNotFoundException("Produs inexistent."));
    }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public Product create(@Valid @RequestBody Product product) {
        access.require(access.canManageProducts(access.currentRole()), "Doar ADMIN poate crea produse.");
        if (product.getId() != null) throw new IllegalArgumentException("La creare nu trimite un ID.");
        return repository.save(product);
    }
    @PutMapping("/{id}")
    public Product update(@PathVariable Long id, @Valid @RequestBody Product input) {
        access.require(access.canManageProducts(access.currentRole()), "Doar ADMIN poate modifica produse.");
        Product product = one(id);
        product.setName(input.getName());
        product.setCategory(input.getCategory());
        product.setProteinPer100g(input.getProteinPer100g());
        product.setFatPer100g(input.getFatPer100g());
        product.setCarbsPer100g(input.getCarbsPer100g());
        product.setCaloriesPer100g(input.getCaloriesPer100g());
        product.setRecommendedCutGrams(input.getRecommendedCutGrams());
        product.setRecommendedBulkGrams(input.getRecommendedBulkGrams());
        return repository.save(product);
    }
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        access.require(access.canManageProducts(access.currentRole()), "Doar ADMIN poate șterge produse.");
        repository.delete(one(id));
    }
}