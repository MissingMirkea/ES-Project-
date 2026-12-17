package ro.foodwise;

import com.fasterxml.jackson.databind.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import ro.foodwise.model.*;
import ro.foodwise.repository.*;
import ro.foodwise.service.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:foodwise-tests;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop", "foodwise.socket.port=0",
        "foodwise.demo.enabled=true"
})
@AutoConfigureMockMvc
class ApiIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired org.springframework.boot.test.web.client.TestRestTemplate http;
    @Autowired ObjectMapper json;
    @Autowired ProductRepository products;
    @Autowired StoreRepository stores;
    @Autowired FoodRescueOfferRepository offers;
    @Autowired ReservationRepository reservations;
    @Autowired FoodRescueService rescue;
    @Autowired CatalogSocketServer socketServer;

    private String productJson(String name) {
        return """
                {"name":"%s","category":"Test","proteinPer100g":0,"fatPer100g":3,
                 "carbsPer100g":18,"caloriesPer100g":120,"recommendedCutGrams":500,"recommendedBulkGrams":900}
                """.formatted(name);
    }

    @Test void firstAnonymousHttpVisitRendersEntirePageAndCreatesCsrfSession() {
        var response = http.getForEntity("/", String.class);
        assertEquals(200, response.getStatusCode().value());
        assertTrue(response.getBody().contains("name=\"_csrf\""));
        assertTrue(response.getBody().contains("</html>"));
        assertNotNull(response.getHeaders().getFirst("Set-Cookie"));
    }

    private FoodRescueOffer packageWith(int portions, LocalDateTime end) {
        return offers.saveAndFlush(new FoodRescueOffer("Test package", stores.findAll().getFirst(),
                products.findAll().getFirst(), portions, 5, 10, end.minusHours(2), end));
    }

    @Test void homepageAndManagementRenderWithCsrfProtection() throws Exception {
        mvc.perform(get("/")).andExpect(status().isOk()).andExpect(view().name("index"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("_csrf")))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("reservation-row reservation-head"))));
        mvc.perform(get("/manage").with(user("admin@foodwise.ro").roles("ADMIN")))
                .andExpect(status().isOk()).andExpect(view().name("manage"));
    }

    @Test void authenticatedHomeShowsOnlyClientReservations() throws Exception {
        rescue.reserve(packageWith(2, LocalDateTime.now().plusHours(2)).getId(), "Private person", "private@example.com", 1);
        mvc.perform(get("/").with(user("client@foodwise.ro").roles("CLIENT")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("private@example.com"))));
        mvc.perform(get("/api/reservations").with(user("client@foodwise.ro").roles("CLIENT")))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("private@example.com"))));
    }

    @Test void productCrudPersistsEveryFieldAndMissingRowsReturn404() throws Exception {
        String created = mvc.perform(post("/api/products").with(user("admin").roles("ADMIN")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(productJson("CRUD test")))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long id = json.readTree(created).get("id").asLong();
        mvc.perform(get("/api/products/" + id)).andExpect(status().isOk()).andExpect(jsonPath("$.name").value("CRUD test"));
        mvc.perform(put("/api/products/" + id).with(user("admin").roles("ADMIN")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productJson("Updated").replace("\"fatPer100g\":3", "\"fatPer100g\":7").replace("\"carbsPer100g\":18", "\"carbsPer100g\":22")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.fatPer100g").value(7)).andExpect(jsonPath("$.carbsPer100g").value(22));
        assertEquals("Updated", products.findById(id).orElseThrow().getName());
        mvc.perform(delete("/api/products/" + id).with(user("admin").roles("ADMIN")).with(csrf())).andExpect(status().isNoContent());
        mvc.perform(get("/api/products/" + id)).andExpect(status().isNotFound());
        mvc.perform(delete("/api/products/" + id).with(user("admin").roles("ADMIN")).with(csrf())).andExpect(status().isNotFound());
    }

    @Test void clientCannotBecomeAdminUsingQueryParameter() throws Exception {
        mvc.perform(post("/api/products?role=ADMIN").with(user("client").roles("CLIENT")).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(productJson("Forbidden"))).andExpect(status().isForbidden());
        mvc.perform(post("/api/offers?role=SHOP_MANAGER").with(user("client").roles("CLIENT")).with(csrf())
                .param("productId", "1").param("storeId", "1").param("price", "5")).andExpect(status().isForbidden());
        mvc.perform(get("/manage").with(user("client").roles("CLIENT"))).andExpect(status().isForbidden());
    }

    @Test void realDatabaseCredentialsAuthenticateAndWrongPasswordFails() throws Exception {
        mvc.perform(get("/api/session").with(httpBasic("admin@foodwise.ro", "FoodWise2026!")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.username").value("admin@foodwise.ro"))
                .andExpect(jsonPath("$.csrfToken").isNotEmpty());
        mvc.perform(get("/api/session").with(httpBasic("admin@foodwise.ro", "wrong"))).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/session").accept(MediaType.APPLICATION_JSON)).andExpect(status().isUnauthorized());
    }

    @Test void writesRequireCsrfEvenForAdmin() throws Exception {
        mvc.perform(post("/api/products").with(user("admin").roles("ADMIN"))
                .contentType(MediaType.APPLICATION_JSON).content(productJson("No token"))).andExpect(status().isForbidden());
    }

    @Test void invalidProductNeverReachesDatabase() throws Exception {
        long count = products.count();
        mvc.perform(post("/api/products").with(user("admin").roles("ADMIN")).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(productJson("").replace("\"proteinPer100g\":0", "\"proteinPer100g\":-1")))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors").isArray());
        assertEquals(count, products.count());
    }

    @Test void referencedProductCannotBeDeleted() throws Exception {
        Long id = offers.findAll().getFirst().getProduct().getId();
        mvc.perform(delete("/api/products/" + id).with(user("admin").roles("ADMIN")).with(csrf()))
                .andExpect(status().isConflict());
        assertTrue(products.existsById(id));
    }

    @Test void managerPublishesOffersButCannotEditProducts() throws Exception {
        mvc.perform(post("/api/offers").with(user("manager").roles("SHOP_MANAGER")).with(csrf())
                .param("productId", products.findAll().getFirst().getId().toString())
                .param("storeId", stores.findAll().getFirst().getId().toString()).param("price", "12.5"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.pricePerKg").value(12.5));
        mvc.perform(post("/api/products").with(user("manager").roles("SHOP_MANAGER")).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(productJson("No"))).andExpect(status().isForbidden());
    }

    @Test void nonFinitePriceAndBudgetAreRejected() throws Exception {
        mvc.perform(post("/api/offers").with(user("admin").roles("ADMIN")).with(csrf())
                .param("productId", "1").param("storeId", "1").param("price", "NaN")).andExpect(status().isBadRequest());
        for (String budget : List.of("NaN", "Infinity", "-1", "0")) {
            mvc.perform(get("/api/basket").param("goal", "CUT").param("budget", budget)).andExpect(status().isBadRequest());
        }
    }

    @Test void basketFitsBudgetAndLineTotalsAgree() throws Exception {
        String body = mvc.perform(get("/api/basket?goal=CUT&budget=75"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        JsonNode basket = json.readTree(body);
        assertTrue(basket.get("totalPrice").asDouble() <= 75);
        double sum = 0;
        for (JsonNode line : basket.get("lines")) sum += line.get("subtotal").asDouble();
        assertEquals(sum, basket.get("totalPrice").asDouble(), 0.001);
        assertTrue(basket.get("lines").size() > 0);
    }

    @Test void lastPortionCanBeReservedAndClientEmailBelongsToAccount() throws Exception {
        Long id = packageWith(1, LocalDateTime.now().plusHours(2)).getId();
        mvc.perform(post("/api/rescue/offers/" + id + "/reserve").with(user("client@foodwise.ro").roles("CLIENT")).with(csrf())
                .param("name", "Demo").param("email", "other@example.com").param("portions", "1"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.email").value("client@foodwise.ro"));
        var result = offers.findById(id).orElseThrow();
        assertEquals(0, result.getPortions()); assertEquals(RescueStatus.RESERVED, result.getStatus());
    }

    @Test void invalidReservationLeavesStockAndRowsUnchanged() throws Exception {
        Long id = packageWith(2, LocalDateTime.now().plusHours(2)).getId();
        long count = reservations.count();
        mvc.perform(post("/api/rescue/offers/" + id + "/reserve").with(user("admin").roles("ADMIN")).with(csrf())
                .param("name", "Ana").param("email", "invalid@").param("portions", "1")).andExpect(status().isBadRequest());
        assertEquals(count, reservations.count()); assertEquals(2, offers.findById(id).orElseThrow().getPortions());
    }

    @Test void expiredAndOversizedReservationsAreRejectedWithoutStockChange() {
        var expired = packageWith(2, LocalDateTime.now().minusMinutes(1));
        assertThrows(ro.foodwise.exception.InvalidBasketException.class, () -> rescue.reserve(expired.getId(), "Ana", "ana@example.com", 1));
        var active = packageWith(2, LocalDateTime.now().plusHours(1));
        assertThrows(ro.foodwise.exception.InvalidBasketException.class, () -> rescue.reserve(active.getId(), "Ana", "ana@example.com", 3));
        assertEquals(2, offers.findById(active.getId()).orElseThrow().getPortions());
    }

    @Test void simultaneousClientsCannotOversellLastPortion() throws Exception {
        Long id = packageWith(1, LocalDateTime.now().plusHours(2)).getId();
        CountDownLatch ready = new CountDownLatch(2), start = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(2)) {
            Callable<Boolean> attempt = () -> {
                ready.countDown(); start.await();
                try { rescue.reserve(id, "Race", "race@example.com", 1); return true; }
                catch (ro.foodwise.exception.InvalidBasketException expected) { return false; }
            };
            var first = pool.submit(attempt); var second = pool.submit(attempt);
            assertTrue(ready.await(5, TimeUnit.SECONDS)); start.countDown();
            assertNotEquals(first.get(10, TimeUnit.SECONDS), second.get(10, TimeUnit.SECONDS));
        }
        assertEquals(0, offers.findById(id).orElseThrow().getPortions());
        assertEquals(1, reservations.findAll().stream().filter(r -> r.getOffer().getId().equals(id)).count());
    }

    @Test void jdbcReadsActualRowsAndSocketServesSeveralClients() throws Exception {
        mvc.perform(get("/api/database/demo").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.productCount").value((int) products.count()));
        mvc.perform(get("/api/database/demo").with(user("client").roles("CLIENT"))).andExpect(status().isForbidden());
        try (var pool = Executors.newFixedThreadPool(4)) {
            var tasks = new ArrayList<Callable<String>>();
            for (int i = 0; i < 8; i++) tasks.add(socketServer::requestProducts);
            for (var response : pool.invokeAll(tasks)) {
                assertEquals(products.count(), json.readTree(response.get(5, TimeUnit.SECONDS)).get("productCount").asLong());
            }
        }
        mvc.perform(get("/api/demo/catalog-socket").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.transport").value("TCP"));
    }

    @Test void discoveryFiltersCategoryCityPriceAndSearchTogether() throws Exception {
        var bakery = packageWith(2, LocalDateTime.now().plusHours(2));
        bakery.setCategory(BagCategory.BAKERY);
        offers.saveAndFlush(bakery);
        var groceries = packageWith(2, LocalDateTime.now().plusHours(2));
        groceries.setCategory(BagCategory.GROCERIES);
        offers.saveAndFlush(groceries);
        String result = mvc.perform(get("/api/rescue/offers").param("query", "Test package")
                .param("category", "BAKERY").param("city", bakery.getStore().getCity()).param("maxPrice", "5").param("sort", "price"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        JsonNode bags = json.readTree(result);
        assertTrue(bags.size() > 0);
        for (JsonNode bag : bags) {
            assertEquals("BAKERY", bag.get("category").asText());
            assertTrue(bag.get("discountedPrice").asDouble() <= 5);
        }
        mvc.perform(get("/api/rescue/offers?maxPrice=NaN")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/rescue/offers?sort=unknown")).andExpect(status().isBadRequest());
        mvc.perform(get("/?category=BAKERY&sort=price")).andExpect(status().isOk()).andExpect(view().name("index"));
    }

    @Test void detailAndSecondaryPagesRenderAndCheckoutRequiresLogin() throws Exception {
        var bag = packageWith(2, LocalDateTime.now().plusHours(2));
        mvc.perform(get("/bags/" + bag.getId())).andExpect(status().isOk()).andExpect(view().name("bag"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("plată la ridicare")));
        mvc.perform(get("/checkout/" + bag.getId()).accept(MediaType.TEXT_HTML))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrlPattern("**/login"));
        mvc.perform(get("/login")).andExpect(status().isOk()).andExpect(view().name("login"));
        mvc.perform(get("/compare")).andExpect(status().isOk()).andExpect(view().name("compare"));
        mvc.perform(get("/planner")).andExpect(status().isOk()).andExpect(view().name("planner"));
        mvc.perform(get("/reservations").with(user("client@foodwise.ro").roles("CLIENT")))
                .andExpect(status().isOk()).andExpect(view().name("reservations"));
        mvc.perform(get("/images/bakery.jpg")).andExpect(status().isOk());
    }

    @Test void cancellationRestocksOnceAndOtherClientsCannotCancel() throws Exception {
        var bag = packageWith(1, LocalDateTime.now().plusHours(2));
        var reservation = rescue.reserve(bag.getId(), "Owner", "owner@example.com", 1);
        mvc.perform(post("/api/reservations/" + reservation.getId() + "/cancel")
                .with(user("intruder@example.com").roles("CLIENT")).with(csrf())).andExpect(status().isForbidden());
        assertEquals(0, offers.findById(bag.getId()).orElseThrow().getPortions());
        mvc.perform(post("/api/reservations/" + reservation.getId() + "/cancel")
                .with(user("owner@example.com").roles("CLIENT")).with(csrf()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));
        assertEquals(1, offers.findById(bag.getId()).orElseThrow().getPortions());
        assertEquals(RescueStatus.AVAILABLE, offers.findById(bag.getId()).orElseThrow().getStatus());
        mvc.perform(post("/api/reservations/" + reservation.getId() + "/cancel")
                .with(user("owner@example.com").roles("CLIENT")).with(csrf())).andExpect(status().isBadRequest());
        assertEquals(1, offers.findById(bag.getId()).orElseThrow().getPortions());
    }

    @Test void concurrentCancellationsCannotDuplicateRestockedBags() throws Exception {
        var bag = packageWith(1, LocalDateTime.now().plusHours(2));
        var reservation = rescue.reserve(bag.getId(), "Owner", "owner@example.com", 1);
        CountDownLatch start = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(2)) {
            Callable<Integer> cancel = () -> {
                start.await();
                return mvc.perform(post("/api/reservations/" + reservation.getId() + "/cancel")
                        .with(user("owner@example.com").roles("CLIENT")).with(csrf())).andReturn().getResponse().getStatus();
            };
            var first = pool.submit(cancel); var second = pool.submit(cancel); start.countDown();
            var statuses = new ArrayList<>(List.of(first.get(10, TimeUnit.SECONDS), second.get(10, TimeUnit.SECONDS)));
            Collections.sort(statuses);
            assertEquals(List.of(200, 400), statuses);
        }
        assertEquals(1, offers.findById(bag.getId()).orElseThrow().getPortions());
    }

    @Test void collectionRequiresStaffCorrectCodeAndActiveWindow() throws Exception {
        var bag = packageWith(2, LocalDateTime.now().plusHours(1));
        var reservation = rescue.reserve(bag.getId(), "Owner", "owner@example.com", 1);
        String endpoint = "/api/reservations/" + reservation.getId() + "/collect";
        mvc.perform(post(endpoint).param("code", reservation.getPickupCode())
                .with(user("owner@example.com").roles("CLIENT")).with(csrf())).andExpect(status().isForbidden());
        mvc.perform(post(endpoint).param("code", "WRONG")
                .with(user("manager").roles("SHOP_MANAGER")).with(csrf())).andExpect(status().isBadRequest());
        mvc.perform(post(endpoint).param("code", reservation.getPickupCode())
                .with(user("manager").roles("SHOP_MANAGER")).with(csrf()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("COLLECTED"));
        mvc.perform(post(endpoint).param("code", reservation.getPickupCode())
                .with(user("manager").roles("SHOP_MANAGER")).with(csrf())).andExpect(status().isBadRequest());
        mvc.perform(post("/api/reservations/" + reservation.getId() + "/cancel")
                .with(user("owner@example.com").roles("CLIENT")).with(csrf())).andExpect(status().isBadRequest());
        assertEquals(1, offers.findById(bag.getId()).orElseThrow().getPortions());

        var laterBag = packageWith(2, LocalDateTime.now().plusHours(4));
        var later = rescue.reserve(laterBag.getId(), "Owner", "owner@example.com", 1);
        mvc.perform(post("/api/reservations/" + later.getId() + "/collect").param("code", later.getPickupCode())
                .with(user("manager").roles("SHOP_MANAGER")).with(csrf())).andExpect(status().isBadRequest());
    }

    @Test void reservationDetailsArePrivateAndExposePickupCodeAndTotalToOwner() throws Exception {
        var bag = packageWith(2, LocalDateTime.now().plusHours(1));
        var reservation = rescue.reserve(bag.getId(), "Private", "unique-owner@example.com", 2);
        mvc.perform(get("/reservations").with(user("intruder@example.com").roles("CLIENT")))
                .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString(reservation.getPickupCode()))));
        mvc.perform(get("/reservations").with(user("unique-owner@example.com").roles("CLIENT")))
                .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString(reservation.getPickupCode())));
        assertEquals(10, reservation.getTotalPrice());
        assertEquals(10, reservation.getSavings());
        assertEquals(ReservationStatus.RESERVED, reservation.getStatus());
    }

    @Test void staffCanPublishSurpriseBagsWithValidatedPricesAndTimes() throws Exception {
        var body = new java.util.LinkedHashMap<String,Object>();
        body.put("title", "New surprise bag");
        body.put("storeId", stores.findAll().getFirst().getId());
        body.put("productId", products.findAll().getFirst().getId());
        body.put("portions", 4); body.put("discountedPrice", 10); body.put("originalPrice", 30);
        body.put("category", "BAKERY"); body.put("description", "A bakery surprise.");
        body.put("pickupInstructions", "Show your code at the counter.");
        body.put("pickupStart", LocalDateTime.now().minusMinutes(1).toString());
        body.put("pickupEnd", LocalDateTime.now().plusHours(2).toString());
        mvc.perform(post("/api/rescue/offers").with(user("client").roles("CLIENT")).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body))).andExpect(status().isForbidden());
        mvc.perform(post("/api/rescue/offers").with(user("manager").roles("SHOP_MANAGER")).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.category").value("BAKERY"))
                .andExpect(jsonPath("$.bookable").value(true));
        long count = offers.count();
        body.put("originalPrice", 5);
        mvc.perform(post("/api/rescue/offers").with(user("manager").roles("SHOP_MANAGER")).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body))).andExpect(status().isBadRequest());
        body.put("originalPrice", 30); body.put("pickupEnd", LocalDateTime.now().minusHours(1).toString());
        mvc.perform(post("/api/rescue/offers").with(user("manager").roles("SHOP_MANAGER")).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body))).andExpect(status().isBadRequest());
        assertEquals(count, offers.count());
    }
}
