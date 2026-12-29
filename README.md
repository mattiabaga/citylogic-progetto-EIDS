# CityLogic

Simulatore di gestione urbana realizzato per il progetto di Elementi di Ingegneria del Software.

## Requisiti

- JDK 25 o superiore installato e disponibile nel terminale (`java -version`).
- Connessione Internet al primo avvio, per scaricare Maven e le dipendenze del progetto.

Non è necessario installare Maven: il progetto include Maven Wrapper.

## Scaricare il progetto

Per scaricare tutti i file senza installare Git:

1. Apri il [repository CityLogic su GitHub](https://github.com/mattiabaga/citylogic-progetto-EIDS/tree/settings).
2. Seleziona **Code > Download ZIP** e attendi il download.
3. Estrai lo ZIP in una cartella a scelta.

In alternativa, se Git è installato, esegui:

```sh
git clone --branch settings --single-branch https://github.com/mattiabaga/citylogic-progetto-EIDS.git
```

## Avviare CityLogic

Apri un terminale nella cartella del progetto, quella che contiene `pom.xml`, e avvia il comando relativo al tuo sistema operativo.

### Windows — avvio diretto

Fai doppio clic su `launch.bat` nella cartella del progetto. Il file avvia CityLogic usando il Maven Wrapper incluso. Se l'avvio fallisce, la finestra resta aperta per mostrare l'errore.

### Windows — PowerShell

```powershell
.\mvnw.cmd javafx:run
```

### Windows — Prompt dei comandi

```bat
mvnw.cmd javafx:run
```

### macOS e Linux

```sh
sh ./mvnw javafx:run
```

Maven compilerà il progetto e aprirà CityLogic. Al primo avvio il comando può impiegare più tempo perché scarica Maven e le dipendenze; agli avvii successivi usa i file già scaricati.

## Eseguire i test

Con il terminale aperto nella cartella del progetto:

```sh
sh ./mvnw test
```

Su Windows, usa invece:

```powershell
.\mvnw.cmd test
```
