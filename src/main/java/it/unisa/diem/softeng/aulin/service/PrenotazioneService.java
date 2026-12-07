package it.unisa.diem.softeng.aulin.service;

import it.unisa.diem.softeng.aulin.model.Aula;
import it.unisa.diem.softeng.aulin.model.Docente;
import it.unisa.diem.softeng.aulin.model.Formati;
import it.unisa.diem.softeng.aulin.model.Prenotazione;
import it.unisa.diem.softeng.aulin.model.TipoAttivita;
import it.unisa.diem.softeng.aulin.model.ValidazioneException;
import it.unisa.diem.softeng.aulin.storage.ArchivioDati;
import it.unisa.diem.softeng.aulin.storage.ArchivioException;

import java.time.LocalDate;
import java.time.LocalTime;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.UUID;


/**
 * @brief Servizio applicativo per la gestione del ciclo di vita delle prenotazioni.
 *
 * Coordina creazione, modifica e cancellazione di prenotazioni singole e ricorrenti settimanali,
 * garantendo l'assenza di sovrapposizioni per aula e per docente, il rispetto del vincolo
 * sulle date non passate, l'integrità referenziale verso le anagrafiche esistenti,
 * l'atomicità delle operazioni multi-occorrenza con ripristino in caso di errore di persistenza
 * e l'invio di una singola notifica riepilogativa per operazione tramite NotificaService.
 *
 * @invariant archivio != null
 * @invariant notificaService != null
 *
 * @see Prenotazione
 * @see ArchivioDati
 * @see NotificaService
 * @see SovrapposizioneException
 */
public class PrenotazioneService {

    private final ArchivioDati archivio;
    private final NotificaService notificaService;

    /**
     * @brief Costruisce il servizio prenotazioni fornendo l'archivio dati e il servizio di notifica.
     *
     * @param[in] archivio Astrazione dell'archivio dati su cui leggere e persistere le prenotazioni.
     * @param[in] notificaService Astrazione del servizio di notifica ai docenti (mai null: usare NotificaNullService se disabilitato).
     *
     * @pre archivio != null && notificaService != null
     *
     * @post Il servizio è pronto a gestire le operazioni sulle prenotazioni.
     */
    public PrenotazioneService(ArchivioDati archivio, NotificaService notificaService) {
        //defensive programming: le assert fungono da "rete di sicurezza" per verificare che il contratto sia rispettato.
       assert archivio != null : "precondizione violata: archivio null";
       assert notificaService != null : "precondizione violata: notificaService null";
       this.archivio = archivio;
       this.notificaService = notificaService;
   }

    /**
     * @brief Crea, valida e salva una nuova prenotazione singola, inviando la notifica di conferma al docente.
     *
     * @param[in] codiceAula Codice identificativo dell'aula da prenotare.
     * @param[in] emailDocente E-mail identificativa del docente richiedente.
     * @param[in] tipologia Tipologia dell'attività didattica o accademica.
     * @param[in] denominazione Titolo o descrizione dell'attività.
     * @param[in] data Giorno della prenotazione.
     * @param[in] inizio Orario di inizio dell'occupazione.
     * @param[in] fine Orario di fine dell'occupazione.
     *
     * @pre Aula e docente esistono nell'archivio.
     * @pre data != null && !data.isBefore(LocalDate.now())
     * @pre inizio != null && fine != null && fine.isAfter(inizio)
     * @pre Non esistono prenotazioni sovrapposte per la stessa aula o per lo stesso docente.
     *
     * @return Esito dell'invio della notifica di conferma al docente.
     *
     * @post Se l'operazione riesce, la prenotazione è salvata nell'archivio e la notifica di conferma è stata richiesta;
     *       in caso di conflitto o errore di salvataggio l'archivio resta invariato.
     *
     * @throws ValidazioneException Se i dati non rispettano le invarianti di dominio, la data è passata o un riferimento non esiste.
     * @throws SovrapposizioneException Se l'aula o il docente risultano già occupati nella fascia richiesta.
     * @throws ArchivioException Se il salvataggio dell'archivio fallisce.
     */
    public EsitoInvio creaPrenotazioneSingola(String codiceAula, String emailDocente,
                                              TipoAttivita tipologia, String denominazione, 
                                              LocalDate data, LocalTime inizio, LocalTime fine)
            throws SovrapposizioneException, ArchivioException {
        
        Aula aula = trovaAula(codiceAula);
        Docente docente = trovaDocente(emailDocente);
        verificaData(data, "data");
        
        Prenotazione nuova = new Prenotazione(aula, docente, tipologia, denominazione, data, inizio, fine);
        List<Prenotazione> candidate = Collections.singletonList(nuova); //wrapping di una sola prenotazione in una lista immutabile di un solo elemento
        List<Prenotazione> conflitti = verificaConflitti(candidate, Collections.<String>emptySet());
        
        if(!conflitti.isEmpty())
            throw new SovrapposizioneException(conflitti);
        
        List<Prenotazione> nuovoElenco = new ArrayList<>(archivio.getPrenotazioni());
        nuovoElenco.add(nuova);
        registra(nuovoElenco);
        
        return notificaService.inviaConferma(candidate);
    }

    /**
     * @brief Genera, valida e salva una serie di prenotazioni ricorrenti settimanali.
     *
     * Genera una prenotazione ogni sette giorni da dataInizio fino a dataFine inclusa,
     * condividendo un unico idSerie. Verifica i conflitti su tutte le occorrenze prima di
     * modificare l'archivio: se almeno una occorrenza è in conflitto l'intera serie viene rifiutata.
     *
     * @param[in] codiceAula Codice identificativo dell'aula.
     * @param[in] emailDocente E-mail identificativa del docente.
     * @param[in] tipologia Tipologia dell'attività.
     * @param[in] denominazione Denominazione dell'attività.
     * @param[in] dataInizio Data della prima occorrenza della serie.
     * @param[in] dataFine Data di termine della ricorrenza (inclusa).
     * @param[in] inizio Orario di inizio comune a tutte le occorrenze.
     * @param[in] fine Orario di fine comune a tutte le occorrenze.
     *
     * @pre Aula e docente esistono nell'archivio.
     * @pre dataInizio != null && !dataInizio.isBefore(LocalDate.now())
     * @pre dataFine != null && !dataFine.isBefore(dataInizio)
     * @pre inizio != null && fine != null && fine.isAfter(inizio)
     *
     * @return Esito dell'invio dell'unica notifica riepilogativa della serie.
     *
     * @post Tutte le occorrenze della serie sono salvate in un'unica operazione atomica senza sovrapposizioni;
     *       in caso di conflitto o errore di salvataggio nessuna occorrenza viene aggiunta.
     *
     * @throws ValidazioneException Se i dati sono invalidi, le date violano i vincoli o un riferimento non esiste.
     * @throws SovrapposizioneException Se almeno una occorrenza entra in conflitto con prenotazioni esistenti.
     * @throws ArchivioException Se il salvataggio dell'archivio fallisce.
     */
    public EsitoInvio creaPrenotazioneRicorrente(String codiceAula, String emailDocente,
                                                 TipoAttivita tipologia, String denominazione,
                                                 LocalDate dataInizio, LocalDate dataFine,
                                                 LocalTime inizio, LocalTime fine)
            throws SovrapposizioneException, ArchivioException {
        
        Aula aula = trovaAula(codiceAula);
        Docente docente = trovaDocente(emailDocente);
        verificaData(dataInizio, "data");
        
        if(dataFine == null)
            throw new ValidazioneException("dataFine", "Indicare la data di termine della ricorrenza.");
        
        if (dataFine.isBefore(dataInizio))
            throw new ValidazioneException("dataFine", "La data di termine della ricorrenza non può precedere la data della prima occorrenza.");
        
        String idSerie = UUID.randomUUID().toString();
        List<Prenotazione> occorrenze = new ArrayList<>();
        
        for(LocalDate d = dataInizio; !d.isAfter(dataFine); d = d.plusWeeks(1))
            occorrenze.add(new Prenotazione(aula, docente, tipologia, denominazione, d, inizio, fine, idSerie));
        
        List<Prenotazione> conflitti = verificaConflitti(occorrenze, Collections.<String>emptySet());
        if(!conflitti.isEmpty())
            throw new SovrapposizioneException(conflitti);
        
        List<Prenotazione> nuovoElenco = new ArrayList<>(archivio.getPrenotazioni());
        nuovoElenco.addAll(occorrenze);
        registra(nuovoElenco);
        
        return notificaService.inviaConferma(occorrenze);
    }            

    /**
     * @brief Modifica una singola prenotazione (o una singola occorrenza di una serie) verificando i conflitti.
     *
     * Se la prenotazione appartiene a una serie ricorrente, la modifica riguarda esclusivamente
     * l'occorrenza specificata, che mantiene invariati il proprio id e idSerie.
     * Il controllo conflitti esclude l'occorrenza stessa dal confronto.
     *
     * @param[in] idPrenotazione Identificativo univoco della prenotazione da modificare.
     * @param[in] codiceAula Nuovo codice dell'aula.
     * @param[in] emailDocente Nuova e-mail del docente.
     * @param[in] tipologia Nuova tipologia di attività.
     * @param[in] denominazione Nuova denominazione dell'attività.
     * @param[in] data Nuova data dell'occorrenza.
     * @param[in] inizio Nuovo orario di inizio.
     * @param[in] fine Nuovo orario di fine.
     *
     * @pre Esiste nell'archivio una prenotazione con idPrenotazione.
     * @pre I nuovi riferimenti (aula e docente) esistono nell'archivio.
     * @pre data non è antecedente alla data attuale e fine.isAfter(inizio).
     *
     * @return Esito dell'invio della notifica di modifica al docente.
     *
     * @post L'occorrenza è aggiornata e l'archivio salvato senza sovrapposizioni;
     *       in caso di conflitto o errore di salvataggio lo stato precedente è preservato.
     *
     * @throws ValidazioneException Se idPrenotazione non esiste o uno dei nuovi parametri non è valido.
     * @throws SovrapposizioneException Se i nuovi dati generano un conflitto di aula o docente.
     * @throws ArchivioException Se il salvataggio dell'archivio fallisce.
     */
    public EsitoInvio modificaSingolaOccorrenza(String idPrenotazione, String codiceAula, String emailDocente,
                                                TipoAttivita tipologia, String denominazione,
                                                LocalDate data, LocalTime inizio, LocalTime fine)
            throws SovrapposizioneException, ArchivioException {
        
        Prenotazione originale = trovaPrenotazione(idPrenotazione);
        Aula aula = trovaAula(codiceAula);
        Docente docente = trovaDocente(emailDocente);
        
        if(data != null && !data.equals(originale.getData())) 
            verificaData(data, "data");
        
        Prenotazione candidata = new Prenotazione(originale.getId(), aula, docente, tipologia, denominazione,
                                                  data, inizio, fine, originale.getIdSerie());
        
        List<Prenotazione> candidate = Collections.singletonList(candidata);
        List<Prenotazione> conflitti = verificaConflitti(candidate, Collections.singleton(originale.getId()));
        
        if(!conflitti.isEmpty())
            throw new SovrapposizioneException(conflitti);
        
        List<Prenotazione> daModificare = Collections.singletonList(originale);
        applicaModifiche(daModificare, candidate);
        
        return notificaService.inviaModifica(daModificare);
    }

    /**
     * @brief Modifica atomicamente un'occorrenza di una serie ricorrente e tutte le occorrenze successive.
     *
     * Seleziona tutte le prenotazioni aventi lo stesso idSerie della prenotazione indicata
     * e data non antecedente a quella dell'occorrenza selezionata, mantenendo la data propria di ciascuna
     * occorrenza e applicando i nuovi valori di aula, docente, tipologia, denominazione e orari.
     * Il controllo conflitti verifica tutte le occorrenze candidate in blocco escludendo i propri id originali.
     *
     * @param[in] idPrenotazione Identificativo dell'occorrenza a partire dalla quale applicare la modifica.
     * @param[in] codiceAula Nuovo codice dell'aula per tutte le occorrenze selezionate.
     * @param[in] emailDocente Nuova e-mail del docente per tutte le occorrenze selezionate.
     * @param[in] tipologia Nuova tipologia di attività.
     * @param[in] denominazione Nuova denominazione dell'attività.
     * @param[in] inizio Nuovo orario di inizio.
     * @param[in] fine Nuovo orario di fine.
     *
     * @pre Esiste una prenotazione ricorrente (isRicorrente() == true) con idPrenotazione.
     * @pre I nuovi riferimenti esistono nell'archivio e fine.isAfter(inizio).
     *
     * @return Esito dell'invio dell'unica notifica riepilogativa di modifica.
     *
     * @post Tutte le occorrenze con lo stesso idSerie e data >= data dell'occorrenza selezionata sono aggiornate
     *       e salvate in un'unica operazione atomica; le occorrenze precedenti restano invariate.
     *
     * @throws ValidazioneException Se la prenotazione non esiste, non è ricorrente o i nuovi dati non sono validi.
     * @throws SovrapposizioneException Se almeno una occorrenza futura entra in conflitto con altre prenotazioni.
     * @throws ArchivioException Se il salvataggio dell'archivio fallisce.
     */
    public EsitoInvio modificaOccorrenzeFuture(String idPrenotazione, String codiceAula, String emailDocente,
                                               TipoAttivita tipologia, String denominazione,
                                               LocalTime inizio, LocalTime fine)
            throws SovrapposizioneException, ArchivioException {
        
        Prenotazione selezionata = trovaPrenotazione(idPrenotazione);
        Aula aula = trovaAula(codiceAula);
        Docente docente = trovaDocente(emailDocente);
        
        List<Prenotazione> daModificare = occorrenzeDa(selezionata);
        List<Prenotazione> candidate = new ArrayList<>();
        Set<String> daEscludere = new HashSet<>();
        
        for(Prenotazione p : daModificare){
            candidate.add(new Prenotazione(p.getId(), aula, docente, tipologia, denominazione, p.getData(), inizio, fine, p.getIdSerie()));
            daEscludere.add(p.getId());
        }
        
        List<Prenotazione> conflitti = verificaConflitti(candidate, daEscludere);
        
        if(!conflitti.isEmpty())
            throw new SovrapposizioneException(conflitti);
        
        applicaModifiche(daModificare, candidate);
        
        return notificaService.inviaModifica(daModificare);
    }

    /**
     * @brief Cancella una singola prenotazione (o una singola occorrenza di una serie) e notifica il docente.
     *
     * @param[in] idPrenotazione Identificativo univoco della prenotazione da cancellare.
     *
     * @pre idPrenotazione != null && !idPrenotazione.trim().isEmpty() ed esiste in archivio.
     *
     * @return Esito dell'invio della notifica di cancellazione.
     *
     * @post La sola prenotazione indicata è rimossa dall'archivio e salvata; eventuali altre occorrenze della stessa serie restano intatte.
     *       In caso di errore di salvataggio lo stato in memoria viene ripristinato.
     *
     * @throws ValidazioneException Se idPrenotazione è nullo/vuoto o non corrisponde ad alcuna prenotazione.
     * @throws ArchivioException Se il salvataggio dell'archivio fallisce.
     */
    public EsitoInvio cancellaSingolaOccorrenza(String idPrenotazione) throws ArchivioException {
        Prenotazione p = trovaPrenotazione(idPrenotazione);
        
        return rimuovi(Collections.singletonList(p));
    }

    /**
     * @brief Cancella l'occorrenza selezionata di una serie ricorrente e tutte le occorrenze successive.
     *
     * Le occorrenze della serie con data strettamente antecedente a quella dell'occorrenza selezionata
     * restano invariate nell'archivio.
     *
     * @param[in] idPrenotazione Identificativo dell'occorrenza da cui avviare la cancellazione.
     *
     * @pre Esiste una prenotazione ricorrente (isRicorrente() == true) con idPrenotazione.
     *
     * @return Esito dell'invio dell'unica notifica riepilogativa di cancellazione.
     *
     * @post Tutte le occorrenze della serie con data >= data dell'occorrenza selezionata sono rimosse e salvate atomicamente;
     *       in caso di errore di salvataggio le occorrenze sono ripristinate in memoria.
     *
     * @throws ValidazioneException Se la prenotazione non esiste o non appartiene a una serie ricorrente.
     * @throws ArchivioException Se il salvataggio dell'archivio fallisce.
     */
    public EsitoInvio cancellaOccorrenzeFuture(String idPrenotazione) throws ArchivioException {
        Prenotazione selezionata = trovaPrenotazione(idPrenotazione);
        
        return rimuovi(occorrenzeDa(selezionata));
    }

    /**
     * @brief Cancella tutte le occorrenze appartenenti a una specifica serie ricorrente.
     *
     * @param[in] idSerie Identificativo univoco della serie ricorrente da eliminare integralmente.
     *
     * @pre idSerie != null && !idSerie.trim().isEmpty() ed esiste almeno una prenotazione con tale idSerie.
     *
     * @return Esito dell'invio dell'unica notifica riepilogativa di cancellazione.
     *
     * @post Tutte le prenotazioni con il dato idSerie sono rimosse dall'archivio e salvate atomicamente;
     *       in caso di errore di salvataggio lo stato precedente viene ripristinato.
     *
     * @throws ValidazioneException Se idSerie è nullo/vuoto o non corrisponde ad alcuna serie presente in archivio.
     * @throws ArchivioException Se il salvataggio dell'archivio fallisce.
     */
    public EsitoInvio cancellaInteraSerie(String idSerie) throws ArchivioException {
        List<Prenotazione> occorrenze = archivio.getPrenotazioniPerSerie(idSerie);
        
        if(occorrenze.isEmpty())
            throw new ValidazioneException("prenotazione", "La serie indicata non esiste più.");
        
        return rimuovi(occorrenze);
    }

    /**
     * @brief Richiede il reinvio dell'ultima notifica e-mail non recapitata delegando a NotificaService.
     *
     * Espone l'operazione all'interfaccia evitando che i controller dipendano direttamente da NotificaService.
     *
     * @return Esito del tentativo di reinvio.
     *
     * @post Nessun dato dell'archivio viene modificato.
     */
    public EsitoInvio reinviaNotifica() {
        return notificaService.reinviaNotifica();
    }

    
    
    
 //---------------- Metodi privati di supporto----------------   
    
    
   
    /**
     * @brief Verifica se una o più prenotazioni candidate si sovrappongono a prenotazioni esistenti nell'archivio.
     *
     * Confronta ciascuna candidata con le prenotazioni presenti in archivio nella medesima data
     * aventi la stessa aula o lo stesso docente, escludendo dal confronto le prenotazioni
     * il cui id appartiene a daEscludere (usato in fase di modifica).
     *
     * @param[in] candidate Lista delle prenotazioni candidate da verificare.
     * @param[in] daEscludere Insieme degli identificativi di prenotazioni esistenti da escludere dal controllo (vuoto in creazione).
     *
     * @pre candidate != null && daEscludere != null
     *
     * @return Lista delle prenotazioni dell'archivio in conflitto con almeno una candidata (vuota se nessun conflitto).
     *
     * @post Lo stato dell'archivio non viene modificato.
     */
    private List<Prenotazione> verificaConflitti(List<Prenotazione> candidate, Set<String> daEscludere) {
        
        List<Prenotazione> conflitti = new ArrayList<>();
        Set<String> idConflittiSegnalati = new HashSet<>();
        
        for(Prenotazione candidata : candidate){
            for(Prenotazione other : archivio.getPrenotazioniPerData(candidata.getData())){
                if(daEscludere.contains(other.getId()) || other.getId().equals(candidata.getId())){
                    continue;   //si scartano subito i casi da saltare per non scrivere una condizione troppo lunga
                }
                
                boolean stessaRisorsa = other.getAula().equals(candidata.getAula()) ||
                                        other.getDocente().equals(candidata.getDocente());
                
                if(stessaRisorsa && candidata.siSovrapponeA(other) && idConflittiSegnalati.add(other.getId())){
                    conflitti.add(other);
                }          
            }
        }
        
        return conflitti;
    }
    
    /**
     * @brief Rimuove le prenotazioni, salva e notifica la cancellazione.
     * 
     * @param daRimuovere prenotazioni da cancellare
     * @return l'esito della notifica
     * @throws ArchivioException se il salvataggio non riesce; l'elenco precedente è ripristinato
     */
    private EsitoInvio rimuovi(List<Prenotazione> daRimuovere) throws ArchivioException{
        Set<String> id = new HashSet<>();
        
        for(Prenotazione p : daRimuovere){
            id.add(p.getId());
        }
        
        List<Prenotazione> nuovoElenco = new ArrayList<>();
        for(Prenotazione p : archivio.getPrenotazioni()){
            if(!id.contains(p.getId()))
                nuovoElenco.add(p);
        }
        registra(nuovoElenco);
        return notificaService.inviaCancellazione(daRimuovere);
    }
    
    /**
     * @brief Registra il nuovo elenco e salva; se il salvataggio fallisce ripristina l'elenco precedente e rilancia l'eccezione.
     */
    private void registra(List<Prenotazione> nuovoElenco) throws ArchivioException{
        List<Prenotazione> precedente = archivio.getPrenotazioni();
        archivio.setPrenotazioni(nuovoElenco);
        
        try{
            archivio.salva();
        } catch (ArchivioException e) {
            archivio.setPrenotazioni(precedente);
            throw e;
        }
    }
    
    /**
     * @brief Applica alle prenotazioni i valori delle candidate e salva; se il salvataggio fallisce ripristina i valori precedenti.
     */
    private void applicaModifiche(List<Prenotazione> daModificare, List<Prenotazione> candidate) throws ArchivioException {
        List<Prenotazione> valoriPrecedenti = new ArrayList<>();
        for (Prenotazione p : daModificare) {
            valoriPrecedenti.add(new Prenotazione(p.getId(), p.getAula(), p.getDocente(), p.getTipologia(),
                    p.getDenominazione(), p.getData(), p.getOrarioInizio(), p.getOrarioFine(), p.getIdSerie()));
        }
        for (int i = 0; i < daModificare.size(); i++) {
            copiaValori(candidate.get(i), daModificare.get(i));
        }
        archivio.setPrenotazioni(archivio.getPrenotazioni());
        try {
            archivio.salva();
        } catch (ArchivioException e) {
            for (int i = 0; i < daModificare.size(); i++) {
                copiaValori(valoriPrecedenti.get(i), daModificare.get(i));
            }
            archivio.setPrenotazioni(archivio.getPrenotazioni());
            throw e;
        }
    }

    
    /**
     * @brief Applica alla prenotazione {@code to} i valori modificabili della prenotazione {@code from}.
     *
     * @param from prenotazione con i valori da copiare
     * @param to  prenotazione da aggiornare
     */
    private static void copiaValori(Prenotazione from, Prenotazione to) {
        to.modifica(from.getAula(), from.getDocente(), from.getTipologia(), from.getDenominazione(), from.getData(),
                from.getOrarioInizio(), from.getOrarioFine());
    }
    
    /**
     * @return le occorrenze della serie con data non antecedente a quella
     *         della prenotazione selezionata
     * @throws ValidazioneException se la prenotazione non appartiene a una serie:
     *                              le prenotazioni singole si gestiscono con i
     *                              metodi sulla singola occorrenza
     */
    private List<Prenotazione> occorrenzeDa(Prenotazione selezionata) {
        if (!selezionata.isRicorrente()) {
            throw new ValidazioneException("prenotazione", "La prenotazione selezionata non appartiene a una serie.");
        }
        List<Prenotazione> risultato = new ArrayList<>();
        for (Prenotazione p : archivio.getPrenotazioniPerSerie(selezionata.getIdSerie())) {
            if (!p.getData().isBefore(selezionata.getData())) {
                risultato.add(p);
            }
        }
        return risultato;
    }
    
    /**
     * @param id identificativo della prenotazione
     * @return la prenotazione
     * @throws ValidazioneException se la prenotazione non esiste
     */
    private Prenotazione trovaPrenotazione(String id) {
        return archivio.getPrenotazionePerId(id).orElseThrow(() ->
                new ValidazioneException("prenotazione", "La prenotazione selezionata non esiste più."));
    }
    
    /**
     * @param codiceAula codice dell'aula
     * @return l'aula registrata
     * @throws ValidazioneException se il codice è vuoto o l'aula non è registrata
     */
    private Aula trovaAula(String codiceAula){
        String codice = Formati.formattaStringa(codiceAula);
        if(codice.isEmpty()){
            throw new ValidazioneException("aula", "Selezionare un'aula.");
        }
        
        for(Aula a : archivio.getAule()){
            if(a.getCodice().equalsIgnoreCase(codice)){
                return a;
            }
        }
        throw new ValidazioneException("aula", "L'aula \"" + codice + "\" non è registrata.");
    }
    
    /**
     * @param emailDocente e-mail del docente
     * @return il docente registrato
     * @throws ValidazioneException se l'email è vuota o il docente non è registrato
     */
    private Docente trovaDocente(String emailDocente){
        String email = Formati.formattaStringa(emailDocente);
        if(email.isEmpty()){
            throw new ValidazioneException("docente", "Selezionare il docente responsabile.");
        }
        
        for(Docente d : archivio.getDocenti()){
            if(d.getMail().equalsIgnoreCase(email)){
                return d;
            }
        }
        throw new ValidazioneException("docente", "Il docente \"" + email + "\" non è registrato.");
    }
    
    /**
     * @brief Verifica che la data sia indicata e non sia antecedente a quella attuale.
     * 
     * @param data data da verificare
     * @param campo nome del campo da riportare nell'eccezione
     * @throws ValidazioneException se la data manca o è antecedente
     */
    private static void verificaData(LocalDate data, String campo){
        if(data == null)
            throw new ValidazioneException(campo, "La data è obbligatoria.");
        
        if(data.isBefore(LocalDate.now()))
            throw new ValidazioneException(campo, "La data non può essere antecedente a quella attuale.");
    }
}