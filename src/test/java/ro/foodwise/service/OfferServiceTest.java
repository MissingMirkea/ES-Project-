package ro.foodwise.service;

import org.junit.jupiter.api.Test;
import ro.foodwise.model.*;
import ro.foodwise.repository.*;
import java.time.LocalDate;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OfferServiceTest {
    private final PriceOfferRepository repository = mock(PriceOfferRepository.class);
    private final OfferService service = new OfferService(repository, mock(ProductRepository.class), mock(StoreRepository.class));
    private PriceOffer offer(String name, String store, double price, LocalDate expiry) {
        return new PriceOffer(new Product(name, "Carne", 20, 100, 100, 200), new Store(store, "Timisoara"), price, expiry);
    }
    @Test void searchIsCaseInsensitiveFiltersStoresSortsAndExcludesExpiredOffers() {
        var cheap = offer("Pui", "Lidl", 10, LocalDate.now());
        when(repository.findAll()).thenReturn(List.of(offer("Pui", "Lidl", 1, LocalDate.now().minusDays(1)),
                offer("Pui", "Auchan", 5, LocalDate.now()), offer("Pui", "Lidl", 20, LocalDate.now()), cheap));
        var result = service.hunt(" PUI ", Set.of("lidl"));
        assertEquals(2, result.size()); assertSame(cheap, result.getFirst());
    }
    @Test void cheapestRejectsMissingOffers() {
        assertThrows(ro.foodwise.exception.OfferNotFoundException.class, () -> service.cheapest(List.of()));
    }
    @Test void invalidPricesAreRejectedBeforeDatabaseLookup() {
        for (double price : new double[]{0, -1, Double.NaN, Double.POSITIVE_INFINITY}) {
            assertThrows(IllegalArgumentException.class, () -> service.save(1L, 1L, price));
        }
        verifyNoInteractions(repository);
    }
}