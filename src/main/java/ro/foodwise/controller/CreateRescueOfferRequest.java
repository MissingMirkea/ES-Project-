package ro.foodwise.controller;

import jakarta.validation.constraints.*;
import ro.foodwise.model.BagCategory;
import java.time.LocalDateTime;

public record CreateRescueOfferRequest(
        @NotBlank @Size(max=120) String title,
        @NotNull @Positive Long storeId,
        @NotNull @Positive Long productId,
        @Min(1) @Max(1000) int portions,
        @DecimalMin("0.01") @DecimalMax("100000") double discountedPrice,
        @DecimalMin("0.01") @DecimalMax("100000") double originalPrice,
        @NotNull LocalDateTime pickupStart,
        @NotNull LocalDateTime pickupEnd,
        @NotNull BagCategory category,
        @NotBlank @Size(max=1200) String description,
        @NotBlank @Size(max=500) String pickupInstructions) { }
