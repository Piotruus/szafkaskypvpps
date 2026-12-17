# Szafka (Spigot/Paper 1.21.4+, Java 21)

## Budowanie
    mvn clean package   ->  target/Szafka-1.0.0.jar  (do plugins/)
Paczka zasobów: `Szafka-ResourcePack.zip` (tekstury kostiumów, aur, zwojów) - ustaw jako resource-pack serwera.

## Kostiumy
Kostium to PRZEDMIOT w ekwipunku. PPM = odblokowanie/przedłużenie + założenie (napis na środku ekranu).
Widzą go wszyscy (4 części: głowa, klata, spodnie, buty), prawdziwy pancerz zostaje nietknięty (pakiety).
Kostiumy: og, stivka, profesorka, wilkolaczka, plazowicza, kostka.

## Komendy
- /szafka, /kostium, /aury
- /adminszafka give kostium <gracz> <kostium> <dni> [ilosc]
- /adminszafka give zwoj <gracz> <kostium|*> <dni> [ilosc]
- /adminszafka give aura <gracz> <aura> [dni]
- /adminszafka kostium <give|take> <gracz> <kostium> [dni]
- /adminszafka reload

Ustawienia widoczności, napisów i wartości liczbowych: config.yml
