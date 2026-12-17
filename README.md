# Szafka (Spigot/Paper 1.21+, Java 21)

## Budowanie
    mvn clean package
Gotowy plugin: `target/Szafka-1.0.0.jar` -> wrzuć do `plugins/`.
Paczka tekstur: `Szafka-ResourcePack.zip` (ustaw jako resource-pack serwera, opcjonalna).

## Komendy
- `/szafka` (`/szafa`) - Garderoba: aura, kostium, przelosowanie, lista kostiumów, przedłużenie (zegar)
- `/kostium` - od razu lista kostiumów
- `/aury` - informacje o aurach
- `/adminszafka give aura <gracz> <aura> [dni]`
- `/adminszafka give zwoj <gracz> <kostium|*> <dni> [ilosc]`
- `/adminszafka kostium <give|take> <gracz> <kostium> [dni]`
- `/adminszafka reload`

Permisje: `szafka.use` (domyślnie wszyscy), `szafka.admin` (op).

## Aury (5): zakuwacza, wojownika, zwiadowcy, gornika, aniola
PPM aurą = aktywacja. Znika po śmierci. Przelosowanie kosztuje poziomy XP.

## Kostiumy: og, stivka, profesorka, wilkolaczka, plazowicza, kostka
Zwój (PPM) odblokowuje/przedłuża kostium, albo klik w zegar w garderobie.

## Perki
Plugin ma własne perki (szczęściarz, drugie życie, zwiększone obrażenia, życie).
Szansa = bonus z kostiumu + permisja `szafka.perk.<perk>.<procent>`.
OG: dodatkowy drop z bloków z listy `kostiumy.og.generatory` w config.yml.
