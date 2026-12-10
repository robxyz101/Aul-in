package it.unisa.diem.softeng.aulin.service;

import it.unisa.diem.softeng.aulin.model.Aula;
import it.unisa.diem.softeng.aulin.model.Docente;
import it.unisa.diem.softeng.aulin.model.Formati;
import it.unisa.diem.softeng.aulin.model.Prenotazione;
import it.unisa.diem.softeng.aulin.model.ValidazioneException;
import it.unisa.diem.softeng.aulin.storage.ArchivioDati;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.ArrayList;
import java.util.Locale;
import java.util.Set;
import java.util.HashSet;



/**
 * @brief Servizio applicativo di sola lettura per ricerche, disponibilità aule, filtri e viste per periodo.
 *
 * Raggruppa tutte le interrogazioni sull'archivio senza mai alterarne lo stato:
 * ricerche sulle anagrafiche, individuazione delle aule libere e proposta dell'aula ottimale,
 * filtri combinati sulle prenotazioni e consultazione per periodo a supporto della dashboard.
 *
 * @invariant archivio != null
 *
 * @see ArchivioDati
 * @see Prenotazione
 * @see Aula
 */
public class RicercaService {

    private final ArchivioDati archivio;
    
    private static final Comparator<Prenotazione> PER_DATA_E_ORA =
                Comparator.comparing(Prenotazione::getData)
                        .thenComparing(Prenotazione::getOrarioInizio)
                        .thenComparing(p -> p.getAula().getCodice());

    /**
     * @brief Costruisce il servizio di ricerca iniettando l'archivio dati.
     *
     * @param[in] archivio Astrazione dell'archivio dati da interrogare in sola lettura.
     *
     * @pre archivio != null
     *
     * @post Il servizio opera sull'archivio fornito.
     */
    public RicercaService(ArchivioDati archivio) {
        //defensive programming
        assert archivio != null : "precondizione violata: archivio null";
        this.archivio = archivio;
    }

    /**
     * @brief Cerca i docenti per cognome (anche corrispondenza parziale) o per e-mail.
     *
     * Il confronto è case-insensitive. Se query è nulla o vuota restituisce
     * tutti i docenti registrati ordinati per cognome e nome.
     *
     * @param[in] query Testo di ricerca per cognome o indirizzo e-mail (facoltativo).
     *
     * @return Lista dei docenti corrispondenti ai criteri (vuota se nessun riscontro).
     *
     * @post Nessun dato dell'archivio viene modificato.
     */
    public List<Docente> cercaDocenti(String query) {
        String q = (query == null ? " " : Formati.formattaStringa(query)).toLowerCase(Locale.ROOT);
        List<Docente> risultato = new ArrayList<>();
        for (Docente d : archivio.getDocenti()) {
            if (q.isEmpty() || d.getCognome().toLowerCase(Locale.ROOT).contains(q) || d.getMail().contains(q)) {
                risultato.add(d);
            }
        }
        risultato.sort(Comparator.comparing(Docente::getCognome, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(Docente::getNome, String.CASE_INSENSITIVE_ORDER));
        return risultato;
    }

    /**
     * @brief Cerca le aule per nome o codice e per capienza minima.
     *
     * Il testo di ricerca viene confrontato, anche parzialmente e senza distinzione tra
     * maiuscole e minuscole, sia con il nome sia con il codice dell'aula.
     * I parametri nulli o vuoti vengono ignorati; senza criteri restituisce tutte le aule registrate.
     *
     * @param[in] query Testo da cercare nel nome o nel codice dell'aula (facoltativo, può essere null).
     * @param[in] capienzaMinima Soglia minima di posti richiesti (facoltativo, può essere null).
     *
     * @pre capienzaMinima == null || capienzaMinima > 0
     *
     * @return Lista delle aule che soddisfano tutti i criteri valorizzati (vuota se nessun riscontro).
     *
     * @post Nessun dato dell'archivio viene modificato.
     *
     * @throws ValidazioneException Se capienzaMinima è valorizzata con un valore <= 0.
     */
    public List<Aula> cercaAule(String query, Integer capienzaMinima) {
        String q = (query == null ? " " : Formati.formattaStringa(query).toLowerCase(Locale.ROOT));
        List<Aula> risultato = new ArrayList<>();
        for(Aula a : archivio.getAule()){
            boolean ok = (q.isEmpty() || a.getNome().toLowerCase(Locale.ROOT).contains(q)
                    || a.getCodice().toLowerCase(Locale.ROOT).contains(q))
                    &&(capienzaMinima == null || a.haCapienzaSufficiente(capienzaMinima));
            if(ok){
                risultato.add(a);
            }
        }
        risultato.sort(Comparator.comparing(Aula::getCodice));
        return risultato;
        }
    

    /**
     * @brief Individua tutte le aule libere in una specifica data e fascia oraria che rispettano i filtri facoltativi.
     *
     * Un'aula è considerata libera se nessuna prenotazione nell'archivio per quella data
     * ha un intervallo orario sovrapposto a [inizio, fine).
     *
     * @param[in] data Giorno richiesto per l'occupazione.
     * @param[in] inizio Orario di inizio della fascia richiesta.
     * @param[in] fine Orario di fine della fascia richiesta.
     * @param[in] capienzaMin Capienza minima richiesta (facoltativo, può essere null).
     * @param[in] edificio Nome dell'edificio su cui filtrare (facoltativo, può essere null).
     *
     * @pre data != null && inizio != null && fine != null && fine.isAfter(inizio)
     * @pre capienzaMin == null || capienzaMin > 0
     *
     * @return Lista delle aule disponibili che rispettano i filtri (vuota se nessuna aula è libera).
     *
     * @post Nessun dato dell'archivio viene modificato.
     *
     * @throws ValidazioneException Se data/orari sono nulli, fine non è successiva a inizio o capienzaMin <= 0.
     */
    public List<Aula> trovaAuleDisponibili(LocalDate data, LocalTime inizio, LocalTime fine,
                                           Integer capienzaMin, String edificio) {
        verificaFascia(data, inizio, fine);
        Set<Aula> occupate = new HashSet<>();
        for(Prenotazione p : archivio.getPrenotazioniPerData(data)){
            if(siSovrappone(p, inizio, fine)){
                occupate.add(p.getAula());
            }
        }
        String ed = (edificio == null ? " " : Formati.formattaStringa(edificio));
        List<Aula> libere = new ArrayList<>();
        for(Aula a : archivio.getAule()){
            boolean ok =!occupate.contains(a)
                    && (capienzaMin == null || a.haCapienzaSufficiente(capienzaMin))
                    &&(ed.isEmpty() || a.getEdificio().getNome().equalsIgnoreCase(ed));
            if(ok){
                libere.add(a);
            }
        }
        libere.sort(Comparator.comparing(Aula::getCodice));
        return libere;
    }

    /**
     * @brief Propone l'aula libera più adatta in base alla capienza minima sufficiente e al codice alfabetico.
     *
     * Tra tutte le aule libere che soddisfano i criteri indicati, seleziona quella con
     * la capienza minima sufficiente (minimizzando i posti inutilizzati) e, a parità di capienza,
     * quella con il codice minore in ordine alfabetico crescente.
     *
     * @param[in] data Giorno richiesto.
     * @param[in] inizio Orario di inizio della fascia richiesta.
     * @param[in] fine Orario di fine della fascia richiesta.
     * @param[in] capienzaRichiesta Numero di posti necessari.
     * @param[in] edificio Filtro facoltativo sull'edificio (può essere null).
     *
     * @pre data != null && inizio != null && fine != null && fine.isAfter(inizio)
     * @pre capienzaRichiesta > 0
     *
     * @return Optional contenente l'aula ottimale se disponibile, oppure Optional vuoto se non esistono aule libere adatte.
     *
     * @post Nessun dato dell'archivio viene modificato.
     *
     * @throws ValidazioneException Se data/orari non sono validi o capienzaRichiesta <= 0.
     */
    public Optional<Aula> proponiAulaOttimale(LocalDate data, LocalTime inizio, LocalTime fine,
                                              int capienzaRichiesta, String edificio) {
        return trovaAuleDisponibili(data, inizio, fine, capienzaRichiesta,edificio).stream()
                .min(Comparator.comparingInt(Aula::getCapienza).thenComparing(Aula::getCodice));
    }

    /**
     * @brief Restituisce le prenotazioni che occupano una specifica aula nella data e fascia oraria indicate.
     *
     * Se la lista restituita è vuota l'aula è libera nella fascia specificata; altrimenti
     * l'interfaccia può mostrare all'operatore le prenotazioni che la occupano.
     *
     * @param[in] codiceAula Codice identificativo dell'aula da verificare.
     * @param[in] data Giorno di interesse.
     * @param[in] inizio Orario di inizio della fascia da controllare.
     * @param[in] fine Orario di fine della fascia da controllare.
     *
     * @pre codiceAula != null && !codiceAula.trim().isEmpty()
     * @pre data != null && inizio != null && fine != null && fine.isAfter(inizio)
     *
     * @return Lista delle prenotazioni sovrapposte ordinate per orario di inizio (vuota se l'aula è libera).
     *
     * @post Nessun dato dell'archivio viene modificato.
     *
     * @throws ValidazioneException Se codiceAula è nullo/vuoto oppure data/orari non sono validi.
     */
    public List<Prenotazione> trovaOccupazioniAula(String codiceAula, LocalDate data,
                                                   LocalTime inizio, LocalTime fine) {
        verificaFascia(data, inizio, fine);
        String c = Formati.formattaStringa(codiceAula);
        List<Prenotazione> occupazioni = new ArrayList<>();
        for (Prenotazione p : archivio.getPrenotazioniPerData(data)){
            if(p.getAula().getCodice().equalsIgnoreCase(c) && siSovrappone(p, inizio, fine)){
                occupazioni.add(p);
            }
        }
        return occupazioni;
    }

    /**
     * @brief Filtra le prenotazioni dell'archivio combinando aula, docente e intervallo di date.
     *
     * Tutti i parametri di filtro sono facoltativi (se nulli o vuoti non restringono il risultato).
     * Le prenotazioni restituite sono sempre ordinate cronologicamente per data e ora di inizio.
     *
     * @param[in] codiceAula Codice dell'aula su cui filtrare (facoltativo, può essere null).
     * @param[in] emailDocente E-mail del docente su cui filtrare (facoltativo, può essere null).
     * @param[in] daData Estremo inferiore dell'intervallo di date, incluso (facoltativo, può essere null).
     * @param[in] aData Estremo superiore dell'intervallo di date, incluso (facoltativo, può essere null).
     *
     * @pre Se entrambi daData e aData sono non nulli, !aData.isBefore(daData).
     *
     * @return Lista delle prenotazioni corrispondenti ai filtri, ordinate per data e ora di inizio crescenti.
     *
     * @post Nessun dato dell'archivio viene modificato.
     *
     * @throws ValidazioneException Se daData e aData sono entrambi valorizzati e aData precede daData.
     */
    public List<Prenotazione> filtraPrenotazioni(String codiceAula, String emailDocente,
                                                 LocalDate daData, LocalDate aData) {
        if (daData != null && aData != null && aData.isBefore(daData)) {
            throw new ValidazioneException("aData",
                    "La data finale dell'intervallo precede quella iniziale: il filtro non è stato applicato.");
        }
        List<Prenotazione> base;
        if (daData != null || aData != null) {
            base = archivio.getPrenotazioniPerPeriodo(daData != null ? daData : LocalDate.MIN,
                    aData != null ? aData : LocalDate.MAX);
        } else {
            base = archivio.getPrenotazioni();
        }
        String aula = (codiceAula == null ? "" : Formati.formattaStringa(codiceAula));
        String docente = (emailDocente == null ? "" : Formati.formattaStringa(emailDocente));
        List<Prenotazione> risultato = new ArrayList<>();
        for (Prenotazione p : base) {
            boolean ok = (aula.isEmpty() || p.getAula().getCodice().equalsIgnoreCase(aula))
                    && (docente.isEmpty() || p.getDocente().getMail().equalsIgnoreCase(docente));
            if (ok) {
                risultato.add(p);
            }
        }
        risultato.sort(PER_DATA_E_ORA);
        return risultato;
    }

    /**
     * @brief Restituisce le prenotazioni comprese in un periodo con filtri facoltativi per aula ed edificio.
     *
     * Utilizzato dalla dashboard per costruire le viste giornaliera, settimanale, mensile e annuale.
     *
     * @param[in] daData Data di inizio del periodo (inclusa).
     * @param[in] aData Data di fine del periodo (inclusa).
     * @param[in] codiceAula Filtro facoltativo sul codice dell'aula (può essere null).
     * @param[in] edificio Filtro facoltativo sul nome dell'edificio (può essere null).
     *
     * @pre daData != null && aData != null && !aData.isBefore(daData)
     *
     * @return Lista delle prenotazioni del periodo che soddisfano i filtri, ordinate per data e ora di inizio crescenti.
     *
     * @post Nessun dato dell'archivio viene modificato.
     *
     * @throws ValidazioneException Se daData o aData sono nulli oppure aData precede daData.
     */
    public List<Prenotazione> getPrenotazioniPerPeriodo(LocalDate daData, LocalDate aData,
                                                        String codiceAula, String edificio) {
        String aula = (codiceAula == null ? " " : Formati.formattaStringa(codiceAula));
        String ed = (edificio == null ? " " : Formati.formattaStringa(edificio));
        List<Prenotazione> risultato = new ArrayList<>();
        for(Prenotazione p : archivio.getPrenotazioniPerPeriodo(daData, aData)){
            boolean ok = (aula.isEmpty() || p.getAula().getCodice().equalsIgnoreCase(aula))
                    && (ed.isEmpty() || p.getAula().getEdificio().getNome().equalsIgnoreCase(ed));
            if(ok){
                risultato.add(p);
            }
        }
        risultato.sort(PER_DATA_E_ORA);
        return risultato;
    }
/*Metodi privati*/

/**
 * 
 * @param data
 * @param inizio
 * @param fine 
 * 
 * @brief Verifica che data e orari siano indicati e che la fine segua l'inizio.
 * 
 * @throws ValidazioneException se la fascia non è valida.
 */
    private static void verificaFascia(LocalDate data, LocalTime inizio, LocalTime fine){
    if(data == null){
        throw new ValidazioneException("data", "Indicare la data.");
    }
    if(inizio == null){
        throw new ValidazioneException ("orarioInizio", "Indicare l'ora di inizio.");
    }
    if(fine == null){
       throw new ValidazioneException ("orarioFine", "Indicare l'ora di fine."); 
    }
    if(!fine.isAfter(inizio)){
        throw new ValidazioneException ("orarioFine", "L'ora di fine deve essere successiva all'ora di inizio.");
    }
}
    
    
    /**
     * 
     * @param p prenotazione
     * @param inizio inizio della fascia
     * @param fine fine della fascia
     * 
     * @return true se la prenotazione ha un tratto in comune con la fascia
     */
    private static boolean siSovrappone(Prenotazione p, LocalTime inizio, LocalTime fine){
        return p.getOrarioInizio().isBefore(fine) && inizio.isBefore(p.getOrarioFine());
    }
    
}
    
