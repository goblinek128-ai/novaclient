# NovaClient + FastPlace — GitHub Actions

Projekt jest przygotowany tak, aby GitHub Actions próbował zbudować jeden JAR:
oryginalny `novaclient-1.0.2-fixed.jar` + dodany moduł FastPlace.

## Jak wrzucić bez instalowania programów
1. Utwórz **prywatne** repozytorium na GitHubie.
2. Prześlij zawartość tego ZIP-a do repozytorium (możesz przeciągnąć foldery; przy limicie 100 plików użyj GitHub Codespaces w przeglądarce albo dodawaj pliki partiami).
3. Po przesłaniu wejdź w zakładkę **Actions**.
4. Otwórz `Build NovaClient FastPlace` i sprawdź wynik.
5. Jeśli build przejdzie, otwórz wykonany workflow, sekcję **Artifacts** i pobierz `NovaClient-FastPlace`.

## Ważne ograniczenia
- JAR wejściowy jest dołączony w `libs/`. Nie publikuj go publicznie, jeśli nie masz prawa redystrybuować NovaClienta.
- To projekt oparty o skompilowany JAR, nie oryginalne źródła NovaClienta.
- Konfiguracja Gradle oraz mixiny są przygotowane, ale kompilacja nie została uruchomiona w tym środowisku. Jeśli Actions pokaże błąd, prześlij log, a poprawię projekt.
- Ustawienie 1–30 CPS jest widoczne jako NumberSetting w module. Faktyczna częstotliwość działania jest ograniczona przez ticki klienta.
