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

## Auto tool i kolejność kopania
- Bot sam wybiera z hotbara najszybsze narzędzie do bloku (łopata do ziemi/gliny, kilof do kamienia/deepslate, siekiera do drewna). Pomija narzędzia, którym zostały ≤2 użycia.
- Nie kopie warstwami: w zasięgu ręki wybiera odsłonięty blok najbliższy aktualnemu celownikowi (najmniejszy obrót kamery); jeśli nic nie ma w zasięgu, podchodzi do najbliższego bloku obszaru.

## Diagnostyka
`.mine debug` – pokazuje nad paskiem życia co 0,5 s: stan (idzie / celuje / kopie), cel, dystans, na co patrzy celownik i ile prób. Jeśli bot utknie na bloku >5 s, pomija go (czarna lista).

## Dojście do dalekich bloków
Gdy w zasięgu nie ma już bloków, bot idzie do najbliższego, a po drodze **kopie to, co mu blokuje drogę** (jeśli leży w zaznaczonym obszarze). Gdy cel jest głównie nad/pod nim albo bot stoi w miejscu >3 s bez kopania, pomija ten blok (czarna lista).
