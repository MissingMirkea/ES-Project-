package ro.foodwise.service;

import org.springframework.stereotype.Service;
import ro.foodwise.exception.InvalidBasketException;
import ro.foodwise.model.Goal;
import ro.foodwise.repository.ProductRepository;
import java.util.ArrayList;

@Service
public class BasketService {
    private final ProductRepository products;
    private final OfferService offers;
    private final BasketStrategy strategy;

    public BasketService(ProductRepository products, OfferService offers, BasketStrategy strategy) {
        this.products = products; this.offers = offers; this.strategy = strategy;
    }

    public BasketSummary calculate(Goal goal, double budget) {
        if (goal == null || !Double.isFinite(budget) || budget < 1 || budget > 100000)
            throw new InvalidBasketException("Alege un obiectiv și un buget între 1 și 100000 lei.");
        var candidates = new ArrayList<BasketLine>();
        double fullPrice = 0;
        for (var product : products.findAll()) {
            var offer = offers.cheapestOrNull(product.getId());
            if (offer == null) continue;
            double grams = strategy.gramsFor(product, goal);
            double subtotal = offer.getPricePerKg() * grams / 1000;
            fullPrice += subtotal;
            candidates.add(new BasketLine(product, offer, grams, subtotal));
        }
        if (candidates.isEmpty()) throw new InvalidBasketException("Nu există oferte valabile pentru coș.");
        double scale = fullPrice > budget ? budget / fullPrice : 1;
        double total = 0, calories = 0, protein = 0, fat = 0, carbs = 0;
        var lines = new ArrayList<BasketLine>();
        for (var line : candidates) {
            double grams = Math.floor(line.grams() * scale);
            if (grams == 0) continue;
            // Round each payable line down to cents so the total never exceeds the budget.
            double subtotal = Math.floor(line.offer().getPricePerKg() * grams / 1000 * 100 + 1e-8) / 100;
            lines.add(new BasketLine(line.product(), line.offer(), grams, subtotal));
            total += subtotal;
            calories += line.product().getCaloriesPer100g() * grams / 100;
            protein += line.product().getProteinPer100g() * grams / 100;
            fat += line.product().getFatPer100g() * grams / 100;
            carbs += line.product().getCarbsPer100g() * grams / 100;
        }
        return new BasketSummary(Math.round(total * 100) / 100.0, Math.round(calories), Math.round(protein),
                Math.round(fat), Math.round(carbs), Math.round(calories / 7 / 2000 * 100),
                Math.round(protein / 7 / 50 * 100), Math.round(fat / 7 / 70 * 100),
                Math.round(carbs / 7 / 260 * 100), lines);
    }
}