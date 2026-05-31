# 🔍 FakeFinder - Analisi Forense di Immagini su Mobile

![Android](https://img.shields.io/badge/Android-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![Java](https://img.shields.io/badge/Java-ED8B00?style=for-the-badge&logo=java&logoColor=white)
![OpenCV](https://img.shields.io/badge/OpenCV-5C3EE8?style=for-the-badge&logo=opencv&logoColor=white)
![ONNX](https://img.shields.io/badge/ONNX-005CED?style=for-the-badge&logo=onnx&logoColor=white)

[cite_start]FakeFinder è un'applicazione Android nativa progettata per rilevare immagini generate dall'Intelligenza Artificiale (come le reti GAN)[cite: 17]. [cite_start]L'obiettivo del progetto è portare strumenti di analisi forense, tipicamente accessibili solo in ambienti desktop, direttamente sui dispositivi mobile[cite: 20].

[cite_start]Il sistema garantisce la totale privacy dell'utente eseguendo inferenze di Machine Learning e pesanti calcoli matematici interamente in locale (on-device), senza alcuna necessità di connessione internet[cite: 29, 140, 141].

## Caratteristiche Principali:

* [cite_start]**Privacy By Design (Offline 100%):** L'elaborazione avviene localmente sul dispositivo[cite: 140]. [cite_start]Nessuna immagine viene inviata a server esterni, azzerando i costi di infrastruttura cloud[cite: 142].
* [cite_start]**Analisi nel Dominio delle Frequenze:** Utilizzo della Trasformata Rapida di Fourier (FFT) per evidenziare artefatti periodici (aliasing) invisibili a occhio nudo[cite: 22, 148].
* [cite_start]**Machine Learning On-Device:** Inferenza locale tramite formato universale ONNX (modello `ai_detector_int8.onnx`)[cite: 137, 138].
* [cite_start]**Autenticazione e Sicurezza:** Sistema di registrazione/login isolato con persistenza locale (file `.properties`)[cite: 185, 199]. [cite_start]Le password sono protette crittograficamente tramite hashing **SHA-256**[cite: 95, 201].
* [cite_start]**Elaborazione Asincrona:** Architettura multithreading (`ExecutorService`) per garantire una User Experience fluida ed evitare il blocco della UI durante i calcoli intensivi[cite: 125, 154].

## Architettura:

[cite_start]Il nucleo dell'applicazione è gestito dalla classe `ImageAnalyzer`[cite: 151]. [cite_start]Quando l'utente seleziona una foto dalla galleria [cite: 124][cite_start], vengono eseguite due operazioni in parallelo in background[cite: 127]:

1. [cite_start]**Inferenza ML (ONNX Runtime):** Il modello analizza i pattern dell'immagine e restituisce un punteggio di probabilità sulla sua autenticità[cite: 129].
2. [cite_start]**Elaborazione Segnali (OpenCV):** La libreria OpenCV converte l'immagine dal dominio spaziale a quello delle frequenze calcolando la FFT[cite: 144, 166]. [cite_start]Viene generato uno spettrogramma visivo filtrando il rumore di fondo, escludendo il picco DC centrale e applicando una mappatura percettiva tramite la scala colori `COLORMAP_MAGMA`[cite: 171, 174, 176].

### Euristica di Valutazione:
[cite_start]L'app restituisce un verdetto visivo basato sulle seguenti probabilità[cite: 177]:
* [cite_start]🟢 **$\ge 96\%$**: Foto Autentica [cite: 178]
* [cite_start]🟡 **70% - 96%**: Immagine Sospetta [cite: 179]
* [cite_start]🔴 **$< 70\%$**: Probabile Fake [cite: 180]

## Requisiti di Sistema:

* [cite_start]**OS:** Android 8.0 (API Level 26) o superiore [cite: 25]
* [cite_start]**RAM:** Minimo 4 GB [cite: 27]
* [cite_start]**Spazio di archiviazione:** ~158 MB (incluso il modello onnx locale) [cite: 26]

## Contesto Accademico:
[cite_start]Questo progetto è stato sviluppato per il corso di **Mobile Programming** presso il Dipartimento di Matematica e Informatica dell'**Università degli Studi di Catania**[cite: 3, 4, 6].
