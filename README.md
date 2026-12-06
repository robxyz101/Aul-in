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
│   ├── requisiti/          # Documento di specifica dei requisiti (SRS)
│   └── progettazione/      # Documento di progettazione (SDD)
├── src/
│   └── main/java/it/unisa/diem/softeng/aulin/
│       ├── model/
│       ├── storage/
│       ├── service/
│       ├── ui/
│       └── Main.java
├── Doxyfile                # Configurazione di Doxygen
├── pom.xml                 # Configurazione di Maven
└── README.md
```
---
## Requisiti di sistema


- **JDK 8 con JavaFX incluso**, ad esempio Oracle JDK 8 oppure una distribuzione OpenJDK 8 con JavaFX (come Azul Zulu FX o Liberica Full). Il `pom.xml` non dichiara dipendenze JavaFX, perché JavaFX è fornito dal JDK.
- **Apache Maven 3** o superiore.
- **Doxygen**, facoltativo, solo per generare la documentazione del codice.


Il sistema è eseguibile su Windows, macOS e Linux.

---
## Comandi principali


Tutti i comandi vanno eseguiti dalla cartella principale del repository.


**Compilazione**
```bash
mvn compile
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
## Stato del progetto


| Fase                              | Stato         |
|-----------------------------------|---------------|
| Specifica dei requisiti           | Completata    |
| Design                            | Completata    |
| Design di dettaglio               | Completata    |
| Implementazione e unit testing    | In corso      |


Le classi sono attualmente **scheletri documentati con Doxygen**: il progetto compila, ma l'interfaccia grafica non è ancora operativa.






