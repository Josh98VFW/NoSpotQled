# Correttore Macchie — app per Google TV / Android TV

Mette sopra tutto ciò che vedi sul TV (app, YouTube, Netflix, digitale terrestre, HDMI) una o più
zone scure sfumate, per compensare una zona del pannello più chiara del resto.

## 1. Compilare l'APK (scegli un modo)

**A) Con GitHub, senza installare nulla**
1. Crea un repository su github.com e carica tutto il contenuto di questa cartella (anche la cartella nascosta `.github`).
2. La compilazione parte da sola (scheda **Actions**). Dopo circa 3 minuti apri l'esecuzione completata
   e scarica **CorrettoreMacchie-apk** in fondo alla pagina: dentro c'è `app-release.apk`.

**B) Con Android Studio**
Apri la cartella con *File > Open*, attendi la sincronizzazione, poi *Build > Build App Bundle(s) / APK(s) > Build APK(s)*.

## 2. Installarla sul TCL
1. Sul TV: *Impostazioni > Sistema > Info > Build del sistema operativo Android TV*, premi OK 7 volte per attivare le *Opzioni sviluppatore*.
2. Copia l'APK su una chiavetta USB e aprilo con un file manager (es. *File Commander* o *X-plore* dal Play Store).
   Se richiesto, consenti a quell'app di installare app sconosciute.
   In alternativa usa *Send Files to TV* dal telefono.

## 3. Dare il permesso "mostra sopra altre app"
All'avvio l'app prova ad aprire la schermata del permesso. Su molti Google TV quella schermata **non esiste**:
in quel caso il permesso si dà una volta sola con ADB da un PC sulla stessa rete Wi-Fi:

1. TV: *Opzioni sviluppatore* > attiva **Debug USB** e, se c'è, **Debug wireless/di rete**. Annota l'IP del TV
   (*Impostazioni > Rete e Internet > la tua rete*).
2. PC: scarica gli *SDK Platform-Tools* di Google, apri un terminale in quella cartella ed esegui:
   ```
   adb connect IP_DEL_TV
   adb shell appops set it.correttore.macchie SYSTEM_ALERT_WINDOW allow
   ```
   (accetta sul TV la richiesta di autorizzazione del PC).
   Puoi anche installare l'APK da qui: `adb install app-release.apk`.

## 4. Calibrare
Apri **Correttore Macchie**: compare uno sfondo grigio uniforme. **OK** cambia modalità, **Indietro** salva ed esce.

| Modalità | Comandi |
|---|---|
| Posizione | frecce: sposta il cerchio sulla macchia (tieni premuto per andare veloce) |
| Dimensione | ◀ ▶ larghezza, ▲ ▼ altezza |
| Intensità e sfumatura | ▲ ▼ quanto scurisce, ◀ ▶ quanto è morbido il bordo |
| Colore | ◀ ▶ se la macchia è azzurrina vai verso + (giallo), se è gialla verso − |
| Macchie | ◀ ▶ scegli, ▲ aggiungi, ▼ elimina (se le zone chiare sono più di una) |
| Sfondo di prova | ▲ ▼ sfondo più chiaro o più scuro, ◀ ▶ confronto con e senza correzione |
| Colore sfondo | ◀ ▶ grigio, azzurro, blu, ciano, verde, giallo, rosso, magenta |
| Attiva / disattiva | qualsiasi freccia |

Consigli:
- Centra prima il cerchio con il mirino rosso, poi regola l'intensità **senza** il contorno visibile.
- Verifica su più grigi (es. 20, 40, 80, 128): scegli il compromesso che va bene sui toni scuri, dove la macchia si nota di più.
- Calibra con la stessa modalità immagine e retroilluminazione che usi di solito. Se cambi retroilluminazione, ricontrolla l'intensità.
- Con il *Local dimming* attivo la macchia cambia intensità a seconda della scena: per una correzione costante conviene lasciarlo spento o su "Basso".
- Sui contenuti HDR la retroilluminazione sale: se la macchia torna visibile, alza un po' l'intensità.

La correzione si riattiva da sola quando accendi il TV. Se un aggiornamento del firmware la spegne, riapri l'app.

## 5. Evitare che il sistema chiuda l'app (consigliato)
Una volta sola, dal PC con ADB:
```
adb shell dumpsys deviceidle whitelist +it.correttore.macchie
adb shell cmd appops set it.correttore.macchie RUN_ANY_IN_BACKGROUND allow
adb shell cmd appops set it.correttore.macchie RUN_IN_BACKGROUND allow
```
L'app comunque si riavvia da sola: all'accensione, quando lo schermo esce dallo standby,
se viene chiusa dalle app recenti e con un controllo automatico ogni 15 minuti.
