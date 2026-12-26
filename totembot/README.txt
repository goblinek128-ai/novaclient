TotemBot - mod Fabric 1.21.4 (klient)

J - start/stop nagrywania trasy (w czasie picia trzymaj Ominous Bottle w rece)
K - wlacza/wylacza bota: czeka na wygrany raid (wiadomosc o osiagnieciu
    Hero of the Village lub efekt Hero of the Village), potem odtwarza trase
    i znowu czeka na kolejny raid
L - uruchom trase recznie teraz

Przed kazdym przebiegiem bot sam szuka Ominous Bottle w ekwipunku
(hotbar, a jesli trzeba - glowny ekwipunek) i przenosi ja do slotu z nagrania.
Gdy butelek brak, bot sie wylacza.

Budowanie: wrzuc zawartosc folderu do repozytorium na GitHubie,
potem Actions -> ostatni przebieg -> Artifacts -> totembot.
Uzyj pliku .jar bez "-sources" w nazwie i wrzuc do .minecraft/mods.
Wymaga Fabric Loader + Fabric API.
