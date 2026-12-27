TotemBot - mod Fabric 1.21.4 (klient)

Klawisze (widoczne w Opcje -> Sterowanie -> kategoria "TotemBot", mozna je zmienic):
J - start/stop nagrywania trasy
G - podczas nagrywania: zaznacz moment, w ktorym bot ma wypic Bad Omen
K - wlacza/wylacza bota: czeka na wygrany raid, potem odtwarza trase
    i znowu czeka na kolejny raid. Wygrany raid bot rozpoznaje po:
      1) pasku raidu z napisem Victory (dziala za kazdym razem, w kazdym jezyku),
      2) odnowieniu efektu Hero of the Village,
      3) komunikacie o osiagnieciu (wpada tylko raz na swiat).
L - uruchom trase recznie teraz

Otwarty ekran (ekwipunek, czat) nie zatrzymuje bota. Bot zatrzymuje sie tylko gdy zginiesz.
Podczas picia Bad Omen bot czeka, jesli masz otwarty ekran (PPM nie dziala przy otwartym oknie).

Uwaga: w Minecrafcie L domyslnie otwiera osiagniecia. Mod zamyka to okno przy
recznym starcie, ale najlepiej przestaw osiagniecia na inny klawisz w Sterowaniu.

W miejscu zaznaczonym klawiszem G bot staje, sam szuka Ominous Bottle
w ekwipunku (hotbar, a jesli trzeba - glowny ekwipunek), przenosi ja do hotbaru,
bierze do reki i pije do konca, po czym jedzie dalej wg nagrania.
Gdy butelek brak, bot sie wylacza.

Budowanie: wrzuc zawartosc folderu do repozytorium na GitHubie,
potem Actions -> ostatni przebieg -> Artifacts -> totembot.
Uzyj pliku .jar bez "-sources" w nazwie i wrzuc do .minecraft/mods.
Wymaga Fabric Loader + Fabric API.
