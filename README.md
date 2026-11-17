# Gigadisco

Giradischi hi-fi domestico anni '70 per Android (schermo orizzontale). Mostra come "disco" qualunque brano
stia suonando sul telefono (Spotify, YouTube Music, ecc.): plinto in noce, piatto con strobo,
braccio con puntina, tasti 33/45 giri e un leggero effetto "vecchio impianto".

## Come funziona
Niente login e niente SDK: l'app usa `NotificationListenerService` + `MediaSessionManager`
(API standard di Android) per leggere titolo, artista, copertina e stato dalla sessione media attiva,
e i `transportControls` per play/pausa/avanti/indietro. Non ha permesso INTERNET e non legge il contenuto delle notifiche.

## Uso
1. Installa e apri: al primo avvio concedi "Accesso alle notifiche" a Gigadisco.
   (Android 13+, app fuori dallo store: Info app > menu ⋮ > "Consenti impostazioni con restrizioni".)
2. Fai partire un brano in Spotify: il disco appare e gira.
3. Tocca disco/braccio = play/pausa. Tasti `<<` `>>` `33` `45` `START/STOP`.

## Licenza
MIT (vedi LICENSE). Nessuna dipendenza proprietaria. Ispirato al concetto dei giradischi virtuali
(es. MD Vinyl) ma implementazione indipendente: codice e grafica originali, nessuna affiliazione.
Spotify è un marchio dei rispettivi proprietari.

## Build e release (GitHub Actions)
Il workflow `.github/workflows/release.yml` compila l'APK a ogni tag `v*` e lo allega alla release.
Per firmare con la tua chiave aggiungi i secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`;
senza secrets l'APK è firmato con la chiave debug (installabile ma non adatta a store).
