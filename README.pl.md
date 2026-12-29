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

## Szybki start

### 1. Włącz tryb programisty na przystawce

Nazwy menu mogą się trochę różnić w zależności od urządzenia.

1. Wejdź w **Ustawienia → System → Informacje**.
2. Kliknij pilotem 7 razy **Kompilacja systemu Android TV** („Build”), aż pojawi się komunikat, że jesteś programistą.
3. Wróć do **Ustawienia → System → Opcje programisty**.
4. Włącz **Debugowanie USB** oraz, jeśli jest taka opcja, **debugowanie przez sieć**.
5. Zapisz adres IP przystawki z **Ustawienia → Sieć i internet**. Komputer i przystawka muszą być w tej samej sieci.
6. Gdy na telewizorze pojawi się pytanie o zezwolenie na debugowanie, zaakceptuj je.

Warto też mieć kabel **USB A-A** jako drogę ratunkową, gdyby połączenie przez sieć przestało działać.

### 2. Wklej ten prompt do Claude Code

```text
Sklonuj https://github.com/slawcioooo/glass-home-tv do mojego folderu skilli (~/.claude/skills/glass-home), przeczytaj SKILL.md i zainstaluj launcher Glass Home na mojej przystawce z Android TV / Google TV.

Znajdź przystawkę w mojej sieci (albo zapytaj o jej adres IP). Sprawdź, czy to możliwe i czy wystarczy wolnego miejsca. Jeśli brakuje narzędzi (adb, JDK, Android SDK), powiedz, czego brakuje i ile zajmuje, i zainstaluj dopiero po mojej zgodzie.

Zapytaj o moje imię do powitania. Wykonuj kroki po jednym i sprawdzaj wynik każdego. Przed każdą zmianą na przystawce powiedz, co zrobisz i jak to cofnąć. Stary ekran główny wyłącz dopiero wtedy, gdy nowy działa i się zgodzę. Pisz do mnie po polsku.
```

### 3. Po zakończeniu

Wyłącz na przystawce debugowanie USB i sieciowe.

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
