# FoodWise — prezentare în 5–7 minute

## Pregătire

Din rădăcina proiectului: `mvn test`, apoi `java -jar target/foodwise-1.0.0.jar` sau `mvn spring-boot:run`.
Deschide http://localhost:18080. Nu porni două instanțe pe aceleași porturi.
Conturile admin@foodwise.ro, manager@foodwise.ro și client@foodwise.ro au parola FoodWise2026!.

## 1. Scop și continuitate (30 secunde)

„FoodWise continuă proiectul de mid-term: compară prețurile, construiește coșuri săptămânale și reduce risipa prin rezervări. Am păstrat modelul și interfețele, adăugând persistență, securitate, REST și comunicare prin sockets.”

„Pentru opțiunile 10–12 aleg REST. Nu cumulez puncte pentru Thymeleaf.”

## 2. Fluxul clientului (1 minut)

Pe homepage filtrează pachetele surpriză, deschide unul și arată categoria, prețul redus și ora de ridicare. În tabul „Compară prețuri” caută „pui”, iar în „Coș săptămânal” calculează un coș CUT de 75 lei.
„BasketService selectează cea mai ieftină ofertă valabilă pentru fiecare produs. WeeklyBasketStrategy stabilește cantitatea CUT/BULK. Cantitățile sunt scalate pentru buget; totalul corespunde liniilor afișate. Macro-urile sunt săptămânale.”

Intră ca client. Rezervă un pachet și arată codul din „Rezervările mele”. Anulează-l pentru a arăta că stocul revine. Nu există plăți online; demo-ul folosește plata la ridicare.
„Rezervarea este salvată în H2, iar stocul scade. Clientul vede numai rezervările contului său.”

## 3. REST CRUD și roluri (1–2 minute)

Ieși și intră ca admin. Deschide Administrare.
Creează un produs numit „Produs prezentare”, editează-i numele, grăsimile și carbohidrații, apoi șterge-l.
Opțional deschide Network în browser pentru metodele POST, GET, PUT și DELETE.

„ProductController expune CRUD. Autentificarea este verificată de Spring Security folosind utilizatori din H2 și parole BCrypt. ADMIN gestionează produsele. SHOP_MANAGER publică oferte. CLIENT nu poate modifica produsele. Rolul nu poate fi ales printr-un parametru din URL.”

În Administrare poți publica și un pachet surpriză. Pentru demo alege un interval care include ora curentă, rezervă-l ca client, apoi confirmă codul ca manager în „Rezervări și ridicări”.

Rulează `powershell -ExecutionPolicy Bypass -File tools/demo-api.ps1` pentru statusuri HTTP și refuzul cu 403 al clientului.

## 4. Bază de date și JDBC (45 secunde)

Apasă „Citește baza de date prin JDBC”.
Arată DatabaseDemoService.snapshot în IDE.

„H2 este inclus în proiect. Hibernate creează tabelele și relațiile, iar fișierul păstrează datele între porniri. Pentru cerința JDBC folosesc explicit JdbcTemplate, care execută SELECT COUNT și SELECT name și afișează rezultatele aici.”

„Rezervarea rulează într-o tranzacție. Lock-ul pesimist pe ofertă previne vânzarea aceleiași ultime porții către doi clienți.”

## 5. Threads și sockets (45 secunde)

Într-un al doilea terminal: `java tools/SocketClient.java`.
Apoi: `java tools/SocketClient.java 19090 PING`.

„Acesta este un proces Java client separat. Se conectează prin Socket la ServerSocket-ul aplicației. Comanda PRODUCTS primește catalogul real din baza de date. Serverul folosește câte un virtual thread Java 21 pentru fiecare client, deci poate servi mai mulți clienți.”

Arată CatalogSocketServer.start și serve, apoi tools/SocketClient.java.
Butonul „Catalog prin TCP și threads” arată același flux din UI.

## 6. Validare și teste (1 minut)

„Validarea respinge nume goale, macronutrienți invalizi, bugete negative/NaN, emailuri incorecte, pachete expirate și stoc insuficient înainte de utilizare. Referințele bazei de date împiedică ștergerea unui produs folosit.”

Arată rezultatul `mvn test` și clasele:
- ConstructorCoverageTest: câte un test numit pentru fiecare constructor, inclusiv constructorii JPA fără argumente.
- DomainConstructorTest: verifică inițializarea datelor.
- ApiIntegrationTest: CRUD, autentificare, roluri, validare, JDBC, buget și rezervări concurente.
- OfferServiceTest și WeeklyBasketStrategyTest: comportamente unitare.

„Testele folosesc o bază H2 separată în memorie, astfel încât nu șterg datele prezentării.”

## Răspunsuri scurte

- De ce H2? Este o bază relațională persistentă inclusă în aplicație, cu SQL și JDBC, fără un server de instalat separat.
- De ce interfețe? BasketStrategy permite alte strategii; PriceComparisonService definește contractul de comparare.
- De ce CSRF? Browserul trimite cookie-uri automat; tokenul protejează operațiile de modificare. UI-ul îl trimite automat, iar scriptul API îl obține din /api/session.
- Sunt prețurile reale? Nu, sunt date de demonstrație. Nu există integrare cu retailerii.
- Ce rămâne din mid-term? Modelul, relațiile, colecțiile, interfețele, excepțiile și preferințele JSON.
