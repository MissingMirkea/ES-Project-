package ro.foodwise.controller;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import ro.foodwise.model.*;
import ro.foodwise.service.FoodRescueService;
import java.util.List;

@RestController @RequestMapping("/api/rescue")
public class RescueController {
    private final FoodRescueService service; public RescueController(FoodRescueService service){this.service=service;}
    @GetMapping("/offers") public List<FoodRescueOffer> offers(@RequestParam(required=false) String query,
        @RequestParam(required=false) BagCategory category, @RequestParam(required=false) String city,
        @RequestParam(required=false) Double maxPrice, @RequestParam(defaultValue="pickup") String sort){return service.discover(query,category,city,maxPrice,sort);}
    @GetMapping("/offers/{id}") public FoodRescueOffer one(@PathVariable Long id){return service.one(id);}
    @PostMapping("/offers/{offerId}/reserve") @ResponseStatus(HttpStatus.CREATED) public Reservation reserve(@PathVariable Long offerId,@RequestParam @NotBlank String name,@RequestParam @NotBlank @Email String email,@RequestParam @Positive int portions){return service.reserve(offerId,name,service.reservationEmail(email),portions);}
}
