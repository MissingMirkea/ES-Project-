package ro.foodwise.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.time.LocalDateTime;

@Entity
public class Reservation {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional=false) private FoodRescueOffer offer;
    @NotBlank private String customerName;
    @Email @NotBlank private String email;
    @Positive private int portions;
    private LocalDateTime createdAt=LocalDateTime.now();
    @Enumerated(EnumType.STRING) private ReservationStatus status = ReservationStatus.RESERVED;
    private String pickupCode = java.util.UUID.randomUUID().toString().substring(0, 8).toUpperCase(java.util.Locale.ROOT);
    private Double unitPrice;
    private Double originalUnitPrice;
    protected Reservation() {}
    public Reservation(FoodRescueOffer offer,String customerName,String email,int portions){this.offer=offer;this.customerName=customerName;this.email=email;this.portions=portions;unitPrice=offer.getDiscountedPrice();originalUnitPrice=offer.getOriginalPrice();}
    public Long getId(){return id;} public FoodRescueOffer getOffer(){return offer;} public String getCustomerName(){return customerName;} public String getEmail(){return email;} public int getPortions(){return portions;} public LocalDateTime getCreatedAt(){return createdAt;}
    public ReservationStatus getStatus() { return status == null ? ReservationStatus.RESERVED : status; }
    public void setStatus(ReservationStatus value) { status = value; }
    public String getPickupCode() { return pickupCode == null ? "FW-" + id : pickupCode; }
    public double getTotalPrice() { return Math.round((unitPrice == null ? offer.getDiscountedPrice() : unitPrice) * portions * 100) / 100.0; }
    public double getSavings() { return Math.round(((originalUnitPrice == null ? offer.getOriginalPrice() : originalUnitPrice) * portions - getTotalPrice()) * 100) / 100.0; }
    public boolean isCancellable() { return getStatus() == ReservationStatus.RESERVED && offer.getPickupEnd().isAfter(LocalDateTime.now()); }
    public boolean isCollectable() { var now = LocalDateTime.now(); return isCancellable() && !now.isBefore(offer.getPickupStart()); }
    public String getDisplayStatus() { return getStatus() == ReservationStatus.RESERVED && !offer.getPickupEnd().isAfter(LocalDateTime.now()) ? "EXPIRED" : getStatus().name(); }
}
