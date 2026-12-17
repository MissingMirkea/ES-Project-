package ro.foodwise.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.core.context.SecurityContextHolder;
import ro.foodwise.exception.*;
import ro.foodwise.model.*;
import ro.foodwise.repository.*;
import java.util.*;

@Service
public class FoodRescueService {
    private final FoodRescueOfferRepository offers;
    private final ReservationRepository reservations;

    public FoodRescueService(FoodRescueOfferRepository offers, ReservationRepository reservations) {
        this.offers = offers; this.reservations = reservations;
    }

    public List<FoodRescueOffer> available() {
        return offers.findByStatus(RescueStatus.AVAILABLE).stream().filter(FoodRescueOffer::isBookable)
                .sorted(Comparator.comparing(FoodRescueOffer::getPickupStart)).toList();
    }

    public List<FoodRescueOffer> discover(String query, BagCategory category, String city, Double maxPrice, String sort) {
        if (maxPrice != null && (!Double.isFinite(maxPrice) || maxPrice < 0 || maxPrice > 100000))
            throw new IllegalArgumentException("Prețul maxim trebuie să fie între 0 și 100000 lei.");
        String text = query == null ? "" : query.strip().toLowerCase(Locale.ROOT);
        Comparator<FoodRescueOffer> order = switch (sort == null ? "pickup" : sort) {
            case "price" -> Comparator.comparingDouble(FoodRescueOffer::getDiscountedPrice);
            case "savings" -> Comparator.comparingLong(FoodRescueOffer::getDiscountPercent).reversed();
            case "pickup" -> Comparator.comparing(FoodRescueOffer::getPickupStart);
            default -> throw new IllegalArgumentException("Sortare necunoscută.");
        };
        return available().stream()
                .filter(o -> text.isBlank() || (o.getTitle() + " " + o.getStore().getName()).toLowerCase(Locale.ROOT).contains(text))
                .filter(o -> category == null || o.getCategory() == category)
                .filter(o -> city == null || city.isBlank() || o.getStore().getCity().equalsIgnoreCase(city.strip()))
                .filter(o -> maxPrice == null || o.getDiscountedPrice() <= maxPrice)
                .sorted(order.thenComparing(FoodRescueOffer::getId)).toList();
    }

    public FoodRescueOffer one(Long id) {
        return offers.findById(id).orElseThrow(() -> new OfferNotFoundException("Pachetul nu există."));
    }

    public List<Reservation> reservations() {
        return reservations.findAll().stream().sorted(Comparator.comparing(Reservation::getCreatedAt).reversed()).toList();
    }

    private boolean staff() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ROLE_SHOP_MANAGER"));
    }

    public List<Reservation> visibleReservations() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof org.springframework.security.authentication.AnonymousAuthenticationToken)
            return List.of();
        return staff() ? reservations() : reservations.findByEmailIgnoreCaseOrderByCreatedAtDesc(auth.getName());
    }

    public String reservationEmail(String requested) {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_CLIENT")))
            return auth.getName();
        return requested;
    }

    @Transactional public Reservation reserve(Long offerId, String name, String email, int portions) {
        if (name == null || name.isBlank() || name.length() > 120 || email == null || email.length() > 254
                || !email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$") || portions < 1 || portions > 1000)
            throw new InvalidBasketException("Completează corect numele, emailul și numărul de pachete.");
        FoodRescueOffer offer = offers.findForReservation(offerId)
                .orElseThrow(() -> new OfferNotFoundException("Pachetul nu mai există."));
        if (!offer.isBookable() || portions > offer.getPortions())
            throw new InvalidBasketException("Pachetul a expirat sau nu mai are suficiente bucăți disponibile.");
        offer.setPortions(offer.getPortions() - portions);
        if (offer.getPortions() == 0) offer.setStatus(RescueStatus.RESERVED);
        offers.save(offer);
        return reservations.save(new Reservation(offer, name.strip(), email.strip(), portions));
    }

    @Transactional public Reservation cancel(Long id) {
        Reservation reservation = reservations.findForUpdate(id)
                .orElseThrow(() -> new OfferNotFoundException("Rezervare inexistentă."));
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || (!staff() && !reservation.getEmail().equalsIgnoreCase(auth.getName())))
            throw new SecurityException("Poți anula doar rezervările proprii.");
        if (!reservation.isCancellable()) throw new InvalidBasketException("Rezervarea nu mai poate fi anulată.");
        FoodRescueOffer offer = offers.findForReservation(reservation.getOffer().getId()).orElseThrow();
        offer.setPortions(offer.getPortions() + reservation.getPortions());
        offer.setStatus(RescueStatus.AVAILABLE);
        offers.save(offer);
        reservation.setStatus(ReservationStatus.CANCELLED);
        return reservations.save(reservation);
    }

    @Transactional public Reservation collect(Long id, String code) {
        if (!staff()) throw new SecurityException("Doar personalul poate confirma ridicarea.");
        Reservation reservation = reservations.findForUpdate(id)
                .orElseThrow(() -> new OfferNotFoundException("Rezervare inexistentă."));
        if (code == null || !reservation.getPickupCode().equalsIgnoreCase(code.strip()))
            throw new InvalidBasketException("Cod de ridicare incorect.");
        if (!reservation.isCollectable()) throw new InvalidBasketException("Ridicarea se confirmă doar în intervalul afișat, pentru o rezervare activă.");
        reservation.setStatus(ReservationStatus.COLLECTED);
        return reservations.save(reservation);
    }
}