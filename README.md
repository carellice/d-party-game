<p align="center"><img src="docs/icon.png" width="124" alt="Icona di D Party Game"></p>

# D Party Game

Cinque giochi in italiano per Android, su un solo telefono o, per Nomi, Cose, Animali e Città, su uno a testa. Scegli una scatola oppure tocca **Scegli per noi** e lascia decidere al dado (FunCouple, che è solo per due, resta fuori dal sorteggio).

[Scarica l’APK per Android 8 o successivo](https://github.com/carellice/d-party-game/releases/latest)

## Onda Lunga

Il Sensitivo guarda il bersaglio e dà un indizio tra due estremi, per esempio *freddo* e *caldo*. Gli altri spostano la lancetta e scoprono quanto si sono avvicinati. Sono disponibili 221 carte e tre modalità di gioco, a squadre, in duello e in cooperativa.

## Impostore

Da 3 a 12 giocatori. Tutti leggono la stessa parola segreta, tranne l’impostore. A turno si dice una sola parola, poi si discute e si vota. L’impostore scoperto può ancora indovinare la parola e rubare un punto. Come aiuto può leggere la categoria della parola, una parola simile ma diversa (*bottiglia* se quella segreta è *bicchiere*), oppure niente: si sceglie prima di dare le carte. Ci sono 720 parole in 12 categorie e fino a 3 impostori per partita.

## Topperia

Trova le dieci risposte di una classifica in dieci tentativi. Puoi giocare da solo o sfidare un amico a turno. Ci sono 200 classifiche con fonti e date di riferimento.

## Nomi, Cose, Animali e Città

Il telefono vibra come un cuore sempre più veloce, poi esce una lettera e si scrivono un nome, una cosa, un animale e una città che iniziano così. Il turno finisce come preferite: **col più veloce**, che tocca **Stop!** e ferma tutti (se nessuno riempie tutto decide il tempo), oppure **a tempo**, scrivendo fino all’ultimo secondo. Una parola vale 10 punti se l’hai solo tu, 5 se l’ha scritta anche un altro, 20 se sei l’unico ad averne trovata una. Una parola dubbia si contesta con ✕: se più di metà degli altri è d’accordo, non vale. Un errore di battitura si corregge toccando la parola, e i punti si ricalcolano. A tempo, chi ha finito tocca 🙈 e le sue parole diventano puntini: può posare il telefono senza farsi copiare. Si scelgono 3, 5 o 8 lettere e 60, 90, 120 o 180 secondi.

Le colonne si cambiano: da 1 a 12, prese tra 44 già pronte (cognomi, nazioni, mestieri, film, canzoni, scuse per il ritardo…) o inventate da voi.

- **Da solo**, contro il telefono. Il giudice delle parole sei tu.
- **Più telefoni**, da 2 a 12, sulla stessa rete Wi-Fi e con l’app installata. Uno tocca **Crea una stanza**, gli altri la vedono nell’elenco e la toccano. Se il router la nasconde, basta scrivere l’indirizzo che compare nella stanza. Chi perde la connessione rientra da solo al suo posto.

## FunCouple

Il gioco per la coppia, con la sua grafica e le sue impostazioni. Per ora si apre solo con un PIN, anche dal widget.

## Dati e aggiornamenti

Le partite funzionano offline. In quelle con più telefoni nomi e parole passano solo sulla rete locale, senza server esterni. Le preferenze e i progressi restano sul dispositivo. D Party Game si installa separatamente dalle app originali e non importa i salvataggi precedenti. I dati di FunCouple restano esclusi dai backup di Android. Il riconoscimento vocale facoltativo di Topperia usa il servizio configurato sul dispositivo. Gli aggiornamenti provengono dalle release GitHub di questo progetto.

## Sviluppo

Servono JDK 17 o successivo e Android SDK 36. FunCouple è il modulo `funcouple`: le sue immagini stanno cifrate in `funcouple/images.zip` e vanno estratte una volta con `python tools/funcouple_images.py`, che chiede la password. Poi esegui `./gradlew testDebugUnitTest assembleDebug`. Per la distribuzione configura in locale `keystore.properties` con `storeFile`, `storePassword`, `keyAlias` e `keyPassword`. Aggiorna `version.properties`, compila con `./gradlew assembleRelease` e usa PowerShell 7 con `./tools/package.ps1` per preparare APK, checksum e metadati in `build/distribution`.
