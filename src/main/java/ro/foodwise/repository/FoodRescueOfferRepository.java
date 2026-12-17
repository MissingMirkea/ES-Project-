package ro.foodwise.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import ro.foodwise.model.*;
import java.util.List;
public interface FoodRescueOfferRepository extends JpaRepository<FoodRescueOffer,Long> {
    List<FoodRescueOffer> findByStatus(RescueStatus status);
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select o from FoodRescueOffer o where o.id = :id")
    java.util.Optional<FoodRescueOffer> findForReservation(@org.springframework.data.repository.query.Param("id") Long id);
}
