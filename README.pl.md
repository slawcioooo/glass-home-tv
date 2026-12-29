# Glass Home

Ekran główny w stylu „liquid glass” dla Android TV / Google TV, przygotowany jako skill do Claude Code. [English](README.md)

![Ekran główny](screenshots/home.png)

## Co potrafi

- Szklane ikony aplikacji, limonkowa poświata i powiększenie wybranej
- Duży zegar, data i powitanie
- Płynąca tapeta (zatrzymuje się po otwarciu aplikacji)
- Szklane dolne menu: Start, Wi-Fi, Ustawienia, Tapeta, Sklep Play
- Ikony wyłaniają się po kolei po naciśnięciu Home
- Przytrzymanie OK: otwórz, informacje o aplikacji, odinstaluj
- Po polsku i angielsku
- Bez dostępu do internetu i bez zewnętrznych bibliotek

## Jako skill

```powershell
git clone https://github.com/slawcioooo/glass-home-tv "$env:USERPROFILE\.claude\skills\glass-home"
```

Potem napisz do Claude Code: *„Zainstaluj Glass Home na mojej przystawce”*. Na przystawce musi być włączone debugowanie USB lub sieciowe.

## Ręcznie

Instrukcja budowania, instalacji i przywracania fabrycznego pulpitu jest w [SKILL.md](SKILL.md).

**Uwaga:** zastąpienie fabrycznego pulpitu wymaga wyłączenia pakietów systemowych. Zrobione w złej kolejności zostawia telewizor bez ekranu głównego. Przygotuj kabel USB A-A i wykonuj kroki po jednym. Używasz na własne ryzyko.

## Sprawdzone na

Xiaomi TV Box S 2nd Gen (MiTV-AFKR0), Android 11. Innych urządzeń nie testowano. Skrypt budujący działa na Windows.

## Licencja

Kod: [MIT](LICENSE). Font i grafiki: [NOTICE.md](NOTICE.md). Ikony i nazwy aplikacji na zrzutach należą do ich właścicieli; projekt nie jest z nimi powiązany.
