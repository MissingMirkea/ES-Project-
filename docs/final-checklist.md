# Final — matricea cerințelor

Alegerea pentru 10/11/12 este **11: REST**. Punctajul maxim al elementelor de mai jos este 13; evaluarea și prezentarea efectivă aparțin profesorului/studentului.

| Punct | Punctaj | Implementare și dovadă |
|---|---:|---|
| 1. Prezentare | 2 | Urmează presentation-script.md; rulează aplicația și explică fluxurile |
| 2. Teste | 2 | mvn test; ConstructorCoverageTest generează câte un test pentru fiecare constructor, inclusiv protected JPA, record și default; DomainConstructorTest verifică valori. Numeroase teste de comportament și integrare |
| 3. Threads | 1 | CatalogSocketServer: executor cu virtual threads, câte unul pentru fiecare client; test cu 8 cereri TCP |
| 4. Sockets | 1 | ServerSocket în aplicație și Socket în tools/SocketClient.java, proces client separat |
| 5. Bază de date | 0 | H2 inclus și instalat prin Maven; tabele/foreign keys generate de Hibernate; fișier persistent |
| 6. JDBC | 1 | DatabaseDemoService.snapshot: SELECT COUNT și SELECT name prin JdbcTemplate; buton în /manage |
| 7. Insert/update | 1 | POST/PUT /api/products; publicarea ofertei; rezervare și decrementarea stocului |
| 8. Roluri | 1 | Conturi H2, BCrypt, Spring Security; admin gestionează produse, manager oferte, client propriile rezervări |
| 9. Validare | 1 | Bean Validation înainte de save, limite și numere finite, email, buget, stoc/expirare; 400 pentru invalid, 404 inexistent, 409 relații existente |
| 11. REST | max. 3 | POST /api/products; GET /api/products/{id}; PUT /api/products/{id}; DELETE /api/products/{id}. Sunt 4 operații, plafonul este 3 |
| 13. Alegere unică | — | Nu adăuga puncte pentru Thymeleaf sau JavaFX |

## Fișiere de deschis în IDE

- src/main/java/ro/foodwise/controller/ProductController.java — CRUD.
- src/main/java/ro/foodwise/config/SecurityConfig.java — acces pe roluri și autentificare.
- src/main/java/ro/foodwise/service/FoodRescueService.java — validare și tranzacție.
- src/main/java/ro/foodwise/repository/FoodRescueOfferRepository.java — lock la rezervare.
- src/main/java/ro/foodwise/service/DatabaseDemoService.java — SQL / JDBC.
- src/main/java/ro/foodwise/service/CatalogSocketServer.java — server și threads.
- tools/SocketClient.java — clientul separat.
- src/test/java/ro/foodwise/ConstructorCoverageTest.java — fiecare constructor.
- src/test/java/ro/foodwise/ApiIntegrationTest.java — comportamente observabile și concurență.

## Rezultate urmărite la demonstrație

- Creare: 201; citire/update: 200; ștergere: 204.
- Clientul nu poate face POST produse nici cu ?role=ADMIN: 403.
- Fără credențiale: API protejat răspunde 401 (cu Accept: application/json).
- Produs invalid: 400 și fără inserare.
- Produs inexistent: 404; ștergere produs cu oferte: 409.
- Ultima porție poate fi rezervată: stocul devine 0, status RESERVED.
- Două cereri pentru ultima porție: exact una reușește.
- Java client primește numărul și numele produselor reale din H2.

## Extensia Food Rescue

Homepage-ul este acum catalogul de pachete surpriză. Comparația de prețuri și planificatorul sunt la /compare și /planner. Alegerea pentru punctaj rămâne REST.

- Managerul publică pachete prin POST /api/rescue/offers.
- Clientul rezervă, primește un cod și poate anula înainte de expirare.
- Anularea readuce stocul o singură dată, inclusiv la cereri concurente.
- Personalul confirmă ridicarea prin POST /api/reservations/{id}/collect, cu codul corect și în intervalul de ridicare.
- /reservations afișează numai datele autorizate; statisticile de economii numără numai pachetele ridicate.
- 79 de teste au trecut după adăugarea fluxului; interfața a fost verificată în browser la dimensiuni desktop și mobile.
