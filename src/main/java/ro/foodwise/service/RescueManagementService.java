package ro.foodwise.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ro.foodwise.controller.CreateRescueOfferRequest;
import ro.foodwise.exception.OfferNotFoundException;
import ro.foodwise.model.FoodRescueOffer;
import ro.foodwise.repository.*;
import java.time.LocalDateTime;

@Service
public class RescueManagementService {
    private final FoodRescueOfferRepository offers;
    private final StoreRepository stores;
    private final ProductRepository products;
    private final RoleAccessService access;

    public RescueManagementService(FoodRescueOfferRepository offers, StoreRepository stores,
                                   ProductRepository products, RoleAccessService access) {
        this.offers = offers; this.stores = stores; this.products = products; this.access = access;
    }

    @Transactional public FoodRescueOffer create(CreateRescueOfferRequest request) {
        access.require(access.canManageOffers(access.currentRole()), "Doar personalul poate publica pachete.");
        if (request.discountedPrice() >= request.originalPrice())
            throw new IllegalArgumentException("Prețul redus trebuie să fie mai mic decât valoarea originală.");
        if (!request.pickupEnd().isAfter(request.pickupStart()) || !request.pickupEnd().isAfter(LocalDateTime.now()))
            throw new IllegalArgumentException("Alege un interval de ridicare valid, care nu a expirat.");
        var store = stores.findById(request.storeId()).orElseThrow(() -> new OfferNotFoundException("Magazin inexistent."));
        var product = products.findById(request.productId()).orElseThrow(() -> new OfferNotFoundException("Produs inexistent."));
        var offer = new FoodRescueOffer(request.title().strip(), store, product, request.portions(),
                request.discountedPrice(), request.originalPrice(), request.pickupStart(), request.pickupEnd());
        offer.setCategory(request.category());
        offer.setDescription(request.description().strip());
        offer.setPickupInstructions(request.pickupInstructions().strip());
        return offers.save(offer);
    }
}