TotemBot - mod Fabric 1.21.4 (klient)

J - start/stop nagrywania trasy
L - podczas nagrywania: zaznacz moment, w ktorym bot ma wypic Bad Omen
    (wcisnij raz, dokladnie tam, gdzie chcesz zeby pil)
K - wlacza/wylacza bota: czeka na wygrany raid (wiadomosc o osiagnieciu
    Hero of the Village lub efekt Hero of the Village), potem odtwarza trase
    i znowu czeka na kolejny raid
H - uruchom trase recznie teraz

W miejscu zaznaczonym klawiszem L bot staje, sam szuka Ominous Bottle
w ekwipunku (hotbar, a jesli trzeba - glowny ekwipunek), przenosi ja do hotbaru,
bierze do reki i pije do konca, po czym jedzie dalej wg nagrania.
Gdy butelek brak, bot sie wylacza.

Budowanie: wrzuc zawartosc folderu do repozytorium na GitHubie,
potem Actions -> ostatni przebieg -> Artifacts -> totembot.
Uzyj pliku .jar bez "-sources" w nazwie i wrzuc do .minecraft/mods.
Wymaga Fabric Loader + Fabric API.
