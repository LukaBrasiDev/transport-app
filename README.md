TRANSPORT APP

Aplikacja dla spedytorów do zarządzania zleceniami transportu ładunków

+ baza zleceń (numery, daty, załadunki, rozładunki, ceny, status)
+ baza przewoźników
+ baza fabryk
+ baza użytkowników
+ raporty

## Konfiguracja bazy danych

Przed uruchomieniem ustaw `DB_PASSWORD`. `DB_URL` i `DB_USERNAME` mogą nadpisać domyślny lokalny adres i nazwę użytkownika. Zalecane jest użycie osobnego konta MySQL z minimalnymi uprawnieniami zamiast konta `root`.

`DDL_AUTO` domyślnie pozostaje ustawione na `update`, aby zachować dotychczasowe zachowanie lokalne. W środowisku, w którym schemat bazy jest zarządzany osobno, ustaw `DDL_AUTO=validate`.
