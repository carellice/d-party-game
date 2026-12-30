<p align="center"><img src="docs/icon.png" width="124" alt="Icona di D Party Game"></p>

# D Party Game

Quattro giochi in italiano per Android, su un solo telefono. Scegli una scatola oppure tocca **Scegli per noi** e lascia decidere al dado (FunCouple, che è solo per due, resta fuori dal sorteggio).

[Scarica l’APK per Android 8 o successivo](https://github.com/carellice/d-party-game/releases/latest)

## Onda Lunga

Il Sensitivo guarda il bersaglio e dà un indizio tra due estremi, per esempio *freddo* e *caldo*. Gli altri spostano la lancetta e scoprono quanto si sono avvicinati. Sono disponibili 221 carte e tre modalità di gioco, a squadre, in duello e in cooperativa.

## Impostore

Da 3 a 12 giocatori. Tutti leggono la stessa parola segreta, tranne l’impostore. A turno si dice una sola parola, poi si discute e si vota. L’impostore scoperto può ancora indovinare la parola e rubare un punto. Come aiuto può leggere la categoria della parola, una parola simile ma diversa (*bottiglia* se quella segreta è *bicchiere*), oppure niente: si sceglie prima di dare le carte. Ci sono 720 parole in 12 categorie e fino a 3 impostori per partita.

## Topperia

Trova le dieci risposte di una classifica in dieci tentativi. Puoi giocare da solo o sfidare un amico a turno. Ci sono 200 classifiche con fonti e date di riferimento.

## FunCouple

Il gioco per la coppia, con la sua grafica e le sue impostazioni. Per ora si apre solo con un PIN, anche dal widget.

## Dati e aggiornamenti

Le partite funzionano offline. Le preferenze e i progressi restano sul dispositivo. D Party Game si installa separatamente dalle app originali e non importa i salvataggi precedenti. I dati di FunCouple restano esclusi dai backup di Android. Il riconoscimento vocale facoltativo di Topperia usa il servizio configurato sul dispositivo. Gli aggiornamenti provengono dalle release GitHub di questo progetto.

## Sviluppo

Servono JDK 17 o successivo e Android SDK 36. FunCouple è il modulo `funcouple`: le sue immagini stanno cifrate in `funcouple/images.zip` e vanno estratte una volta con `python tools/funcouple_images.py`, che chiede la password. Poi esegui `./gradlew testDebugUnitTest assembleDebug`. Per la distribuzione configura in locale `keystore.properties` con `storeFile`, `storePassword`, `keyAlias` e `keyPassword`. Aggiorna `version.properties`, compila con `./gradlew assembleRelease` e usa PowerShell 7 con `./tools/package.ps1` per preparare APK, checksum e metadati in `build/distribution`.
