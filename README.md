# FoodWise

Aplicație Java 21 / Spring Boot pentru salvarea pachetelor surpriză, inspirată de fluxul de food rescue: descoperă, rezervă, ridică. Păstrează comparația de prețuri și coșul săptămânal CUT/BULK. Prețurile, magazinele și conturile sunt demonstrative.

## Pornire

Din directorul proiectului, cu Java 21 și Maven instalate:

```powershell
mvn test
mvn spring-boot:run
```

Deschide **http://localhost:18080**. Portul implicit este 18080 deoarece 8080 este ocupat pe acest calculator.

Pentru prezentare poți rula și JAR-ul, fără Maven sau internet:

```powershell
mvn package
java -jar target/foodwise-1.0.0.jar
```

Oprește cu Ctrl+C. Rulează din directorul proiectului pentru a folosi aceeași bază de date.
Dacă porturile sunt ocupate:

```powershell
java -jar target/foodwise-1.0.0.jar --server.port=18081 --foodwise.socket.port=19091
```

## Conturi pentru demonstrație

Autentificare prin linkul din pagină sau la **/login**. Parola tuturor conturilor demo: **FoodWise2026!**

| Email | Rol | Acces |
|---|---|---|
| admin@foodwise.ro | ADMIN | CRUD produse, publicare oferte, toate rezervările, JDBC |
| manager@foodwise.ro | SHOP_MANAGER | Publicare oferte, toate rezervările; fără modificarea produselor |
| client@foodwise.ro | CLIENT | Rezervare pachete și vizualizarea propriilor rezervări |

Vizitatorii pot căuta oferte și calcula coșuri. Rolul este citit din contul autentificat în H2; parametrul `?role=ADMIN` nu acordă acces. Parolele sunt stocate cu BCrypt. Formularul de logout permite schimbarea contului.

Conturile și reîmprospătarea ofertelor de exemplu sunt activate de `foodwise.demo.enabled=true`. Acestea sunt conturi publice pentru prezentarea locală, nu credențiale de producție. Pentru o instalare fără seed: `--foodwise.demo.enabled=false` (nu șterge date deja create).

## Demo în 5–7 minute

1. Pe homepage filtrează pachetele după categorie, oraș și preț. Deschide un pachet și verifică intervalul de ridicare. Comparația de prețuri este la /compare, iar coșul CUT/BULK la /planner.
2. Intră ca client, rezervă un pachet și arată codul în „Rezervările mele” (/reservations). Anularea restabilește stocul o singură dată. Plata este la ridicare; nu se procesează plăți online.
3. Ieși și intră ca admin. Deschide **Administrare** (`/manage`).
4. Creează un produs temporar, editează inclusiv grăsimile/carbohidrații, apoi șterge-l. Interfața apelează POST, GET, PUT și DELETE din REST.
5. Publică un pachet surpriză din Administrare. Alege un interval care include ora curentă pentru a demonstra ridicarea: clientul rezervă, iar managerul confirmă codul din /reservations. Produsele referite de oferte/rezervări nu se șterg: API-ul răspunde 409.
6. Apasă **Citește baza de date prin JDBC** și **Catalog prin TCP și threads**.
7. Rulează într-un terminal separat `java tools/SocketClient.java`.
8. Arată testele și matricea de cerințe din [docs/final-checklist.md](docs/final-checklist.md).

[Scriptul de prezentare](docs/presentation-script.md) explică și codul de indicat profesorului.

## Alegerea pentru punctaj

**REST, punctul 11**, cu maximum 3 puncte. JavaFX și Thymeleaf nu sunt revendicate suplimentar. Pagina Thymeleaf și ecranul JavaScript de administrare sunt interfețele vizuale ale aceleiași aplicații.

## REST API

| Metodă și cale | Acces | Rezultat |
|---|---|---|
| GET /api/products | Public | Lista produselor |
| GET /api/products/{id} | Public | Produs sau 404 |
| POST /api/products | ADMIN | JSON Product, 201 |
| PUT /api/products/{id} | ADMIN | Actualizează toate câmpurile, 200 |
| DELETE /api/products/{id} | ADMIN | 204, 404 dacă lipsește, 409 dacă este referit |
| GET /api/stores | Public | ID-urile magazinelor pentru publicarea ofertelor |
| GET /api/offers | Public | Oferte neexpirate |
| GET /api/offers/hunt?query=pui&store=Lidl | Public | Căutare și sortare crescătoare după preț |
| GET /api/offers/cheapest/{productId} | Public | Oferta curentă minimă sau 404 |
| POST /api/offers?productId=1&storeId=1&price=12.50 | ADMIN / SHOP_MANAGER | Ofertă valabilă 7 zile, 201 |
| GET /api/basket?goal=CUT&budget=75 | Public | Coș cu produse, magazine, cantități, total și macronutrienți |
| GET /api/rescue/offers | Public | Filtre query, category (BAKERY/GROCERIES/MEALS), city, maxPrice; sort pickup/price/savings |
| GET /api/rescue/offers/{id} | Public | Detaliile pachetului, categoria și instrucțiunile |
| POST /api/rescue/offers | ADMIN / SHOP_MANAGER | Publică un pachet surpriză validat, 201 |
| POST /api/reservations/{id}/cancel | Proprietar / personal | Anulează o rezervare activă și restabilește stocul |
| POST /api/reservations/{id}/collect?code=... | ADMIN / SHOP_MANAGER | Confirmă ridicarea numai cu cod corect și în intervalul de ridicare |
| POST /api/rescue/offers/{id}/reserve | Autentificat | Parametri name, email, portions; 201 |
| GET /api/reservations | Autentificat | Propriile rezervări pentru client; toate pentru personal |
| GET /api/session | Autentificat | Cont, rol și token CSRF |
| GET /api/database/demo | ADMIN | SELECT prin JdbcTemplate, număr și nume produse |
| GET /api/demo/catalog-socket | Autentificat | Catalog citit prin conexiune TCP reală |
| GET /api/demo/threads-sockets?message=Salut | Autentificat | Mesaj echo TCP pe un thread separat |
| GET /api/access/{role} | Autentificat | Matricea informativă a permisiunilor; nu schimbă rolul |

POST/PUT/DELETE necesită autentificare și CSRF. Obține `csrfToken` și `csrfHeader` de la `GET /api/session`, păstrează cookie-ul de sesiune și trimite tokenul în header. UI-ul face acest lucru automat. API-ul acceptă și HTTP Basic.

Demonstrație API executabilă (creează, citește, modifică, șterge un produs temporar și verifică refuzul pentru client):

```powershell
powershell -ExecutionPolicy Bypass -File tools/demo-api.ps1
```

Exemplu de corp pentru POST/PUT:

```json
{
  "name": "Produs prezentare",
  "category": "Lactate",
  "proteinPer100g": 10,
  "fatPer100g": 3,
  "carbsPer100g": 4,
  "caloriesPer100g": 90,
  "recommendedCutGrams": 1000,
  "recommendedBulkGrams": 1500
}
```

## Persistență, threads și sockets

H2 este inclus în dependențe: nu trebuie instalat un server separat. Hibernate creează/actualizează tabelele `product`, `store`, `price_offer`, `food_rescue_offer`, `reservation`, `app_user` și relațiile. Datele persistă în `data/foodwise.mv.db`.

`DatabaseDemoService` execută SQL prin `JdbcTemplate` peste JDBC. Rezervarea actualizează stocul și inserează rândul în aceeași tranzacție. Un lock pesimist împiedică două cereri să cumpere ultima porție simultan.

`CatalogSocketServer` ascultă pe loopback, implicit portul **19090**. Fiecare client este servit de un virtual thread Java 21. Clientul separat folosește `Socket`; protocolul folosește `DataOutputStream.writeUTF` și `DataInputStream.readUTF`, cu comenzile PRODUCTS/PING. Catalogul conține numai date publice.

```powershell
java tools/SocketClient.java
java tools/SocketClient.java 19090 PING
```

Aplicația păstrează funcțiile de mid-term: clase/relatii, interfețele BasketStrategy și PriceComparisonService, List/Set/Map, excepții custom și citire/scriere JSON în `data/preferences.json`. Preferințele sunt comune acestei instalări locale.

## Verificare

`mvn test` folosește o bază H2 în memorie și un port TCP liber; nu resetează baza demo. Testele acoperă fiecare constructor al claselor aplicației, CRUD, autentificare reală, acces pe roluri, validare, expirare, coș în buget, rezervarea ultimei porții, două rezervări concurente și mai mulți clienți TCP.

Datele demo sunt reîmprospătate la pornire dacă au expirat. Rezervările existente sunt păstrate. Prețurile nu provin dintr-un feed live, iar planificatorul scalează cantitățile configurate și nu este un optimizator nutrițional.

## Experiența de food rescue

- Homepage-ul prezintă pachete surpriză, fotografii ilustrative locale, reduceri calculate și stoc real din H2.
- /bags/{id}: detalii, preț, conținut orientativ, instrucțiuni și interval de ridicare.
- /checkout/{id}: păstrează pachetul selectat în timpul autentificării.
- /reservations: cod de ridicare, stare RESERVED/COLLECTED/CANCELLED și expirare calculată. Numără numai pachetele ridicate ca salvate.
- Managerul publică pachete și confirmă ridicarea cu codul clientului. Clientul nu poate confirma singur ridicarea.
- Anularea este permisă până la sfârșitul intervalului. Lock-urile pe rezervare și ofertă previn restabilirea dublă a stocului.
- Nu există plăți online, livrare, hartă/geolocație sau parteneriate reale cu magazinele. Plata la ridicare este regula demo-ului.
- Fotografiile sunt incluse local; interfața funcționează fără internet după build. Surse în docs/image-credits.md.