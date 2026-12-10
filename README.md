# Aul-In


**Aul-In** è un'applicazione desktop per la gestione delle prenotazioni delle aule universitarie di un dipartimento. Consente di gestire le anagrafiche di edifici, aule e docenti, di registrare prenotazioni singole e ricorrenti senza sovrapposizioni e di informare i docenti via e-mail sulle operazioni che li riguardano.


Progetto del corso di **Ingegneria del Software** – Università degli Studi di Salerno, **Gruppo 7**.


## Gruppo di lavoro


**Gruppo 7**


| Nome    | Cognome    | E-mail                           | Github                                                  |
|---------|------------|----------------------------------|---------------------------------------------------------|
| Manuele | Russomanno | m.russomanno5@studenti.unisa.it  | [Manu-RS](https://github.com/Manu-RS)                   |
| Roberto | Pellegrino | r.pellegrino18@studenti.unisa.it | [robxyz101](https://github.com/robxyz101)               |
| Alessia | Sorgente   | a.sorgente18@studenti.unisa.it   | [alessia-sorgente](https://github.com/alessia-sorgente) |
| Mario   | Parrella   | m.parrella26@studenti.unisa.it   | [mariop5](https://github.com/mariop5)                   |

---


## Indice


- [Documentazione](#documentazione)
- [Funzionalità](#funzionalità)
- [Struttura del repository](#struttura-del-repository)
- [Requisiti di sistema](#requisiti-di-sistema)
- [Comandi principali](#comandi-principali)
- [Dati e configurazione](#dati-e-configurazione)
- [Configurazione delle notifiche e-mail](#configurazione-delle-notifiche-e-mail)
- [Stato del progetto](#stato-del-progetto)




---
## Documentazione


- [Specifica dei requisiti (SRS)](docs/requisiti/Aul-In_SRS_v1.0.pdf)
- [Documento di progettazione (SDD)](docs/progettazione/Aul-In_SDD_v1.0.pdf)
- Documentazione del codice: generabile con Doxygen (vedi [Comandi principali](#comandi-principali))


---
## Funzionalità


- **Prenotazioni singole e ricorrenti.** Inserimento, modifica e cancellazione di prenotazioni singole e di serie settimanali. Per una serie si può agire su una singola occorrenza, sulle occorrenze future o sull'intera serie.
- **Impostazioni.** Modalità di visualizzazione (normale, alto contrasto, riposo per gli occhi), attivazione delle notifiche, caricamento di un archivio da file e creazione di una copia di backup.
- **Notifiche e-mail (opzionali).** Conferma, modifica e cancellazione vengono comunicate al docente tramite SMTP, con un unico messaggio riepilogativo per le serie. Un invio non riuscito non annulla l'operazione e può essere ripetuto.


---
## Struttura del repository


```
Aul-in/
├── docs/
│   ├── requisiti/                          # Documento di specifica dei requisiti (SRS)
│   └── progettazione/                      # Documento di progettazione (SDD)
├── src/
│   ├── main/
│   │   ├── java/it/unisa/diem/softeng/aulin/
│   │   │   ├── model/                      # Entità del dominio e loro validazione
│   │   │   ├── storage/                    # Persistenza dell'archivio su file JSON
│   │   │   ├── service/                    # Logica applicativa e notifiche
│   │   │   ├── ui/                         # Interfaccia grafica JavaFX
│   │   │   └── Main.java                   # Punto di ingresso dell'applicazione
│   │   └── resources/it/unisa/diem/softeng/aulin/
│   │       ├── service/                    # Modello HTML delle e-mail di notifica
│   │       └── ui/
│   │           ├── fxml/                   # Viste delle sezioni e delle maschere
│   │           ├── css/                    # Foglio di stile di base e temi di visualizzazione
│   │           └── icone/                  # Icona dell'applicazione
│   └── test/java/it/unisa/diem/softeng/aulin/
│       ├── model/                          # Test delle entità
│       ├── service/                        # Test dei servizi applicativi
│       └── storage/                        # Test della persistenza su file
├── .gitignore                              # File esclusi dal controllo di versione
├── Doxyfile                                # Configurazione di Doxygen
├── pom.xml                                 # Configurazione di Maven
├── smtp.properties.esempio                 # Modello di configurazione SMTP, senza credenziali
└── README.md
```
---
## Requisiti di sistema


- **JDK 8 con JavaFX incluso**, ad esempio Oracle JDK 8 oppure una distribuzione OpenJDK 8 con JavaFX. Il `pom.xml` non dichiara dipendenze JavaFX, perché JavaFX è fornito dal JDK.
- **Apache Maven 3** o superiore.
- **Doxygen**, facoltativo, solo per generare la documentazione del codice.


Il sistema è eseguibile su Windows, macOS e Linux.

---
## Comandi principali


Tutti i comandi vanno eseguiti dalla cartella principale del repository.


**Download del repository**
```bash
git clone https://github.com/robxyz101/Aul-in.git
cd Aul-in
```


**Verifica dell'ambiente**: entrambi i comandi devono indicare Java 1.8.
```bash
java -version
mvn -version
```


**Compilazione**
```bash
mvn compile
```


**Esecuzione degli unit test**
```bash
mvn test
```


**Avvio dell'applicazione dai sorgenti**
```bash
mvn compile exec:java
```


**Creazione del pacchetto eseguibile**: produce `target/aulin-1.0.jar` e copia le librerie necessarie in `target/lib/`.
```bash
mvn package
```


**Avvio del pacchetto eseguibile**: il file `.jar` deve restare nella stessa cartella di `lib/`.
```bash
java -jar target/aulin-1.0.jar
```


**Generazione della documentazione Doxygen**: l'output è in `docs/doxygen/html/index.html`.
```bash
doxygen Doxyfile
```


**Pulizia dei file generati dalla build**
```bash
mvn clean
```


---
## Dati e configurazione


L'applicazione salva i propri dati nella cartella `.aulin` della home dell'utente:


| File                         | Contenuto                                                                 |
|------------------------------|---------------------------------------------------------------------------|
| `~/.aulin/archivio.json`     | Archivio di edifici, aule, docenti e prenotazioni.                        |
| `~/.aulin/impostazioni.json` | Preferenze dell'operatore (modalità di visualizzazione, notifiche).        |
| `~/.aulin/smtp.properties`   | Facoltativo: configurazione del server SMTP per l'invio delle notifiche.   |




- Se l'archivio esistente è illeggibile o danneggiato, l'applicazione lo segnala senza sovrascriverlo.
- **Senza `smtp.properties`** l'applicazione funziona normalmente, ma senza inviare notifiche.


---
## Configurazione delle notifiche e-mail


Le notifiche ai docenti vengono inviate solo se nella cartella `~/.aulin` è presente il file `smtp.properties`. Il file contiene le credenziali del server di posta, quindi **non fa parte del repository**: nel repository è presente soltanto il modello `smtp.properties.esempio`, con valori segnaposto.


**1. Creare la cartella `.aulin`**, se non esiste ancora, e copiarvi il modello.

Windows (PowerShell):
```powershell
New-Item -ItemType Directory -Force "$HOME\.aulin"
Copy-Item smtp.properties.esempio "$HOME\.aulin\smtp.properties"
```

macOS e Linux:
```bash
mkdir -p ~/.aulin
cp smtp.properties.esempio ~/.aulin/smtp.properties
```


**2. Inserire le credenziali.** Aprire `~/.aulin/smtp.properties` con un editor di testo e sostituire `placeholder@gmail.com` con l'indirizzo mail dell'account di Aul-In, e `PLACEHOLDER_PASSWORD` con la password per le app dell'account di Aul-In, senza spazi. Le credenziali verrano comunicate dal gruppo in privato.


**3. Verificare le altre chiavi.**

| Chiave                        | Significato                                                        |
|-------------------------------|--------------------------------------------------------------------|
| `mail.smtp.host`              | Server SMTP (`smtp.gmail.com`).                                     |
| `mail.smtp.port`              | Porta del server (`587`).                                           |
| `mail.smtp.auth`              | Autenticazione richiesta (`true`).                                  |
| `mail.smtp.starttls.enable`   | Connessione cifrata con STARTTLS (`true`).                          |
| `mail.smtp.ssl.protocols`     | Protocollo di cifratura (`TLSv1.2`).                                |
| `mail.smtp.user`              | Indirizzo mail dell'account usato per l'invio.                           |
| `aulin.smtp.password`         | Password per le app dell'account.                                   |
| `aulin.mittente`              | Nome e indirizzo mostrati come mittente delle notifiche.            |


**4. Avviare l'applicazione.** All'avvio Aul-In legge `smtp.properties` e invia le notifiche a ogni conferma, modifica o cancellazione di una prenotazione. Le notifiche si possono disattivare in qualsiasi momento dalla sezione Impostazioni.


---
## Stato del progetto


| Fase                              | Stato         |
|-----------------------------------|---------------|
| Specifica dei requisiti           | Completata    |
| Design                            | Completata    |
| Design di dettaglio               | Completata    |
| Implementazione e unit testing    | In corso      |