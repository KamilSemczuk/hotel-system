# Dokumentacja projektu: System zarządzania kliniką

Dokument opisuje **wyłącznie to, co jest w repozytorium**. Moduł .NET, frontend React i logowanie
opisuje rozdział 7. Pisany dla osoby, która zna podstawy Javy, ale nie zna Springa.

Spis treści:

1. [Co to za system](#1-co-to-za-system)
2. [Jak uruchomić](#2-jak-uruchomić)
3. [Drzewo folderów](#3-drzewo-folderów)
4. [Folder po folderze](#4-folder-po-folderze)
5. [Droga żądania krok po kroku](#5-droga-żądania-krok-po-kroku)
6. [Model danych](#6-model-danych)

---

## 1. Co to za system

System do obsługi przychodni: rejestracja pacjentów, lista lekarzy z ich specjalizacjami, gabinety,
cotygodniowy grafik dyżurów lekarzy oraz rezerwowanie i odwoływanie wizyt. Całość to **API** –
program, który nie ma własnych ekranów, tylko odpowiada na żądania HTTP danymi w formacie **JSON**
(tekstowy zapis obiektów, np. `{"imie": "Anna"}`). Docelowo ekrany zrobi aplikacja React, a wrażliwe
dane medyczne (dokumentacja, recepty) obsłuży osobny moduł w ASP.NET Core. Na razie gotowe jest
API w Spring Boot z bazą PostgreSQL; do testowania służy Swagger UI w przeglądarce.

```
  ┌──────────────────────┐        ┌──────────────────────────┐        ┌──────────────────────────┐
  │  React (TypeScript)  │  JSON  │  Spring Boot API         │  HTTP  │  ASP.NET Core API (EDM)  │
  │  frontend            │ ─────► │  spring-api/             │ ─────► │  dotnet-api/             │
  │  GOTOWE (:3000)      │ ◄───── │  GOTOWE (:8080)          │ ◄───── │  GOTOWE                  │
  └──────────────────────┘        └────────────┬─────────────┘        └────────────┬─────────────┘
                                               │                                   │
                                  ┌────────────▼─────────────┐        ┌────────────▼─────────────┐
                                  │ PostgreSQL: baza klinika │        │ PostgreSQL: baza         │
                                  │ GOTOWE (Docker)          │        │ klinika_edm – GOTOWE     │
                                  └──────────────────────────┘        │ (tabela wpis_medyczny)   │
                                                                      └──────────────────────────┘
  Spring Security (logowanie, role PACJENT / LEKARZ / RECEPCJA) – GOTOWE
```

Zasada architektury: React **nigdy** nie łączy się z .NET bezpośrednio – jedyną bramą jest Spring.
Obie bazy działają w tym samym kontenerze PostgreSQL; bazę `klinika_edm` tworzy już skrypt
`db/init/01-baza-edm.sql`, a korzysta z niej moduł .NET.

---

## 2. Jak uruchomić

**Docker** to program, który uruchamia aplikacje w **kontenerach** – odizolowanych „pudełkach”
z gotowym systemem i programami, więc nie trzeba niczego instalować ręcznie (jak gotowy zestaw
klocków zamiast kupowania każdego klocka osobno). **Docker Desktop** to wersja Dockera na Windows;
musi być włączony, zanim wpiszesz którekolwiek polecenie `docker`.

### Tryb pokazowy – całość jednym poleceniem

W katalogu głównym repozytorium:

```
docker compose up -d --build
```

- `up` – uruchom usługi opisane w `docker-compose.yml` (bazę i Springa),
- `-d` – w tle (terminal od razu jest wolny),
- `--build` – zbuduj od nowa obraz Springa z aktualnego kodu.

Po ok. 15–30 sekundach (pierwszy raz kilka minut) w przeglądarce działa http://localhost:8080.

### Tryb deweloperski – na co dzień, przy pisaniu kodu

W Dockerze tylko baza, a Spring uruchamiany z VS Code (szybszy restart i możliwość debugowania):

```
docker compose up -d postgres          # tylko baza
docker compose stop spring-api         # jeśli działa kontener Springa – zwalnia port 8080
cd spring-api
./mvnw spring-boot:run                 # Git Bash
.\mvnw.cmd spring-boot:run             # PowerShell
```

`mvnw` (Maven Wrapper) to skrypt, który sam pobiera właściwą wersję **Mavena** – narzędzia, które
kompiluje kod Javy i ściąga potrzebne biblioteki. Dzięki niemu Maven nie musi być zainstalowany.

Inne przydatne polecenia (w katalogu `spring-api`):

```
./mvnw -q compile      # sama kompilacja – szybkie sprawdzenie, czy kod się buduje
./mvnw -q test         # testy (wymagają działającej bazy z Dockera)
```

### Adresy

| Co | Adres |
|---|---|
| Swagger UI – lista endpointów do klikania | http://localhost:8080 (przekierowuje na `/swagger-ui.html`) |
| Opis API w formacie OpenAPI (JSON) | http://localhost:8080/v3/api-docs |
| Baza PostgreSQL | `localhost:5432`, baza `klinika`, użytkownik `klinika_app`, hasło `Klinika123!` (tylko deweloperskie) |

Oba porty są wystawione tylko na `127.0.0.1`, czyli dostępne wyłącznie z tego komputera, a nie z sieci.

### Zatrzymanie i reset danych

```
docker compose stop        # zatrzymuje kontenery, dane zostają
docker compose down -v     # usuwa kontenery ORAZ wolumen z danymi – baza będzie pusta
```

**Wolumen** to miejsce na dysku zarządzane przez Dockera, w którym baza trzyma swoje pliki; przeżywa
usunięcie kontenera, ale `-v` kasuje go na stałe. Po resecie tabele odtworzy Hibernate przy następnym
starcie Springa, a bazę `klinika_edm` – skrypt z `db/init`.

### Najczęstsze problemy

| Objaw | Przyczyna | Co zrobić |
|---|---|---|
| Polecenia `docker` kończą się błędem połączenia z silnikiem Dockera | Docker Desktop nie jest włączony | Uruchom Docker Desktop, poczekaj, aż pokaże, że silnik działa, i powtórz polecenie. |
| Spring nie startuje: port 8080 jest zajęty | Działa już drugi Spring – kontener `klinika-spring-api` albo uruchomiony z VS Code | Wybierz jeden: `docker compose stop spring-api` albo zatrzymaj Springa w VS Code. |
| Kontener `klinika-postgres` nie startuje: port 5432 zajęty | Na komputerze działa inny, lokalnie zainstalowany PostgreSQL | Zatrzymaj lokalną usługę PostgreSQL w Windows. |
| Żądanie z polskimi znakami wysłane `curl` z Git Basha kończy się 400 | Git Bash nie wysyła tekstu w kodowaniu UTF-8 | Wyślij treść z pliku: `curl --data-binary @plik.json ...` albo użyj Swagger UI. |
| Test `contextLoads` nie przechodzi | Test uruchamia całą aplikację, więc potrzebuje bazy | Najpierw `docker compose up -d postgres`. |

---

## 3. Drzewo folderów

Drzewo aktualnego folderu projektu. Pominięte: `.git/` (historia Gita) oraz foldery tworzone automatycznie
przy budowaniu: `spring-api/target/`, `react-frontend/node_modules/`, `dotnet-api/bin/` i `obj/`.

```
Klinika/                                   <- katalog główny
├── README.md                              <- krótki opis i uruchomienie jednym poleceniem (jest na GitHubie)
├── DOKUMENTACJA.md, INSTRUKCJA.md,        <- notatki lokalne – NIE trafiają na GitHub (.gitignore)
│   PLIKI.md, POKAZ.md, CLAUDE.md
├── docker-compose.yml                     <- 4 kontenery: PostgreSQL, Spring API, .NET API, React
├── .gitignore                             <- czego Git nie śledzi (wyniki kompilacji, notatki lokalne)
├── .vscode/                               <- polecane rozszerzenia i ustawienia VS Code
├── db/init/01-baza-edm.sql                <- przy pierwszym starcie tworzy bazę klinika_edm dla .NET
│
├── spring-api/                            <- GŁÓWNE API (Java, Spring Boot)
│   ├── pom.xml                            <- Maven: wersje i biblioteki
│   ├── mvnw, mvnw.cmd, .mvn/wrapper/      <- Maven Wrapper (pobiera Mavena sam)
│   ├── Dockerfile, .dockerignore          <- przepis na obraz kontenera
│   └── src/
│       ├── main/java/uni/opole/pl/klinika/
│       │   ├── KlinikaApiApplication.java <- punkt startowy (main)
│       │   ├── model/        (8 plików)   <- encje = tabele w bazie
│       │   ├── repository/   (6)          <- dostęp do bazy (Spring Data JPA)
│       │   ├── dto/          (21)         <- obiekty wejścia/wyjścia API
│       │   ├── mapper/       (6)          <- zamiana encja <-> DTO
│       │   ├── service/      (9)          <- logika biznesowa, transakcje, klasa generyczna
│       │   ├── controller/   (8)          <- obsługa HTTP (bez logiki)
│       │   ├── client/       (1)          <- EdmClient – zapytania HTTP do modułu .NET
│       │   ├── config/       (4)          <- Security, RestClient, Swagger, dane demo
│       │   └── exception/    (4)          <- wyjątki + zamiana na odpowiedzi HTTP
│       ├── main/resources/application.properties  <- konfiguracja (baza, adres .NET, Swagger)
│       └── test/.../KlinikaApiApplicationTests.java <- test: czy aplikacja startuje
│
├── dotnet-api/                            <- DRUGIE API (C#, ASP.NET Core) – dokumentacja medyczna
│   ├── Program.cs                         <- cały moduł: endpointy /medical-records i /prescriptions
│   ├── WpisMedyczny.cs                    <- encja: wpis w dokumentacji
│   ├── EdmDbContext.cs                    <- połączenie z bazą klinika_edm (Entity Framework)
│   ├── appsettings.json                   <- adres bazy i port
│   ├── KlinikaEdm.csproj                  <- lista bibliotek (odpowiednik pom.xml)
│   └── Dockerfile
│
└── react-frontend/                        <- FRONTEND (React + TypeScript + axios)
    ├── package.json, package-lock.json    <- biblioteki (odpowiednik pom.xml)
    ├── vite.config.ts                     <- serwer deweloperski + przekierowanie /api do Springa
    ├── nginx.conf                         <- w Dockerze: serwuje front i przekazuje /api do Springa
    ├── index.html, tsconfig.json, Dockerfile
    └── src/
        ├── main.tsx, App.tsx              <- start aplikacji i wybór panelu po roli
        ├── api.ts                         <- jedyne miejsce, które rozmawia z backendem (axios)
        ├── typy.ts                        <- typy danych = lustro DTO z Javy
        ├── Logowanie.tsx                  <- ekran logowania
        ├── PanelRecepcji.tsx, PanelLekarza.tsx, PanelPacjenta.tsx  <- panele trzech ról
        ├── RezerwacjaWizyty.tsx, ListaWizyt.tsx                   <- wspólne komponenty
        └── style.css
```

Szczegółowy opis pakietów Springa jest w rozdziale 4, a modułu .NET, Reacta i logowania – w rozdziale 7.

---

## 4. Folder po folderze

### Jak to się łączy – najpierw obrazek

```
przeglądarka ──JSON──► Controller ──DTO──► Service ──encja──► Repository ──SQL──► baza
  (klient)               (kelner)            (kucharz)  │        (spiżarnia)
                                                     Mapper
                                              (przekłada danie
                                               z garnka na talerz)
```

Restauracja: klient (przeglądarka) zamawia u **kelnera** (kontroler). Kelner nie gotuje – przekazuje
zamówienie **kucharzowi** (serwis), który zna przepisy (reguły biznesowe). Kucharz bierze składniki
ze **spiżarni** (repozytorium → baza). Gotowe danie trafia na talerz (DTO) – klient nigdy nie dostaje
garnka (encji).

Kilka pojęć używanych dalej:

- **Spring** – biblioteka, która sama tworzy obiekty aplikacji i łączy je ze sobą; **Spring Boot** to
  Spring z gotową konfiguracją, uruchamiany jednym poleceniem.
- **Bean** – obiekt, który utworzył Spring i którym zarządza (jeden na całą aplikację).
- **Adnotacja** – znacznik zaczynający się od `@` (np. `@Service`), który mówi Springowi, co zrobić
  z klasą, polem lub metodą.
- **Wstrzykiwanie przez konstruktor** – klasa wypisuje potrzebne obiekty jako parametry konstruktora,
  a Spring sam je podaje przy tworzeniu (jak kucharz, który dostaje narzędzia przy przyjęciu do pracy).
- **Endpoint** – adres + metoda HTTP, na które API odpowiada, np. `GET /api/patients`.

### 4.1. `KlinikaApiApplication.java` – punkt startowy

Zawiera metodę `main`, od której zaczyna się program. Adnotacja `@SpringBootApplication` każe
Springowi przeszukać ten pakiet i wszystkie podpakiety, znaleźć klasy z adnotacjami
(`@RestController`, `@Service`, `@Component`...) i utworzyć z nich beany. Dlatego cały kod leży
w podpakietach `uni.opole.pl.klinika.*`. `SpringApplication.run(...)` uruchamia wbudowany serwer
**Tomcat** (program przyjmujący połączenia HTTP) na porcie 8080.

### 4.2. `model/` – encje

**Po co jest ten folder.** **Encja** to zwykła klasa Javy, której obiekty odpowiadają wierszom tabeli
w bazie (klasa `Pacjent` ↔ tabela `pacjent`, pole `pesel` ↔ kolumna `pesel`). Zamianą obiektów na
wiersze i z powrotem zajmuje się **Hibernate** – biblioteka **ORM** (Object-Relational Mapping),
czyli tłumacz między światem obiektów Javy a światem tabel SQL. To jest „spiżarnia” od środka –
opis tego, co i jak jest przechowywane.

| Plik | Co robi |
|---|---|
| `Osoba.java` | Klasa abstrakcyjna ze wspólnymi polami `id`, `imie`, `nazwisko`, `email`, `telefon`; `@MappedSuperclass`, więc nie ma własnej tabeli (wyjaśnienie w rozdziale 6). |
| `Pacjent.java` | Pacjent (tabela `pacjent`): dziedziczy z `Osoba`, dodaje `pesel`, `dataUrodzenia` i `dataRejestracji` ustawianą automatycznie metodą `@PrePersist` tuż przed zapisem. |
| `Lekarz.java` | Lekarz (tabela `lekarz`): dziedziczy z `Osoba`, dodaje `numerPwz` i zbiór `specjalizacje` (relacja wiele-do-wielu przez tabelę `lekarz_specjalizacja`). |
| `Specjalizacja.java` | Słownik specjalizacji (tabela `specjalizacja`) z unikalną `nazwa`. |
| `Gabinet.java` | Gabinet (tabela `gabinet`): `numer` (tekst, bo bywa „12A”), `pietro`, `opis`. |
| `DostepnoscLekarza.java` | Jeden dyżur w cotygodniowym grafiku (tabela `dostepnosc_lekarza`): lekarz, gabinet, dzień tygodnia, godziny od–do. |
| `Wizyta.java` | Wizyta (tabela `wizyta`): pacjent, lekarz, gabinet, początek, koniec, status, diagnoza, notatki i `wersja` z adnotacją `@Version`; nowa wizyta zawsze ma status `ZAPLANOWANA`. |
| `StatusWizyty.java` | Enum (stała lista wartości): `ZAPLANOWANA`, `ZAKONCZONA`, `ODWOLANA`. |

**Zasady w tym folderze:**

- Każda encja ma `@Entity` (klasa = tabela) i `@Table(name = "...")` z nazwą małymi literami
  w stylu `snake_case` (słowa rozdzielone podkreślnikiem), bo tak PostgreSQL traktuje nazwy.
- `@Id` + `@GeneratedValue(IDENTITY)` – klucz główny (`id`) nadaje baza, dlatego nie ma metody `setId`.
- Relacje `@ManyToOne` mają `fetch = LAZY` – powiązany obiekt (np. lekarz wizyty) jest dociągany
  z bazy dopiero przy pierwszym użyciu, a nie zawsze (jak książka zamówiona z magazynu dopiero wtedy,
  gdy ktoś chce ją przeczytać).
- `@Enumerated(EnumType.STRING)` – enum zapisuje się w bazie jako tekst (`"MONDAY"`, `"ODWOLANA"`).
- Długi tekst przez `@Column(length = ...)`, nigdy przez `@Lob` (w PostgreSQL `@Lob` daje kłopotliwy typ `oid`).
- Każda encja ma konstruktor bez parametrów (`protected`, wymagany przez Hibernate) i publiczny
  konstruktor dla mappera. Gettery i settery są pisane ręcznie, bez Lomboka.
- Relacje są jednokierunkowe: np. `Wizyta` zna swojego pacjenta, ale `Pacjent` nie trzyma listy wizyt –
  taką listę pobiera repozytorium.
- `@Version` w `Wizyta` – **blokowanie optymistyczne**: Hibernate przy każdym zapisie sprawdza, czy
  nikt inny nie zmienił wiersza w międzyczasie; jeśli zmienił, zapis kończy się błędem (409) zamiast
  po cichu nadpisać cudzą zmianę.

### 4.3. `repository/` – dostęp do bazy

**Po co jest ten folder.** Repozytorium to „spiżarnia” – jedyne miejsce, które rozmawia z bazą.
Każde repozytorium to **interfejs** (same nagłówki metod, bez ciała) dziedziczący po
`JpaRepository<Encja, Long>`. Implementację pisze za nas **Spring Data JPA** przy starcie aplikacji:
dostajemy od razu `save`, `findById`, `findAll`, `delete`, a z nazwy metody typu `existsByEmail`
Spring sam buduje zapytanie SQL (`... WHERE email = ?`).

| Plik | Co robi |
|---|---|
| `PacjentRepository.java` | Sprawdzenia unikalności: `existsByEmail`, `existsByPesel` oraz wersje `...AndIdNot` do aktualizacji (pacjent nie koliduje sam ze sobą). |
| `LekarzRepository.java` | `findAll` i `findBySpecjalizacjeNazwa` z `@EntityGraph` (lekarze ze specjalizacjami jednym zapytaniem), sprawdzenia unikalności emaila i PWZ, `existsBySpecjalizacjeId`. |
| `SpecjalizacjaRepository.java` | `existsByNazwa`, `existsByNazwaAndIdNot`. |
| `GabinetRepository.java` | `existsByNumer`, `existsByNumerAndIdNot`. |
| `DostepnoscLekarzaRepository.java` | Grafik lekarza (`findByLekarzId`), dyżur obejmujący termin wizyty (`znajdzDyzurObejmujacy`), kolizje dyżurów lekarza i gabinetu; w komentarzu rysunek warunku nachodzenia przedziałów. |
| `WizytaRepository.java` | Harmonogram lekarza i historia pacjenta (z `@EntityGraph`), kolizje zaplanowanych wizyt lekarza i pacjenta, sprawdzenia `existsBy...Id` blokujące usuwanie. |

**Zasady w tym folderze:**

- Repozytorium woła **tylko serwis** – nigdy kontroler ani mapper.
- Zapytania, których nie da się wyrazić nazwą metody, są pisane ręcznie w `@Query` w języku **JPQL** –
  przypomina SQL, ale operuje na klasach i polach Javy (`Wizyta w`, `w.lekarz.id`), a nie na tabelach.
- **Problem N+1**: pobranie listy 50 lekarzy to 1 zapytanie, a potem po 1 zapytaniu o specjalizacje
  każdego z nich – razem 51. `@EntityGraph(attributePaths = "specjalizacje")` każe pobrać specjalizacje
  od razu (JOIN), więc całość przychodzi jednym zapytaniem.
- Warunek nachodzenia dwóch przedziałów czasu (dyżury, wizyty):
  `noweOd < istniejaceDo AND noweDo > istniejaceOd`. Przedziały, które tylko się stykają
  (9:00–9:30 i 9:30–10:00), nie kolidują.

### 4.4. `dto/` – obiekty wejścia i wyjścia API

**Po co jest ten folder.** **DTO** (Data Transfer Object) to obiekt, który tylko przenosi dane między
przeglądarką a aplikacją – to „talerz”, na którym podajemy danie, zamiast dawać klientowi cały garnek
(encję). Wszystkie DTO są **rekordami** (`record`) – to wbudowany w Javę skrót na niezmienną klasę,
w której kompilator sam generuje konstruktor, gettery (`imie()`), `equals` i `toString`. `...Request`
to dane przychodzące (JSON z przeglądarki), `...Response` to dane wysyłane z powrotem.

| Plik | Co robi |
|---|---|
| `PacjentRequest.java` | Dane rejestracji/aktualizacji pacjenta z walidacją (`@NotBlank`, `@Email`, PESEL = 11 cyfr, data urodzenia w przeszłości). |
| `PacjentResponse.java` | Dane pacjenta wysyłane do klienta (z `id` i `dataRejestracji`). |
| `LekarzRequest.java` | Dane lekarza z walidacją (PWZ = 7 cyfr) i listą `specjalizacjeIds` – co najmniej jedno id. |
| `LekarzResponse.java` | Dane lekarza z listą specjalizacji jako obiekty `{id, nazwa}`. |
| `SpecjalizacjaRequest.java` | Nazwa specjalizacji (wymagana, max 100 znaków). |
| `SpecjalizacjaResponse.java` | `{id, nazwa}` – używane samodzielnie i wewnątrz `LekarzResponse`. |
| `GabinetRequest.java` | Numer (wymagany, max 10 znaków), piętro (wymagane), opis (opcjonalny). |
| `GabinetResponse.java` | Pełne dane gabinetu. |
| `GabinetSkrotResponse.java` | Skrót gabinetu `{id, numer}` wewnątrz dyżuru i wizyty. |
| `OsobaSkrotResponse.java` | Skrót osoby `{id, imie, nazwisko}` – pacjent i lekarz wewnątrz wizyty. |
| `DostepnoscRequest.java` | Nowy dyżur: dzień tygodnia, godziny, `gabinetId`; metoda `isGodzinyPoprawne` sprawdza, że początek jest przed końcem. |
| `DostepnoscResponse.java` | Dyżur wysyłany do klienta (z `lekarzId` i skrótem gabinetu). |
| `WizytaRequest.java` | Rezerwacja: `pacjentId`, `lekarzId`, `poczatek` (w przyszłości), `koniec`; metody `isKoniecPoPoczatku` i `isTenSamDzien`. |
| `WizytaResponse.java` | Wizyta ze skrótami pacjenta, lekarza i gabinetu, godzinami, statusem i diagnozą. |

**Zasady w tym folderze:**

- Kontroler przyjmuje i zwraca **tylko DTO**, nigdy encję. Powody: sami decydujemy, które pola wychodzą
  na zewnątrz; nie ma nieskończonej pętli przy zamianie powiązanych obiektów na JSON; nie ma błędu
  `LazyInitializationException` (próba dociągnięcia relacji LAZY po zamknięciu połączenia z bazą).
- Walidacja wejścia to adnotacje **jakarta.validation** na polach `...Request` (`@NotBlank` – niepuste,
  `@Size` – długość, `@Pattern` – wyrażenie regularne, `@Future`/`@Past` – data w przyszłości/przeszłości).
  Limity `@Size` odpowiadają długościom kolumn w bazie.
- Reguły obejmujące kilka pól naraz to metody `is...()` z `@AssertTrue` (walidator woła je i zgłasza
  błąd, gdy zwrócą `false`) oraz `@JsonIgnore`, żeby nie pojawiły się w JSON-ie jako pole.
- Reguły zależne od stanu bazy (zajęty email, kolizja terminu) **nie** należą do DTO – sprawdza je serwis.

### 4.5. `mapper/` – zamiana encja ↔ DTO

**Po co jest ten folder.** Mapper przepisuje dane z encji do DTO i odwrotnie – to pomocnik kuchenny,
który przekłada danie z garnka na talerz, ale niczego nie gotuje. Każdy mapper to klasa z adnotacją
`@Component` (Spring tworzy z niej bean), pisana ręcznie, żeby każde przypisanie pola było widoczne.

| Plik | Co robi |
|---|---|
| `PacjentMapper.java` | `toResponse`, `toSkrotResponse` (do wizyty), `toEntity`, `updateEntity` (nadpisanie pól przy PUT). |
| `LekarzMapper.java` | Jak wyżej; specjalizacje w odpowiedzi sortuje po nazwie, a przy aktualizacji podmienia zawartość zbioru (`clear` + `addAll`). |
| `SpecjalizacjaMapper.java` | `toResponse`, `toEntity`, `updateEntity`. |
| `GabinetMapper.java` | `toResponse`, `toSkrotResponse`, `toEntity`, `updateEntity`. |
| `DostepnoscMapper.java` | `toResponse`, `toEntity(request, lekarz, gabinet)`. |
| `WizytaMapper.java` | `toResponse` (składa skróty z trzech innych mapperów), `toEntity(request, pacjent, lekarz, gabinet)`. |

**Zasady w tym folderze:**

- Mapper **tylko przepisuje pola**: nie woła repozytoriów i nie zawiera reguł biznesowych.
- Jeśli do zbudowania encji potrzebna jest inna encja (np. lekarz do wizyty), pobiera ją serwis
  i przekazuje mapperowi jako parametr.
- Mapper woła wyłącznie serwis (oraz inne mappery). Nazwy metod w kodzie to `toResponse` / `toEntity` /
  `updateEntity`.

### 4.6. `service/` – logika biznesowa

**Po co jest ten folder.** Serwis to „kucharz”: zna przepisy, czyli **reguły biznesowe** (np. „nie można
usunąć pacjenta, który ma wizyty”, „lekarz nie może mieć dwóch wizyt naraz”). Przyjmuje DTO od kontrolera,
pobiera encje z repozytoriów, sprawdza reguły, zapisuje zmiany i oddaje DTO. Każda publiczna metoda działa
w **transakcji** – grupie operacji na bazie, która wykonuje się w całości albo wcale (jak przelew bankowy:
pieniądze nie mogą zniknąć z jednego konta, nie pojawiając się na drugim).

| Plik | Co robi |
|---|---|
| `BazowySerwisCrud.java` | Klasa **generyczna** `BazowySerwisCrud<E, RES>` (E – typ encji, RES – typ odpowiedzi): wspólne `pobierzWszystkich()`, `pobierz(id)` i `znajdzLubRzuc(id)` (404); podklasa dopisuje tylko `naResponse`. |
| `PacjentService.java` | Dziedziczy z bazowej; `utworz` (unikalny email i PESEL), `aktualizuj`, `usun` (nie, gdy pacjent ma wizyty). |
| `LekarzService.java` | Dziedziczy z bazowej; `pobierzWszystkich(specjalizacja)` z opcjonalnym filtrem, `utworz`/`aktualizuj` (unikalny email i PWZ, wszystkie specjalizacje muszą istnieć), `usun` (nie, gdy ma wizyty lub grafik). |
| `SpecjalizacjaService.java` | Dziedziczy z bazowej; unikalna nazwa, nie można usunąć specjalizacji przypisanej do lekarza. |
| `GabinetService.java` | Dziedziczy z bazowej; unikalny numer, nie można usunąć gabinetu użytego w wizycie lub grafiku. |
| `DostepnoscService.java` | `pobierzGrafik` (posortowany pn → nd), `utworz` (bez nachodzących dyżurów lekarza i gabinetu), `usun`. |
| `WizytaService.java` | `zarezerwuj` (reguły kolizji – rozdział 5b), `pobierz`, `pobierzHarmonogramLekarza`, `pobierzHistoriePacjenta`, `odwolaj` (tylko wizyta ZAPLANOWANA). |

**Zasady w tym folderze:**

- Na zewnątrz (do kontrolera) tylko DTO i proste typy (`Long id`); encje nie wychodzą poza serwis.
- Każda metoda zapisująca ma `@Transactional`, każda tylko czytająca `@Transactional(readOnly = true)`.
  Spring otacza serwis **proxy** – niewidocznym pośrednikiem, który przed metodą otwiera transakcję,
  a po niej robi **commit** (zatwierdzenie) albo, przy wyjątku `RuntimeException`, **rollback** (cofnięcie).
- Powiązane operacje (sprawdzenie + zapis) są w jednej metodzie, więc w jednej transakcji. Metody
  `@Transactional` nie wołają innych metod `@Transactional` tej samej klasy (takie wywołanie omija proxy).
- Przy aktualizacji nie ma `save()`: encja pobrana w transakcji jest „pilnowana” przez Hibernate, który
  przy commicie sam wysyła UPDATE zmienionych pól (**dirty checking**).
- Złamanie reguły = rzucenie własnego wyjątku (`KonfliktException`, `NieZnalezionoException`...); serwis
  nie buduje odpowiedzi HTTP.
- Klasa bazowa jest tylko dla prostych encji CRUD (**CRUD** – Create, Read, Update, Delete: tworzenie,
  odczyt, zmiana, usuwanie). `WizytaService` i `DostepnoscService` po niej nie dziedziczą, bo mają inne
  operacje (rezerwacja, odwołanie, grafik).
- Wywołania modułu .NET są wyłącznie w serwisach (`DokumentacjaService`) – patrz rozdział 7.

### 4.7. `controller/` – obsługa HTTP

**Po co jest ten folder.** Kontroler to „kelner”: przyjmuje zamówienie (żądanie HTTP), sprawdza, czy jest
czytelne (walidacja), przekazuje je kucharzowi (jedna metoda serwisu) i podaje gotowe danie (DTO zamienione
na JSON). Sam niczego nie gotuje. Klasy mają `@RestController` – wynik każdej metody Spring zamienia na JSON.

| Plik | Co robi |
|---|---|
| `PacjentController.java` | Endpointy `/api/patients`. |
| `LekarzController.java` | Endpointy `/api/doctors` (lista z opcjonalnym `?specjalizacja=`). |
| `SpecjalizacjaController.java` | Endpointy `/api/specializations`. |
| `GabinetController.java` | Endpointy `/api/rooms`. |
| `DostepnoscController.java` | Grafik: `/api/doctors/{lekarzId}/availability` i `/api/availability/{id}`. |
| `WizytaController.java` | Wizyty: `/api/appointments...`, harmonogram lekarza, historia pacjenta. |

Wszystkie endpointy (z kodu kontrolerów):

| Metoda i ścieżka | Co robi | Sukces |
|---|---|---|
| `GET /api/patients` | lista pacjentów | 200 |
| `GET /api/patients/{id}` | jeden pacjent | 200 |
| `POST /api/patients` | rejestracja pacjenta | 201 |
| `PUT /api/patients/{id}` | aktualizacja pacjenta | 200 |
| `DELETE /api/patients/{id}` | usunięcie pacjenta | 204 |
| `GET /api/doctors` (opcjonalnie `?specjalizacja=Kardiologia`) | lista lekarzy | 200 |
| `GET /api/doctors/{id}` | jeden lekarz | 200 |
| `POST /api/doctors` | nowy lekarz | 201 |
| `PUT /api/doctors/{id}` | aktualizacja lekarza | 200 |
| `DELETE /api/doctors/{id}` | usunięcie lekarza | 204 |
| `GET /api/specializations` | lista specjalizacji | 200 |
| `GET /api/specializations/{id}` | jedna specjalizacja | 200 |
| `POST /api/specializations` | nowa specjalizacja | 201 |
| `PUT /api/specializations/{id}` | zmiana nazwy | 200 |
| `DELETE /api/specializations/{id}` | usunięcie | 204 |
| `GET /api/rooms` | lista gabinetów | 200 |
| `GET /api/rooms/{id}` | jeden gabinet | 200 |
| `POST /api/rooms` | nowy gabinet | 201 |
| `PUT /api/rooms/{id}` | aktualizacja gabinetu | 200 |
| `DELETE /api/rooms/{id}` | usunięcie gabinetu | 204 |
| `GET /api/doctors/{lekarzId}/availability` | grafik lekarza | 200 |
| `POST /api/doctors/{lekarzId}/availability` | nowy dyżur | 201 |
| `DELETE /api/availability/{id}` | usunięcie dyżuru | 204 |
| `POST /api/appointments` | rezerwacja wizyty | 201 |
| `GET /api/appointments/{id}` | jedna wizyta | 200 |
| `GET /api/doctors/{lekarzId}/appointments?od=...&do=...` | harmonogram lekarza (daty w formacie `2026-10-26T08:00:00`) | 200 |
| `GET /api/patients/{pacjentId}/appointments` | historia wizyt pacjenta | 200 |
| `POST /api/appointments/{id}/cancel` | odwołanie wizyty (bez treści żądania) | 200 |

**Zasady w tym folderze:**

- Kontroler wstrzykuje **tylko serwisy** – żadnych repozytoriów, mapperów ani klientów .NET.
- Każda metoda ma 1–2 linijki: wywołuje **jedną** metodę serwisu i zwraca jej wynik.
- Bez `if`/`else`, pętli, obliczeń i `try/catch` – błędy obsługuje `GlobalnyHandlerBledow`.
- Adnotacje: `@GetMapping`/`@PostMapping`/`@PutMapping`/`@DeleteMapping` – która metoda HTTP i ścieżka;
  `@PathVariable` – wartość z adresu (np. `{id}`); `@RequestParam` – parametr po `?`; `@RequestBody` –
  JSON z treści żądania zamieniany na DTO; `@Valid` – uruchom walidację DTO; `@ResponseStatus` – kod
  HTTP przy sukcesie (np. 201 Created).

### 4.8. `exception/` – błędy

**Po co jest ten folder.** Gdy serwis wykryje problem, rzuca wyjątek, a jedna klasa – `GlobalnyHandlerBledow` –
zamienia go na odpowiedź HTTP z właściwym kodem. To jak recepcja reklamacji: kucharz nie wychodzi do
klienta tłumaczyć się z każdego problemu, tylko zgłasza go w jednym miejscu, które zawsze odpowiada
w ten sam sposób.

| Plik | Co robi |
|---|---|
| `NieZnalezionoException.java` | Szukany obiekt nie istnieje → 404 Not Found. |
| `KonfliktException.java` | Operacja koliduje ze stanem danych (zajęty email, kolizja terminu, pacjent z wizytami) → 409 Conflict. |
| `NieprawidloweDaneException.java` | Niepoprawne dane, których nie da się sprawdzić adnotacją (np. `od` po `do` w harmonogramie) → 400 Bad Request. |
| `GlobalnyHandlerBledow.java` | `@RestControllerAdvice` – metody z `@ExceptionHandler` łapią wyjątki z każdego kontrolera i zwracają **ProblemDetail**. |

`GlobalnyHandlerBledow` obsługuje sześć wyjątków:

| Wyjątek | Kod | Kiedy |
|---|---|---|
| `NieZnalezionoException` | 404 | brak obiektu o podanym id |
| `KonfliktException` | 409 | złamana reguła biznesowa |
| `NieprawidloweDaneException` | 400 | błędne dane wykryte w serwisie |
| `MethodArgumentNotValidException` | 400 | nieudana walidacja `@Valid`; odpowiedź ma dodatkowo mapę `bledy` (pole → komunikat) |
| `DataIntegrityViolationException` | 409 | baza odrzuciła zapis (UNIQUE, klucz obcy) – siatka bezpieczeństwa za sprawdzeniami w serwisie |
| `ObjectOptimisticLockingFailureException` | 409 | konflikt `@Version` – ktoś zapisał wizytę w międzyczasie |

**ProblemDetail** to standardowy format błędu w API (RFC 9457) wbudowany w Springa: `title` (krótki tytuł),
`status` (kod HTTP), `detail` (opis po polsku), `instance` (adres żądania). Przykład prawdziwej odpowiedzi:

```json
{"detail":"Pacjent z adresem e-mail anna@example.com już istnieje","instance":"/api/patients",
 "status":409,"title":"Konflikt danych"}
```

**Zasady w tym folderze:**

- Nasze wyjątki dziedziczą po `RuntimeException` – nie trzeba pisać `throws`, a `@Transactional` przy nich
  automatycznie robi rollback.
- Błędy zgłaszane przez sam Spring, których handler nie obsługuje (np. 405 – zła metoda HTTP, 400 – tekst
  zamiast liczby w `{id}`), mają domyślny format Spring Boota (`timestamp`, `status`, `error`, `path`),
  a nie ProblemDetail.

### 4.9. `src/main/resources/application.properties` – konfiguracja

Plik w formacie `klucz=wartość`, czytany przy starcie. Zapis `${ZMIENNA:domyślna}` znaczy: „weź zmienną
środowiskową ZMIENNA, a jeśli jej nie ma – wartość po dwukropku” (dzięki temu kontener Dockera może podać
inny adres bazy niż komputer programisty).

| Ustawienie | Co znaczy |
|---|---|
| `spring.application.name=klinika-api` | Nazwa aplikacji widoczna w logach. |
| `server.port=8080` | Port, na którym API przyjmuje żądania. |
| `spring.datasource.url=${DB_URL:jdbc:postgresql://localhost:5432/klinika}` | Adres bazy; w Dockerze `DB_URL` podaje `docker-compose.yml`. |
| `spring.datasource.username=${DB_USER:klinika_app}` | Użytkownik bazy. |
| `spring.datasource.password=${DB_PASSWORD:Klinika123!}` | Hasło bazy (domyślne tylko deweloperskie). |
| `spring.jpa.hibernate.ddl-auto=update` | Hibernate przy starcie tworzy brakujące tabele i kolumny na podstawie encji (nie usuwa istniejących). |
| `spring.jpa.show-sql=true` | Każde zapytanie SQL wysłane do bazy pojawia się w konsoli. |
| `spring.jpa.properties.hibernate.format_sql=true` | Te zapytania są ładnie sformatowane (wcięcia, nowe linie). |
| `spring.jpa.open-in-view=false` | Połączenie z bazą jest zamykane razem z transakcją serwisu, a nie trzymane do końca odpowiedzi HTTP; relacje LAZY trzeba więc odczytać w serwisie. |
| `springdoc.swagger-ui.use-root-path=true` | Adres główny http://localhost:8080 przekierowuje na Swagger UI. |

### 4.10. `src/test` – testy

Jest jeden test: `KlinikaApiApplicationTests.contextLoads()`. Adnotacja `@SpringBootTest` uruchamia całą
aplikację (wszystkie beany i połączenie z bazą), a pusta metoda sprawdza tylko, że start się udał – czyli
że konfiguracja, encje i zapytania JPQL są poprawne. Test wymaga działającej bazy (`docker compose up -d postgres`),
dlatego przy budowaniu obrazu Dockera testy są pomijane.

### 4.11. `pom.xml` – zależności Mavena

**Zależność** to gotowa biblioteka pobierana przez Mavena z internetu. **Starter** Spring Boota to paczka,
która jednym wpisem dociąga cały zestaw bibliotek do jednego zadania.

| Element | Po co |
|---|---|
| `parent: spring-boot-starter-parent 4.0.9` | Wspólna konfiguracja Spring Boota 4.0.9 – ustala zgodne wersje wszystkich bibliotek Springa. |
| `java.version = 17` | Kod jest kompilowany dla Javy 17. |
| `spring-boot-starter-data-jpa` | JPA + Hibernate + Spring Data – encje, repozytoria, transakcje. |
| `spring-boot-starter-validation` | Walidacja adnotacjami `@NotBlank`, `@Email`, `@Valid`... |
| `spring-boot-starter-webmvc` | Kontrolery REST, zamiana JSON ↔ obiekty (Jackson), wbudowany serwer Tomcat. |
| `springdoc-openapi-starter-webmvc-ui 3.0.3` | Generuje opis API z kontrolerów i interfejs Swagger UI; wersja wpisana ręcznie, bo Spring Boot jej nie ustala. |
| `spring-boot-devtools` (runtime, optional) | Automatyczny restart aplikacji po zmianie kodu przy uruchamianiu z VS Code; plugin Spring Boota nie pakuje go do pliku JAR, więc nie ma go w obrazie Dockera. |
| `postgresql` (runtime) | Sterownik JDBC – „tłumacz”, przez którego Java rozmawia z bazą PostgreSQL. |
| `spring-boot-starter-data-jpa-test` (test) | Narzędzia do testów warstwy bazy danych. |
| `spring-boot-starter-validation-test` (test) | Narzędzia do testów walidacji. |
| `spring-boot-starter-webmvc-test` (test) | Narzędzia do testów kontrolerów (JUnit, MockMvc). |
| `spring-boot-maven-plugin` | Pakuje aplikację w jeden uruchamialny plik JAR i obsługuje `./mvnw spring-boot:run`. |

Puste elementy `<licenses>`, `<developers>`, `<scm>` dodał generator projektu (Spring Initializr), żeby nie
dziedziczyć tych danych z pliku nadrzędnego.

### 4.12. `Dockerfile` i `.dockerignore`

**Obraz** Dockera to gotowy „szablon” kontenera (system + Java + nasza aplikacja); kontener to uruchomiony obraz.
`Dockerfile` to przepis na obraz, wykonywany w dwóch etapach (**multi-stage build**):

1. **Etap `build`** (`eclipse-temurin:17-jdk` – pełna Java z kompilatorem): kopiuje `.mvn/`, `mvnw`, `pom.xml`
   i `src/`, usuwa windowsowe końce linii z `mvnw` (`sed`), pobiera biblioteki i buduje plik JAR
   (`./mvnw -q -DskipTests package`). `--mount=type=cache` zachowuje pobrane biblioteki między buildami,
   a `-DskipTests` pomija testy, bo podczas budowania nie ma bazy.
2. **Etap końcowy** (`eclipse-temurin:17-jre` – sama Java do uruchamiania, mniejsza): tworzy zwykłego
   użytkownika `app` (aplikacja nie działa jako administrator), kopiuje tylko gotowy JAR, wystawia port 8080
   i uruchamia `java -jar app.jar`.

Dzięki temu gotowy obraz nie zawiera Mavena, kompilatora ani kodu źródłowego.

`.dockerignore` – pliki, których Docker nie kopiuje do budowania: `target/` (stare wyniki kompilacji
z Windowsa), `http/`, `.idea/`, `*.iml`, `.vscode/`, `HELP.md`. Folderu `http/` obecnie w repozytorium nie ma –
reguła jest na zapas.

### 4.13. `docker-compose.yml` – kontenery

Plik opisuje, jakie kontenery uruchomić i jak je połączyć. **Docker Compose** czyta go i uruchamia całość
jednym poleceniem.

**Usługa `postgres`** – baza danych:

| Linia | Co robi |
|---|---|
| `image: postgres:18` | Oficjalny obraz PostgreSQL w wersji 18 (konkretna wersja zamiast `latest`, żeby aktualizacja obrazu nie zepsuła istniejących plików bazy). |
| `container_name: klinika-postgres` | Stała nazwa kontenera. |
| `restart: unless-stopped` | Baza startuje razem z Docker Desktop, dopóki nie zatrzymasz jej ręcznie. |
| `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD` | Przy pierwszym starcie obraz tworzy bazę `klinika` i użytkownika `klinika_app` z hasłem `Klinika123!`. |
| `TZ`, `PGTZ: Europe/Warsaw` | Strefa czasowa systemu i bazy – polski czas. |
| `ports: "127.0.0.1:5432:5432"` | Baza dostępna pod `localhost:5432`, tylko z tego komputera. |
| `klinika-pgdata:/var/lib/postgresql` | Pliki bazy w nazwanym wolumenie – przeżywają usunięcie kontenera. |
| `./db/init:/docker-entrypoint-initdb.d:ro` | Skrypty z `db/init` wykonują się automatycznie przy pierwszym starcie (pusty wolumen); `ro` = tylko do odczytu. |
| `healthcheck: pg_isready ...` | Co 5 s sprawdza, czy baza przyjmuje połączenia; gdy tak – kontener ma stan „healthy”. |

**Usługa `spring-api`** – aplikacja:

| Linia | Co robi |
|---|---|
| `build: ./spring-api` | Obraz budowany z `spring-api/Dockerfile`. |
| `container_name: klinika-spring-api` | Stała nazwa kontenera. |
| `depends_on: postgres: condition: service_healthy` | Spring startuje dopiero, gdy baza jest „healthy”, żeby od razu miał się z czym połączyć. |
| `DB_URL: jdbc:postgresql://postgres:5432/klinika` | W sieci Dockera kontenery widzą się po nazwie usługi (`postgres`), bo `localhost` w kontenerze oznacza jego samego. |
| `DB_USER`, `DB_PASSWORD` | Dane logowania do bazy podawane do `application.properties`. |
| `TZ: Europe/Warsaw` | Strefa czasowa Javy – bez tego `LocalDateTime.now()` (np. data rejestracji) byłoby w UTC. |
| `ports: "127.0.0.1:8080:8080"` | API pod `localhost:8080`, tylko z tego komputera. |
| brak `restart` | Kontener nie wstaje sam z Docker Desktop, żeby nie zajmował portu 8080, gdy Spring działa z VS Code. |

Na końcu `volumes: klinika-pgdata:` deklaruje nazwany wolumen używany przez bazę.

### 4.14. `db/init`, `.vscode`, `.gitignore`

- **`db/init/01-baza-edm.sql`** – jedno polecenie `CREATE DATABASE klinika_edm;`. Wykonuje się tylko przy
  pierwszym starcie kontenera i tworzy osobną, bazę dla modułu .NET – wrażliwe dane
  medyczne mają być fizycznie oddzielone od bazy Springa.
- **`.vscode/extensions.json`** – VS Code po otwarciu projektu proponuje instalację rozszerzeń: pakiet do Javy
  (`vscjava.vscode-java-pack`), narzędzia Spring Boot (`vmware.vscode-boot-dev-pack`), obsługa PostgreSQL
  (`ms-ossdata.vscode-pgsql`), obsługa kontenerów (`ms-azuretools.vscode-containers`) i REST Client do
  wysyłania żądań HTTP z plików (`humao.rest-client`).
- **`.vscode/settings.json`** – automatyczne odświeżanie konfiguracji po zmianie `pom.xml`, wyłączona analiza
  `null` w Javie, pliki `*.sql` traktowane jako SQL.
- **`.gitignore`** (główny) – Git nie zapisuje: `target/` (Java), `bin/` i `obj/` (.NET), `node_modules/`
  i `dist/` (React), plików IntelliJ (`.idea/`, `*.iml`) oraz lokalnych sekretów (`.env`, `*.local.properties`).
- **`spring-api/.gitignore`** – standardowe reguły z generatora projektu (m.in. `HELP.md`, `target/`, pliki
  różnych IDE).

## 5. Droga żądania krok po kroku

### a) `POST /api/patients` – rejestracja pacjenta

Przeglądarka (albo Swagger UI) wysyła:

```
POST /api/patients
Content-Type: application/json

{"imie":"Anna","nazwisko":"Kowalska","email":"anna@example.com",
 "pesel":"90010112345","dataUrodzenia":"1990-01-01"}
```

1. **Tomcat i Spring MVC** przyjmują żądanie i szukają metody z pasującą ścieżką i metodą HTTP:
   `PacjentController.utworz(...)` (`@PostMapping` w klasie z `@RequestMapping("/api/patients")`).
2. **Zamiana JSON → obiekt.** Biblioteka **Jackson** (wbudowana w Springa) tworzy z JSON-a rekord
   `PacjentRequest` (`@RequestBody`).
3. **Walidacja** (`@Valid`). Sprawdzane są adnotacje z `PacjentRequest`: imię niepuste, poprawny email,
   PESEL = 11 cyfr, data urodzenia w przeszłości...
   ➜ *Błąd:* Spring rzuca `MethodArgumentNotValidException`, metoda kontrolera w ogóle się nie wykonuje,
   a `GlobalnyHandlerBledow.obsluzBledyWalidacji` zwraca **400** z mapą `bledy`, np.
   `{"pesel": "PESEL musi składać się z 11 cyfr"}`.
4. **Kontroler** woła jedną metodę: `pacjentService.utworz(request)`.
5. **Start transakcji.** Wywołanie przechodzi przez proxy Springa, które widzi `@Transactional` na
   `PacjentService.utworz` i otwiera transakcję w bazie.
6. **Reguły biznesowe** w `PacjentService.utworz`:
   - `pacjentRepository.existsByEmail(email)` → SQL sprawdzający, czy email jest zajęty,
   - `pacjentRepository.existsByPesel(pesel)` → to samo dla PESEL.

   ➜ *Błąd:* serwis rzuca `KonfliktException`, proxy robi **rollback**, a handler zwraca **409**
   („Pacjent z adresem e-mail ... już istnieje”).
7. **Mapper:** `pacjentMapper.toEntity(request)` tworzy nową encję `Pacjent` (bez `id`).
8. **Zapis:** `pacjentRepository.save(pacjent)`. Tuż przed zapisem Hibernate woła
   `Pacjent.ustawDateRejestracji()` (`@PrePersist`), a potem wysyła **INSERT** do tabeli `pacjent`.
   Baza nadaje `id`, które Hibernate wpisuje do obiektu.
   ➜ *Błąd:* gdyby dwa identyczne żądania przyszły w tej samej chwili i oba przeszły krok 6, drugi INSERT
   zatrzyma ograniczenie UNIQUE w bazie → `DataIntegrityViolationException` → **409**.
9. **Mapper:** `pacjentMapper.toResponse(zapisany)` buduje `PacjentResponse` (już z `id` i `dataRejestracji`).
10. **Koniec transakcji:** metoda serwisu się kończy, proxy robi **commit** – zmiany są w bazie na stałe.
11. **Odpowiedź:** kontroler zwraca DTO, Jackson zamienia je na JSON, a `@ResponseStatus(HttpStatus.CREATED)`
    ustawia kod **201 Created**:

```json
{"id":1,"imie":"Anna","nazwisko":"Kowalska","email":"anna@example.com","telefon":null,
 "pesel":"90010112345","dataUrodzenia":"1990-01-01","dataRejestracji":"2026-10-24T13:26:28.767807"}
```

### b) `POST /api/appointments` – rezerwacja wizyty

Przeglądarka wysyła:

```
POST /api/appointments
{"pacjentId":1,"lekarzId":2,"poczatek":"2026-10-26T09:00:00","koniec":"2026-10-26T09:30:00"}
```

Gabinetu ani statusu w żądaniu nie ma: gabinet wynika z dyżuru lekarza, a nowa wizyta zawsze jest ZAPLANOWANA.

1. **Kontroler:** `WizytaController.zarezerwuj(...)`, Jackson tworzy `WizytaRequest`.
2. **Walidacja** (`@Valid`) w `WizytaRequest`:
   - `pacjentId`, `lekarzId`, `poczatek`, `koniec` wymagane (`@NotNull`),
   - `poczatek` w przyszłości (`@Future`),
   - `isKoniecPoPoczatku()` – koniec po początku,
   - `isTenSamDzien()` – wizyta nie przechodzi przez północ (dyżury są zapisane w obrębie jednego dnia).

   ➜ *Błąd:* **400** z mapą `bledy`, np. `{"tenSamDzien": "Wizyta musi zaczynać się i kończyć tego samego dnia"}`.
3. **Kontroler** woła `wizytaService.zarezerwuj(request)`; proxy otwiera **transakcję** (`@Transactional`).
4. **Reguły w `WizytaService.zarezerwuj`, po kolei:**

   | Krok | Wywołanie | Błąd |
   |---|---|---|
   | a) lekarz istnieje | `lekarzRepository.findById` | 404 „Nie znaleziono lekarza o id ...” |
   | b) pacjent istnieje | `pacjentRepository.findById` | 404 „Nie znaleziono pacjenta o id ...” |
   | c) wizyta mieści się w całości w jednym dyżurze lekarza – dzień tygodnia i godziny brane z daty wizyty | `dostepnoscLekarzaRepository.znajdzDyzurObejmujacy` | 409 „Lekarz nie przyjmuje w tym terminie” |
   | d) lekarz nie ma innej ZAPLANOWANEJ wizyty nachodzącej na ten czas | `wizytaRepository.istniejeKolizjaLekarza` | 409 „Lekarz ma już zaplanowaną wizytę w tym terminie” |
   | e) pacjent nie ma innej ZAPLANOWANEJ wizyty nachodzącej na ten czas (u dowolnego lekarza) | `wizytaRepository.istniejeKolizjaPacjenta` | 409 „Pacjent ma już zaplanowaną wizytę w tym terminie” |

   Krok c) w JPQL: `d.godzinaOd <= :godzinaOd and d.godzinaDo >= :godzinaDo` – wizyta może zaczynać się
   dokładnie z początkiem dyżuru i kończyć z jego końcem. Kroki d) i e): warunek nachodzenia
   `:poczatek < w.koniec and :koniec > w.poczatek` oraz `w.status = ZAPLANOWANA`, więc wizyty odwołane
   nie blokują terminu, a wizyty stykające się (9:00–9:30 i 9:30–10:00) są dozwolone.
   Przy każdym błędzie wyjątek przerywa metodę, proxy robi **rollback**, a handler zwraca 404 albo 409.
5. **Mapper:** `wizytaMapper.toEntity(request, pacjent, lekarz, dyzur.getGabinet())` – konstruktor
   `Wizyta` ustawia status `ZAPLANOWANA`; gabinet pochodzi z dyżuru znalezionego w kroku c).
6. **Zapis:** `wizytaRepository.save(...)` → **INSERT** do tabeli `wizyta` (z `wersja = 0`).
7. **Mapper:** `wizytaMapper.toResponse(zapisana)` składa odpowiedź ze skrótów pacjenta, lekarza i gabinetu.
   Dzieje się to jeszcze w transakcji, więc Hibernate może doczytać dane relacji LAZY (np. numer gabinetu).
8. **Commit** i odpowiedź **201 Created**:

```json
{"id":4,"pacjent":{"id":1,"imie":"Anna","nazwisko":"Nowak"},"lekarz":{"id":2,"imie":"Jan","nazwisko":"Lekarski"},
 "gabinet":{"id":1,"numer":"101"},"poczatek":"2026-10-26T09:00:00","koniec":"2026-10-26T09:30:00",
 "status":"ZAPLANOWANA","diagnoza":null}
```

**Znane ograniczenie** (opisane w komentarzu `WizytaService.zarezerwuj`): dwie rezerwacje tego samego terminu
wysłane dokładnie w tej samej chwili mogą obie przejść sprawdzenie kolizji, bo w bazie nie ma ograniczenia,
które by to zatrzymało.

---

## 6. Model danych

Tabele tworzy Hibernate z encji (`ddl-auto=update`). Oznaczenia: **PK** – klucz główny (unikalny numer
wiersza), **FK** – klucz obcy (kolumna wskazująca wiersz w innej tabeli), **UQ** – wartość unikalna w tabeli.

```
 ┌─────────────────────────┐                          ┌─────────────────────────┐
 │ pacjent                 │                          │ lekarz                  │
 ├─────────────────────────┤                          ├─────────────────────────┤
 │ id               PK     │                          │ id               PK     │
 │ imie, nazwisko          │   (wspólne kolumny       │ imie, nazwisko          │
 │ email            UQ     │    z klasy Osoba)        │ email            UQ     │
 │ telefon                 │                          │ telefon                 │
 │ pesel            UQ     │                          │ numer_pwz        UQ     │
 │ data_urodzenia          │                          └───┬─────────────┬───────┘
 │ data_rejestracji        │                              │ 1           │ 1
 └───────────┬─────────────┘                              │             │
             │ 1                                          │ N           │ N
             │                             ┌──────────────┴───────┐  ┌──┴──────────────────────┐
             │                             │ lekarz_specjalizacja │  │ dostepnosc_lekarza      │
             │                             ├──────────────────────┤  ├─────────────────────────┤
             │                             │ lekarz_id        FK  │  │ id               PK     │
             │                             │ specjalizacja_id FK  │  │ lekarz_id        FK     │
             │                             └──────────┬───────────┘  │ gabinet_id       FK ────┼──┐
             │                                        │ N            │ dzien_tygodnia          │  │
             │                                        │ 1            │ godzina_od, godzina_do  │  │
             │                             ┌──────────┴───────────┐  └─────────────────────────┘  │
             │                             │ specjalizacja        │                               │
             │                             ├──────────────────────┤  ┌─────────────────────────┐  │
             │                             │ id               PK  │  │ gabinet                 │  │
             │                             │ nazwa            UQ  │  ├─────────────────────────┤  │
             │                             └──────────────────────┘  │ id               PK  ◄──┼──┘
             │ N                                                     │ numer            UQ     │
 ┌───────────┴─────────────────────────────────────────┐             │ pietro, opis            │
 │ wizyta                                              │             └────────────┬────────────┘
 ├─────────────────────────────────────────────────────┤                          │ 1
 │ id                 PK                               │                          │
 │ pacjent_id         FK -> pacjent.id                 │                          │
 │ lekarz_id          FK -> lekarz.id   (N:1 z lekarz) │                          │
 │ gabinet_id         FK -> gabinet.id  ◄──────────────┼──────────────────────────┘ N
 │ poczatek, koniec                                    │
 │ status             ZAPLANOWANA / ZAKONCZONA / ODWOLANA
 │ diagnoza, notatki  (do 2000 znaków)                 │
 │ wersja             (@Version – blokowanie optymistyczne)
 └─────────────────────────────────────────────────────┘
```

Relacje słowami:

| Relacja | Typ | Jak zapisana w bazie |
|---|---|---|
| pacjent → wizyty | jeden pacjent, wiele wizyt (1:N) | `wizyta.pacjent_id` |
| lekarz → wizyty | 1:N | `wizyta.lekarz_id` |
| gabinet → wizyty | 1:N | `wizyta.gabinet_id` |
| lekarz → dyżury | 1:N | `dostepnosc_lekarza.lekarz_id` |
| gabinet → dyżury | 1:N | `dostepnosc_lekarza.gabinet_id` |
| lekarz ↔ specjalizacje | wiele do wielu (N:M) | tabela łącząca `lekarz_specjalizacja` (pary `lekarz_id`, `specjalizacja_id`) |

W Javie wszystkie relacje 1:N są zapisane od strony „wielu” (`@ManyToOne` w `Wizyta` i `DostepnoscLekarza`),
a relacja N:M – jako `@ManyToMany` + `@JoinTable` w `Lekarz` (`Set<Specjalizacja> specjalizacje`).
Tabela `lekarz_specjalizacja` nie ma własnej klasy – Hibernate zarządza nią sam.

### `@MappedSuperclass` – dlaczego pacjent i lekarz mają osobne tabele

Pacjent i lekarz mają te same pola osobowe (imię, nazwisko, email, telefon). Żeby nie pisać ich dwa razy,
są w klasie `Osoba`, po której dziedziczą `Pacjent` i `Lekarz`. Adnotacja `@MappedSuperclass` mówi
Hibernate'owi: „ta klasa **nie** jest tabelą – po prostu dopisz jej pola jako kolumny do tabel klas, które
po niej dziedziczą”. Efekt: w bazie są dwie niezależne tabele `pacjent` i `lekarz`, każda z kolumnami
`imie`, `nazwisko`, `email`, `telefon`, a tabeli `osoba` nie ma.

Porównanie: `Osoba` to wspólny szablon formularza – każdy dział (rejestracja pacjentów, kadry lekarzy)
drukuje go u siebie i dokłada własne rubryki (PESEL albo numer PWZ), ale segregatory są osobne.

Konsekwencja: email jest unikalny **osobno** w każdej tabeli – ten sam adres może mieć pacjent i lekarz
(lekarz może być jednocześnie pacjentem kliniki).

Druga baza, `klinika_edm`, ma jedną tabelę `wpis_medyczny` – tworzy ją moduł .NET (rozdział 7).


---

## 7. Moduł .NET, frontend React i logowanie

Krótko: Spring to „recepcja”, .NET to „archiwum kart”, React to „okienko dla ludzi”.
Człowiek klika w React → React pyta Springa → Spring, jeśli trzeba, dzwoni do .NET → odpowiedź wraca tą samą drogą.

### 7.1. Drzewo nowych folderów

```
Klinika/
├── dotnet-api/                  <- moduł dokumentacji medycznej (ASP.NET Core)
│   ├── KlinikaEdm.csproj        <- "pom.xml" .NET-a: wersja platformy + paczki NuGet (EF Core, sterownik PostgreSQL)
│   ├── Program.cs               <- CAŁE API: start, tworzenie tabeli, dane demo i 3 endpointy
│   ├── WpisMedyczny.cs          <- encja (tabela wpis_medyczny) + DTO NowyWpisRequest
│   ├── EdmDbContext.cs          <- "most" do bazy (odpowiednik repozytoriów w Springu)
│   ├── appsettings.json         <- adres bazy i port 5080 dla uruchomienia lokalnego
│   └── Dockerfile               <- przepis na obraz (SDK buduje, runtime uruchamia)
├── react-frontend/              <- frontend (React + TypeScript + Vite)
│   ├── package.json             <- "pom.xml" Reacta: paczki npm i skrypty (dev, build)
│   ├── vite.config.ts           <- Vite + proxy /api -> Spring :8080 (tryb dev)
│   ├── index.html               <- pusta strona z <div id="root">, w który wchodzi React
│   ├── nginx.conf               <- w Dockerze: serwuje pliki Reacta i przekazuje /api do Springa
│   ├── Dockerfile               <- Node buduje Reacta, nginx go serwuje
│   └── src/
│       ├── main.tsx             <- start Reacta (jak main() w Javie)
│       ├── App.tsx              <- kto zalogowany? -> który panel pokazać
│       ├── api.ts               <- axios: jedno miejsce do gadania ze Springiem, logowanie, błędy
│       ├── typy.ts              <- typy danych = lustro DTO z Javy
│       ├── Logowanie.tsx        <- ekran logowania (sprawdza hasło przez GET /api/me)
│       ├── PanelRecepcji.tsx    <- pacjenci (lista, dodawanie, ich wizyty), lekarze, rezerwacja
│       ├── PanelLekarza.tsx     <- harmonogram -> karta pacjenta -> recepta -> wydruk
│       ├── PanelPacjenta.tsx    <- moje wizyty, odwołanie, rezerwacja, eksport RODO
│       ├── RezerwacjaWizyty.tsx <- wspólny formularz rezerwacji
│       ├── ListaWizyt.tsx       <- wspólna tabelka wizyt
│       └── style.css            <- minimalny wygląd
└── spring-api/src/main/java/uni/opole/pl/klinika/
    ├── config/
    │   ├── SecurityConfig.java   <- logowanie HTTP Basic, 3 konta, kto co może
    │   ├── RestClientConfig.java <- RestClient z adresem .NET
    │   ├── OpenApiConfig.java    <- przycisk "Authorize" w Swaggerze
    │   └── DaneDemo.java         <- dane startowe (lekarze, pacjenci, grafik, wizyta), tylko gdy baza pusta
    ├── client/EdmClient.java     <- jedyne miejsce, które zna adresy .NET
    ├── service/DokumentacjaService.java <- 3 przepływy React -> Spring -> .NET
    ├── service/KontoService.java        <- "kim jestem?" (login -> rola + id pacjenta/lekarza)
    ├── controller/DokumentacjaController.java, KontoController.java
    └── dto/  KartaPacjentaResponse, ReceptaRequest/Response, WpisMedycznyResponse,
              NowyWpisMedycznyRequest, EksportDanychResponse, ZalogowanyResponse
```

### 7.2. Logowanie (Spring Security)

- **HTTP Basic** – przy każdym żądaniu idzie nagłówek `Authorization: Basic base64(login:hasło)`. Bez sesji i tokenów.
- Konta w pamięci (hasło `haslo123`, w pamięci jako hash BCrypt):

| Login | Rola | Co może |
|---|---|---|
| `recepcja@klinika.pl` | RECEPCJA | wszystko: dodawanie/edycja/usuwanie, rezerwacje |
| `anna.kowalska@klinika.pl` | LEKARZ | czytanie + karta pacjenta + recepty |
| `jan.nowak@example.com` | PACJENT | czytanie + rezerwacja/odwołanie wizyty + eksport RODO |

- Brak logowania → **401**, zła rola → **403**. Swagger: kłódka **Authorize** → login i hasło.
- `GET /api/me` mówi Reactowi, kim jest zalogowany. Login lekarza/pacjenta = jego email w bazie.

### 7.3. Trzy przepływy React → Spring → .NET

| # | React woła (Spring) | Spring robi | .NET |
|---|---|---|---|
| 1 | `GET /api/appointments/{id}/patient-record` | wizyta + pacjent ze swojej bazy | `GET /medical-records/{pacjentId}` – historia |
| 2 | `POST /api/appointments/{id}/prescription` | diagnoza, status ZAKONCZONA, `flush()` | `POST /medical-records/{pacjentId}` – zapis recepty |
| – | `GET /api/prescriptions/{id}` | tylko przekazuje | `GET /prescriptions/{id}` – recepta jako HTML do druku |
| 3 | `GET /api/patients/{id}/data-export` | dane + wizyty | `GET /medical-records/{pacjentId}` |

**Transakcja przy recepcie:** jeśli .NET nie odpowie, Spring dostaje wyjątek → **rollback** → wizyta wraca do
ZAPLANOWANA, a użytkownik dostaje **503** „Moduł dokumentacji medycznej (.NET) nie odpowiada”.
(Sprawdzone: zatrzymany kontener .NET → 503, status wizyty bez zmian.)

**PDF:** recepta to strona HTML, która sama otwiera okno drukowania – „Zapisz jako PDF” w przeglądarce.
Bez dodatkowych bibliotek.

### 7.4. Dlaczego React nie gada z .NET (i jak to wymuszone)

- React zna tylko adres `/api` – trafia do nginx (Docker) albo Vite (dev), które przekazują go do Springa.
- .NET nie ma CORS, więc przeglądarka i tak zablokowałaby zapytanie z innej strony.
- W Dockerze .NET jest wystawiony tylko na `127.0.0.1:5080` – wyłącznie po to, żeby Spring odpalony z VS Code mógł tam dzwonić.

### 7.5. Adresy i konta – ściąga

| Co | Adres |
|---|---|
| Aplikacja (React) | http://localhost:3000 |
| Swagger (Spring) | http://localhost:8080 |
| .NET (tylko dla Springa) | http://localhost:5080 |
| PostgreSQL | `127.0.0.1:5432`, bazy `klinika` i `klinika_edm`, `klinika_app` / `Klinika123!` |

### 7.6. Znane uproszczenia (świadome)

- Pacjent technicznie może odczytać dane innego pacjenta przez API (uprawnienia są per rola, nie per osoba).
- Konta są w pamięci – nowy pacjent dodany przez recepcję nie dostaje konta do logowania.
- Jeśli .NET zapisze receptę, a commit w Springu padnie, recepta zostanie w .NET (brak transakcji rozproszonej).
- Recepta to HTML do druku zamiast generowanego PDF.
