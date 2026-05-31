# 🔍 FakeFinder - Analisi Forense di Immagini su Mobile

![Android](https://img.shields.io/badge/Android-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![Java](https://img.shields.io/badge/Java-ED8B00?style=for-the-badge&logo=java&logoColor=white)
![OpenCV](https://img.shields.io/badge/OpenCV-5C3EE8?style=for-the-badge&logo=opencv&logoColor=white)
![ONNX](https://img.shields.io/badge/ONNX-005CED?style=for-the-badge&logo=onnx&logoColor=white)

FakeFinder è un'applicazione Android nativa progettata per rilevare immagini generate dall'Intelligenza Artificiale (come le reti GAN).
L'obiettivo del progetto è portare strumenti di analisi forense, tipicamente accessibili solo in ambienti desktop, direttamente sui dispositivi mobile.

Il sistema garantisce la totale privacy dell'utente eseguendo inferenze di Machine Learning e pesanti calcoli matematici interamente in locale (on-device), senza alcuna necessità di connessione internet.

## Caratteristiche Principali:

* **Privacy By Design (Offline 100%):** L'elaborazione avviene localmente sul dispositivo. Nessuna immagine viene inviata a server esterni, azzerando i costi di infrastruttura cloud.
* **Analisi nel Dominio delle Frequenze:** Utilizzo della Trasformata Rapida di Fourier (FFT) per evidenziare artefatti periodici (aliasing) invisibili a occhio nudo.
* **Machine Learning On-Device:** Inferenza locale tramite formato universale ONNX (modello `ai_detector_int8.onnx`).
* **Autenticazione e Sicurezza:** Sistema di registrazione/login isolato con persistenza locale (file `.properties`). Le password sono protette crittograficamente tramite hashing **SHA-256**.
* **Elaborazione Asincrona:** Architettura multithreading (`ExecutorService`) per garantire una User Experience fluida ed evitare il blocco della UI durante i calcoli intensivi.

## Architettura:

Il nucleo dell'applicazione è gestito dalla classe `ImageAnalyzer`. Quando l'utente seleziona una foto dalla galleria, vengono eseguite due operazioni in parallelo in background:

1. **Inferenza ML (ONNX Runtime):** Il modello analizza i pattern dell'immagine e restituisce un punteggio di probabilità sulla sua autenticità.
2. **Elaborazione Segnali (OpenCV):** La libreria OpenCV converte l'immagine dal dominio spaziale a quello delle frequenze calcolando la FFT. Viene generato uno spettrogramma visivo filtrando il rumore di fondo, escludendo il picco DC centrale e applicando una mappatura percettiva tramite la scala colori `COLORMAP_MAGMA`.

### Euristica di Valutazione:
L'app restituisce un verdetto visivo basato sulle seguenti probabilità:
* 🟢 **$\ge 96\%$**: Foto Autentica
* 🟡 **70% - 96%**: Immagine Sospetta
* 🔴 **$< 70\%$**: Probabile Fake

## Requisiti di Sistema:

* **OS:** Android 8.0 (API Level 26) o superiore
* **RAM:** Minimo 4 GB
* **Spazio di archiviazione:** ~158 MB (incluso il modello onnx locale)

## Contesto Accademico:
Questo progetto è stato sviluppato per il corso di **Mobile Programming** presso il Dipartimento di Matematica e Informatica dell'**Università degli Studi di Catania**.
