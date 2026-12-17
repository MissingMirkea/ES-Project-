package ro.foodwise.repository;
import org.springframework.data.jpa.repository.JpaRepository;
import ro.foodwise.model.Reservation;
public interface ReservationRepository extends JpaRepository<Reservation,Long> {
    java.util.List<Reservation> findByEmailIgnoreCaseOrderByCreatedAtDesc(String email);
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select r from Reservation r where r.id = :id")
    java.util.Optional<Reservation> findForUpdate(@org.springframework.data.repository.query.Param("id") Long id);
}
