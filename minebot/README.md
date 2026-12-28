# MineBot

Mod kliencki Fabric na Minecraft **1.21.4**. Zaznaczasz obszar, a bot go wykopuje (płynny celownik, losowe przerwy).

## Użycie
- **Każdy pos** (1–4) to blok, na który patrzysz (zasięg 64 bloki). W GUI to blok, na który patrzyłeś w chwili naciśnięcia Z.
- **Z** – otwiera GUI (Pos1–Pos4, Start, Stop, Wyczyść)
- Komendy na czacie:
  - `.mine pos1`, `.mine pos2` – róg obszaru (blok, na który patrzysz); po ustawieniu pos2 bot rusza sam
  - `.mine pos3`, `.mine pos4` – drugi obszar, kopany po pierwszym
  - `.mine start`, `.mine stop`, `.mine clear`

## Budowanie
Wymagane: Java 21.

```
gradle build        # albo ./gradlew build po dodaniu wrappera
```
Gotowy jar: `build/libs/minebot-1.0.0.jar` → wrzuć do `.minecraft/mods` razem z Fabric API.

Wrapper Gradle możesz wygenerować komendą `gradle wrapper --gradle-version 8.12`.
Po wrzuceniu na GitHuba jar buduje się też automatycznie w zakładce **Actions**.

## Uwaga
Używaj na własnym świecie lub serwerach, gdzie automatyzacja jest dozwolona. Nie ma gwarancji, że anty-cheat tego nie wykryje.

## Zgodność z innymi modami
- Klawisz **Z** jest wolny w Nova Client (GUI na Right Shift) i TotemBot (G / J / K / L).
- MineBot nie używa mixinów, więc nie koliduje z mixinami innych modów.
- Gdy działa **TotemBot** (nagrywa / czeka / odtwarza) albo włączone są **AimAssist / FakeLag** z Nova Client, MineBot sam się pauzuje (i nie wystartuje), a po wyłączeniu wznawia.
- Po rozłączeniu z serwerem bot zatrzymuje się i zwalnia klawisze.

## Jak kopie
- Klawisz ataku jest trzymany, gdy celownik jest na bloku z obszaru – przy Efficiency 10 vanilla łamie wtedy kolejny blok w tym samym ticku, w którym celownik na niego najedzie.
- Kamera płynnie „zamiata" obszar: celuje w odsłonięty blok o najmniejszym kącie od aktualnego celownika (bez kopania warstwami).
- **Auto tool:** z hotbara wybiera najszybsze narzędzie do bloku (łopata / kilof / siekiera…), pomija narzędzia z ≤2 użyciami.
- Bot nie robi żadnych pauz. Gdy w zasięgu nic nie zostało, bot idzie do najbliższego bloku i kopie to, co stoi mu na drodze (jeśli leży w obszarze). Jeśli stoi w miejscu >3 s lub blok go zatrzymuje >5 s, pomija go.
- `.mine debug` – stan bota nad paskiem życia (cel, na co patrzy celownik, próby).
