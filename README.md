<p align="center"><img src="docs/icon.png" width="124" alt="Icona di D Party Game"></p>

# D Party Game

Due giochi in italiano per Android, su un solo telefono. Scegli una sfida oppure tocca **Scegli per noi** per sorteggiare il gioco.

[Scarica l’APK per Android 8 o successivo](https://github.com/carellice/d-party-game/releases/latest)

## Onda Lunga

Il Sensitivo guarda il bersaglio e dà un indizio tra due estremi, per esempio *freddo* e *caldo*. Gli altri spostano la lancetta e scoprono quanto si sono avvicinati. Sono disponibili 221 carte e tre modalità di gioco, a squadre, in duello e in cooperativa.

## Topperia

Trova le dieci risposte di una classifica in dieci tentativi. Puoi giocare da solo o sfidare un amico a turno. Ci sono 200 classifiche con fonti e date di riferimento.

## Dati e aggiornamenti

Le partite funzionano offline. Le preferenze e i progressi restano sul dispositivo. D Party Game si installa separatamente dalle app originali e non importa i salvataggi precedenti. Il riconoscimento vocale facoltativo di Topperia usa il servizio configurato sul dispositivo. Gli aggiornamenti provengono dalle release GitHub di questo progetto.

## Sviluppo

Servono JDK 17 o successivo e Android SDK 36. Esegui `./gradlew testDebugUnitTest assembleDebug`. Per la distribuzione configura in locale `keystore.properties` con `storeFile`, `storePassword`, `keyAlias` e `keyPassword`. Aggiorna `version.properties`, compila con `./gradlew assembleRelease` e usa PowerShell 7 con `./tools/package.ps1` per preparare APK, checksum e metadati in `build/distribution`.
