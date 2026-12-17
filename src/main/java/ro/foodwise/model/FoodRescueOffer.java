package ro.foodwise.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.time.LocalDateTime;

@Entity
public class FoodRescueOffer {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @NotBlank private String title;
    @ManyToOne(optional=false) private Store store;
    @ManyToOne(optional=false) private Product product;
    @PositiveOrZero private int portions;
    @Positive private double discountedPrice;
    @Positive private double originalPrice;
    private LocalDateTime pickupStart;
    private LocalDateTime pickupEnd;
    @Enumerated(EnumType.STRING) private RescueStatus status=RescueStatus.AVAILABLE;
    @Enumerated(EnumType.STRING) private BagCategory category;
    @Size(max=1200) @Column(length=1200) private String description;
    @Size(max=500) @Column(length=500) private String pickupInstructions;
    protected FoodRescueOffer() {}
    public FoodRescueOffer(String title,Store store,Product product,int portions,double discountedPrice,double originalPrice,LocalDateTime start,LocalDateTime end){this.title=title;this.store=store;this.product=product;this.portions=portions;this.discountedPrice=discountedPrice;this.originalPrice=originalPrice;pickupStart=start;pickupEnd=end;}
    public Long getId(){return id;} public String getTitle(){return title;} public Store getStore(){return store;} public Product getProduct(){return product;} public int getPortions(){return portions;} public double getDiscountedPrice(){return discountedPrice;} public double getOriginalPrice(){return originalPrice;} public LocalDateTime getPickupStart(){return pickupStart;} public LocalDateTime getPickupEnd(){return pickupEnd;} public RescueStatus getStatus(){return status;}
    public void setPortions(int v){portions=v;} public void setStatus(RescueStatus v){status=v;}
    public BagCategory getCategory() {
        if (category != null) return category;
        String text = title == null ? "" : title.toLowerCase(java.util.Locale.ROOT);
        if (text.contains("patiserie") || text.contains("brutărie")) return BagCategory.BAKERY;
        if (text.contains("carne") || text.contains("cină")) return BagCategory.MEALS;
        return BagCategory.GROCERIES;
    }
    public void setCategory(BagCategory value) { category = value; }
    public String getDescription() { return description == null ? "Un pachet surpriză cu produse rămase disponibile la finalul zilei. Conținutul exact depinde de surplusul magazinului." : description; }
    public void setDescription(String value) { description = value; }
    public String getPickupInstructions() { return pickupInstructions == null ? "Prezintă codul rezervării la magazin, în intervalul de ridicare. Adu o sacoșă reutilizabilă." : pickupInstructions; }
    public void setPickupInstructions(String value) { pickupInstructions = value; }
    public long getDiscountPercent() { return Math.round((1 - discountedPrice / originalPrice) * 100); }
    public boolean isBookable() { return status == RescueStatus.AVAILABLE && portions > 0 && pickupEnd != null && pickupEnd.isAfter(LocalDateTime.now()); }
}
