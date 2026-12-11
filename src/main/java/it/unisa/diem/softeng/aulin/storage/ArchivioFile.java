package it.unisa.diem.softeng.aulin.storage;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import it.unisa.diem.softeng.aulin.model.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.PosixFileAttributeView;
import java.nio.file.attribute.PosixFilePermission;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.*;

/**
 * @brief Realizzazione su file locale del contratto ArchivioDati.
 *
 * Mantiene l'archivio in memoria affiancando alla lista piatta delle prenotazioni
 * tre indici interni (per data tramite @c TreeMap, per serie tramite @c HashMap e per id tramite @c HashMap)
 * per garantire prestazioni ottimali sul controllo sovrapposizioni e sulle ricerche per periodo.
 * Garantisce la persistenza atomica tramite scrittura su file temporaneo e sostituzione atomica.
 *
 * @invariant percorsoFile != null
 * @invariant docenti != null && aule != null && edifici != null
 * @invariant prenotazioni != null && impostazioni != null
 * @invariant prenotazioniPerData contiene esattamente tutti gli elementi di prenotazioni raggruppati per p.getData().
 * @invariant prenotazioniPerSerie contiene esattamente tutti gli elementi di prenotazioni con p.isRicorrente() == true,
 *            raggruppati per p.getIdSerie().
 * @invariant prenotazioniPerId contiene esattamente tutti gli elementi di prenotazioni mappati per p.getId().
 *
 * @see ArchivioDati
 */
public class ArchivioFile implements ArchivioDati {

    private final Path percorsoFile;
    private final Path percorsoImpostazioni;
    private List<Docente> docenti;
    private List<Aula> aule;
    private List<Edificio> edifici;
    private List<Prenotazione> prenotazioni;
    private Impostazioni impostazioni;

    private final NavigableMap<LocalDate, List<Prenotazione>> prenotazioniPerData;
    private final Map<String, List<Prenotazione>> prenotazioniPerSerie;
    private final Map<String, Prenotazione> prenotazioniPerId;

    private static final int VERSIONE_FORMATO = 1;
    private final ObjectMapper mapper = new ObjectMapper();

    /**
     * @brief Inizializza un'istanza di ArchivioFile associata ai percorsi specificati.
     *
     * Non esegue operazioni di I/O: lo stato delle collezioni resta vuoto finché non viene invocato carica().
     *
     * @param[in] percorsoFile Percorso del file di archivio su disco.
     * @param[in] percorsoImpostazioni Percorso del file delle impostazioni su disco.
     *
     * @pre percorsoFile != null && percorsoImpostazioni != null
     *
     * @post L'istanza è associata a @c percorsoFile e @c percorsoImpostazioni, pronta per il caricamento.
     */
    public ArchivioFile(Path percorsoFile, Path percorsoImpostazioni) {
        //defensive programming
        assert percorsoFile != null : "precondizione violata: percorso File null";
        assert percorsoImpostazioni != null : "precondizione violata: percorso Impostazioni null";
        this.percorsoFile = percorsoFile;
        this.percorsoImpostazioni = percorsoImpostazioni;
        
        this.docenti = new ArrayList<>();
        this.aule = new ArrayList<>();
        this.edifici = new ArrayList<>();
        this.prenotazioni = new ArrayList<>();
        this.impostazioni = new Impostazioni();
        
        this.prenotazioniPerData = new TreeMap<>();
        this.prenotazioniPerSerie = new HashMap<>();
        this.prenotazioniPerId = new HashMap<>();
        
    }


    // --- Metodi pubblici di ArchivioDati (@Override) ---

    /**
     * @brief Restituisce l'elenco corrente dei docenti registrati.
     *
     * @return Lista non modificabile dei docenti in memoria (vuota se assenti).
     *
     * @post Lo stato interno dell'archivio non viene modificato.
     */
    @Override
    public List<Docente> getDocenti() {
        return Collections.unmodifiableList(docenti);
    }

    /**
     * @brief Sostituisce l'elenco dei docenti in memoria.
     *
     * @param[in] docenti Nuova lista di docenti da memorizzare.
     *
     * @pre docenti != null e nessun elemento è null.
     *
     * @post L'archivio in memoria contiene una copia difensiva della lista fornita.
     */
    @Override
    public void setDocenti(List<Docente> docenti) {
        //defensive programming
        assert docenti != null : "precondizione violata: lista docenti null";
        this.docenti = new ArrayList<>(docenti);
    }

    /**
     * @brief Restituisce l'elenco corrente delle aule registrate.
     *
     * @return Lista non modificabile delle aule in memoria (vuota se assenti).
     *
     * @post Lo stato interno dell'archivio non viene modificato.
     */
    @Override
    public List<Aula> getAule() {
        return Collections.unmodifiableList(aule);
    }

    /**
     * @brief Sostituisce l'elenco delle aule in memoria.
     *
     * @param[in] aule Nuova lista di aule da memorizzare.
     *
     * @pre aule != null e nessun elemento è null.
     *
     * @post L'archivio in memoria contiene una copia difensiva della lista fornita.
     */
    @Override
    public void setAule(List<Aula> aule) {
        //defensive programming
        assert aule != null : "precondizione violata: lista aule null";
        this.aule = new ArrayList<>(aule);
    }

    /**
     * @brief Restituisce l'elenco corrente degli edifici registrati.
     *
     * @return Lista non modificabile degli edifici in memoria (vuota se assenti).
     *
     * @post Lo stato interno dell'archivio non viene modificato.
     */
    @Override
    public List<Edificio> getEdifici() {
        return Collections.unmodifiableList(edifici);
    }

    /**
     * @brief Sostituisce l'elenco degli edifici in memoria.
     *
     * @param[in] edifici Nuova lista di edifici da memorizzare.
     *
     * @pre edifici != null e nessun elemento è null.
     *
     * @post L'archivio in memoria contiene una copia difensiva della lista fornita.
     */
    @Override
    public void setEdifici(List<Edificio> edifici) {
        //defensive programming
        assert edifici != null : "precondizione violata: lista edifici null";
        this.edifici = new ArrayList<>(edifici);
    }

    /**
     * @brief Restituisce l'elenco completo di tutte le prenotazioni (singole e ricorrenti).
     *
     * @return Lista non modificabile di tutte le prenotazioni in memoria.
     *
     * @post Lo stato interno dell'archivio non viene modificato.
     */
    @Override
    public List<Prenotazione> getPrenotazioni() {
        return Collections.unmodifiableList(prenotazioni);
    }

    /**
     * @brief Sostituisce l'intero elenco delle prenotazioni in memoria e ricostruisce gli indici interni.
     *
     * Invoca ricostruisciIndici() per riallineare @c prenotazioniPerData, @c prenotazioniPerSerie
     * e @c prenotazioniPerId.
     *
     * @param[in] prenotazioni Nuova lista completa delle prenotazioni.
     *
     * @pre prenotazioni != null e nessun elemento è null.
     *
     * @post Le prenotazioni in memoria e tutti gli indici di ricerca (per data, serie e id)
     *       sono coerenti con la lista fornita.
     */
    @Override
    public void setPrenotazioni(List<Prenotazione> prenotazioni) {
        //defensive programming
        assert prenotazioni != null : "precondizione violata: lista prenotazioni null";
        this.prenotazioni = new ArrayList<>(prenotazioni);
        ricostruisciIndici();
    }

    /**
     * @brief Recupera una prenotazione tramite il suo identificativo univoco usando l'indice per id.
     *
     * @param[in] id Identificativo UUID della prenotazione.
     *
    * @return Optional contenente la prenotazione se presente (vuoto se non esiste in archivio
     *         o se le precondizioni non sono rispettate).
     *
     * @pre id != null
     *
     * @post Lo stato interno dell'archivio non viene modificato.
     */
    @Override
    public Optional<Prenotazione> getPrenotazionePerId(String id) {
        //defensive programming
        if (id == null) 
            return Optional.empty();

        Prenotazione p = prenotazioniPerId.get(id);
        return (p == null) ? Optional.empty() : Optional.of(p);
    }

    /**
     * @brief Restituisce tutte le prenotazioni in una specifica data usando l'indice per data.
     *
     * @param[in] data Giorno di interesse.
     * 
     * @return Lista non modificabile delle prenotazioni presenti in quella data (vuota se nessuna
     *         o se le precondizioni non sono rispettate).
     *
     * @pre data != null
     *
     * @post Lo stato interno dell'archivio non viene modificato.
     */
    @Override
    public List<Prenotazione> getPrenotazioniPerData(LocalDate data) {
        //defensive programming
        if (data == null)
            return Collections.emptyList();

        List<Prenotazione> listaRisultati = prenotazioniPerData.get(data);
        return (listaRisultati == null) ? Collections.emptyList() : Collections.unmodifiableList(listaRisultati);
    }

    /**
     * @brief Restituisce tutte le prenotazioni comprese in un intervallo di date (estremi inclusi).
     *
     * Sfrutta l'ordinamento di @c prenotazioniPerData per raccogliere le prenotazioni del periodo richiesto.
     *
     * @param[in] da Data di inizio dell'intervallo (inclusa).
     * @param[in] a Data di fine dell'intervallo (inclusa).
     *
     * @return Lista non modificabile delle prenotazioni nel periodo, ordinate almeno per data crescente
     *         (vuota se non ci sono prenotazioni nell'intervallo o se le precondizioni non sono rispettate).
     *
     * @pre da != null && a != null && !a.isBefore(da)
     *
     * @post Lo stato interno dell'archivio non viene modificato.
     */
    @Override
    public List<Prenotazione> getPrenotazioniPerPeriodo(LocalDate da, LocalDate a) {
        //defensive programming
        if (da == null || a == null || a.isBefore(da)) {
            return Collections.emptyList();
        }

        List<Prenotazione> listaRisultati = new ArrayList<>();
        for (LocalDate data : prenotazioniPerData.keySet()) {
            if (!data.isBefore(da) && !data.isAfter(a)) {
                listaRisultati.addAll(prenotazioniPerData.get(data));
            }
        }
        return Collections.unmodifiableList(listaRisultati);
    }

    /**
     * @brief Restituisce tutte le occorrenze appartenenti a una specifica serie ricorrente usando l'indice per serie.
     *
     * @param[in] idSerie Identificativo univoco della serie ricorrente.
     *
     * @return Lista non modificabile delle occorrenze della serie (vuota se la serie non esiste
     * o se le precondizioni non sono rispettate).
     *
     * @pre idSerie != null && !idSerie.trim().isEmpty()
     *
     * @post Lo stato interno dell'archivio non viene modificato.
     */
    @Override
    public List<Prenotazione> getPrenotazioniPerSerie(String idSerie) {
        //defensive programming
        if (idSerie == null || idSerie.trim().isEmpty()) {
            return Collections.emptyList();
        }

        List<Prenotazione> listaPrenotazioni = prenotazioniPerSerie.get(idSerie);
        return (listaPrenotazioni == null) ? Collections.emptyList() : Collections.unmodifiableList(listaPrenotazioni);
    }

    /**
     * @brief Restituisce le impostazioni applicative correnti.
     *
     * @return Oggetto Impostazioni corrente, che come da invariante non può essere mai null.
     *
     * @post Lo stato interno dell'archivio non viene modificato.
     */
    @Override
    public Impostazioni getImpostazioni() {
        return impostazioni;
    }

    /**
     * @brief Aggiorna le impostazioni applicative in memoria.
     *
     * @param[in] impostazioni Nuove impostazioni da applicare.
     *
     * @pre impostazioni != null
     *
     * @post getImpostazioni() restituisce le nuove impostazioni.
     */
    @Override
    public void setImpostazioni(Impostazioni impostazioni) {
        //defensive programming
        assert impostazioni != null : "precondizione violata: impostazioni null";
        this.impostazioni = impostazioni;
    }

    /**
     * @brief Serializza e persiste in modo atomico l'intero stato corrente su @c percorsoFile.
     *
     * Delega la scrittura sicura a scriviAtomico(Path, String).
     *
     * @post Il file @c percorsoFile riflette integralmente lo stato corrente in memoria.
     *       In caso di errore il file precedente resta integro e invariato.
     *
     * @throws ArchivioException Se si verifica un errore durante la serializzazione, la scrittura o la sostituzione del file.
     */
    @Override
    public void salva() throws ArchivioException {
        scriviAtomico(percorsoFile, serializzaArchivio());
    }

    /**
     * @brief Serializza e persiste in modo atomico le impostazioni correnti su @c percorsoImpostazioni.
     *
     * Delega la scrittura sicura a scriviAtomico(Path, String).
     *
     * @post Il file @c percorsoImpostazioni riflette integralmente le impostazioni correnti in memoria.
     *       In caso di errore il file precedente resta integro e invariato.
     *
     * @throws ArchivioException Se si verifica un errore durante la serializzazione, la scrittura o la sostituzione del file.
     */
    @Override
    public void salvaImpostazioni() throws ArchivioException {
        scriviAtomico(percorsoImpostazioni, serializzaImpostazioni());
    }

    /**
     * @brief Carica l'archivio da @c percorsoFile ricostruendo riferimenti e indici interni.
     *
     * Se @c percorsoFile non esiste ancora, inizializza un archivio vuoto con impostazioni predefinite.
     * Se il file esiste ma è illeggibile o danneggiato, non lo sovrascrive.
     * Al termine del caricamento invoca ricostruisciRiferimenti(JsonNode) e ricostruisciIndici().
     *
     * @post Lo stato in memoria (incluse le strutture di indicizzazione) corrisponde al file caricato,
     *       oppure è vuoto se il file non esisteva.
     *
     * @throws ArchivioException Se il file esiste ma è illeggibile, corrotto o contiene riferimenti incoerenti.
     */
    @Override
    public void carica() throws ArchivioException {
        boolean archivioEsiste = Files.exists(percorsoFile);
        boolean impostazioniEsistono = Files.exists(percorsoImpostazioni);

        ArchivioFile archivioLetto = archivioEsiste
                ? leggiArchivioDa(percorsoFile)
                : new ArchivioFile(percorsoFile, percorsoImpostazioni);

        Impostazioni impostazioniLette = new Impostazioni();
        if (impostazioniEsistono) {
            if (!Files.isRegularFile(percorsoImpostazioni)) {
                throw new ArchivioException("Il file delle impostazioni non è un file regolare: " + percorsoImpostazioni, null);
            }
            try {
                String contenuto = new String(Files.readAllBytes(percorsoImpostazioni), StandardCharsets.UTF_8);
                JsonNode radiceImp = mapper.readTree(contenuto);
                if (radiceImp == null || !radiceImp.isObject()) {
                    throw new ArchivioException("Il file delle impostazioni non contiene un oggetto JSON valido.", null);
                }
                if (leggiIntero(radiceImp, "versione") != VERSIONE_FORMATO) {
                    throw new ArchivioException("Versione del file impostazioni non supportata.", null);
                }
                JsonNode nodoNotifiche = radiceImp.get("notificheAttive");
                if (nodoNotifiche == null || !nodoNotifiche.isBoolean()) {
                    throw new ArchivioException("Campo booleano 'notificheAttive' mancante o non valido.", null);
                }
                ModalitaVisualizzazione modalita = ModalitaVisualizzazione.valueOf(
                        leggiTesto(radiceImp, "modalitaVisualizzazione"));
                impostazioniLette = new Impostazioni(nodoNotifiche.asBoolean(), modalita);
            } catch (IOException | SecurityException | IllegalArgumentException | ValidazioneException e) {
                throw new ArchivioException("Errore nella lettura del file delle impostazioni: " + e.getMessage(), e);
            }
        }

        // Aggiorna lo stato in memoria solo dopo aver validato tutti i file presenti
        this.edifici = archivioLetto.edifici;
        this.aule = archivioLetto.aule;
        this.docenti = archivioLetto.docenti;
        this.prenotazioni = archivioLetto.prenotazioni;
        ricostruisciIndici();
        this.impostazioni = impostazioniLette;

        // Crea i file mancanti solo al termine della lettura
        if (!archivioEsiste) {
            salva();
        }
        if (!impostazioniEsistono) {
            salvaImpostazioni();
        }
    }

    /**
     * @brief Crea una copia di backup dell'archivio corrente nel percorso specificato tramite scrittura atomica.
     *
     * @param[in] percorso Percorso del file di destinazione per il backup.
     *
     * @pre percorso != null
     *
     * @post Nel percorso indicato è salvata una copia integra dell'archivio corrente;
     *       @c percorsoFile e lo stato in memoria non vengono alterati.
     *
     * @throws ArchivioException Se non è possibile serializzare o scrivere il file di backup.
     */
    @Override
    public void creaBackup(Path percorso) throws ArchivioException {
        //defensive programming
        assert percorso != null : "precondizione violata: percorso backup null";

        scriviAtomico(percorso, serializzaArchivio());
    }

    /**
     * @brief Importa e valida un archivio da un file esterno sostituendo atomicamente quello corrente.
     *
     * Il contenuto del file viene deserializzato e validato (inclusa la ricostruzione dei riferimenti
     * e l'integrità referenziale) interamente in memoria prima di sostituire i dati correnti,
     * ricostruire gli indici e salvare su @c percorsoFile.
     *
     * @param[in] percorso Percorso del file da importare.
     *
     * @pre percorso != null
     *
     * @post Se il file è valido, lo stato in memoria, gli indici e @c percorsoFile contengono i dati importati;
     *       in caso di errore l'archivio corrente (in memoria e su file) resta invariato.
     *
     * @throws ArchivioException Se il file non esiste, è illeggibile, malformato o viola l'integrità referenziale.
     */
    @Override
    public void importaDaFile(Path percorso) throws ArchivioException {
    assert percorso != null : "precondizione violata: percorso importazione null";

        ArchivioFile temp = leggiArchivioDa(percorso);

        List<Edificio> vecchiEdifici = this.edifici;
        List<Aula> vecchieAule = this.aule;
        List<Docente> vecchiDocenti = this.docenti;
        List<Prenotazione> vecchiePrenotazioni = this.prenotazioni;

        this.edifici = temp.edifici;
        this.aule = temp.aule;
        this.docenti = temp.docenti;
        this.prenotazioni = temp.prenotazioni;
        ricostruisciIndici();

        try {
            salva();
        } catch (ArchivioException e) {
            this.edifici = vecchiEdifici;
            this.aule = vecchieAule;
            this.docenti = vecchiDocenti;
            this.prenotazioni = vecchiePrenotazioni;
            ricostruisciIndici();
            throw e;
        }
    }

    /**
     * @brief Scrive il contenuto nel file di destinazione in modo atomico.
     *
     * Scrive prima su un file temporaneo nella stessa cartella e poi lo sostituisce alla destinazione
     * con un'unica operazione, così che dopo una chiusura anomala il file precedente resti integro.
     *
     * @param[in] destinazione Percorso del file da scrivere.
     * @param[in] contenuto Testo da salvare nel file.
     *
     * @pre destinazione != null && contenuto != null
     *
     * @post Il file di destinazione contiene esattamente contenuto; in caso di errore resta invariato.
     *
     * @throws ArchivioException Se la scrittura del file temporaneo o la sua sostituzione falliscono.
     */
    private void scriviAtomico(Path destinazione, String contenuto) throws ArchivioException {
        //defensive programming
        assert destinazione != null : "precondizione violata: destinazione null";
        assert contenuto != null : "precondizione violata: contenuto null";

        Path temp = null;
        try {
            Path cartella = destinazione.toAbsolutePath().getParent();
            if (cartella != null && !Files.exists(cartella)) {
                Files.createDirectories(cartella);
                applicaPermessi(cartella, true);
            }

            String prefisso = destinazione.getFileName().toString() + ".";
            temp = (cartella != null)
                    ? Files.createTempFile(cartella, prefisso, ".tmp")
                    : Files.createTempFile(prefisso, ".tmp");

            applicaPermessi(temp, false);
            Files.write(temp, contenuto.getBytes(StandardCharsets.UTF_8));

            try {
                Files.move(temp, destinazione,
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(temp, destinazione, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException | SecurityException e) {
            if (temp != null) {
                try {
                    Files.deleteIfExists(temp);
                } catch (IOException ignored) {
                }
            }
            throw new ArchivioException("Impossibile scrivere il file " + destinazione + ".", e);
        }
    }

    /**
     * @brief Limita i permessi di accesso al solo proprietario sui file system POSIX.
     * Su file system non POSIX (Windows) non esegue alcuna operazione, mantenendo
     * la portabilità multipiattaforma.
     */
    private void applicaPermessi(Path percorso, boolean directory) throws IOException {
        PosixFileAttributeView vistaPosix = Files.getFileAttributeView(percorso, PosixFileAttributeView.class);
        if (vistaPosix != null) {
            Set<PosixFilePermission> permessi = directory
                    ? EnumSet.of(PosixFilePermission.OWNER_READ,
                                 PosixFilePermission.OWNER_WRITE,
                                 PosixFilePermission.OWNER_EXECUTE)
                    : EnumSet.of(PosixFilePermission.OWNER_READ,
                                 PosixFilePermission.OWNER_WRITE);
            vistaPosix.setPermissions(permessi);
        }
    }

    /**
     * @brief Serializza lo stato corrente dell'archivio (edifici, aule, docenti, prenotazioni) in JSON.
     */
    private String serializzaArchivio() throws ArchivioException {
        try {
            ObjectNode radice = mapper.createObjectNode();
            radice.put("versione", VERSIONE_FORMATO);

            ArrayNode nodoEdifici = radice.putArray("edifici");
            for (Edificio e : edifici) {
                ObjectNode obj = nodoEdifici.addObject();
                obj.put("nome", e.getNome());
            }

            ArrayNode nodoAule = radice.putArray("aule");
            for (Aula a : aule) {
                ObjectNode obj = nodoAule.addObject();
                obj.put("codice", a.getCodice());
                obj.put("nome", a.getNome());
                obj.put("edificio", a.getEdificio().getNome());
                obj.put("piano", a.getPiano());
                obj.put("capienza", a.getCapienza());
            }

            ArrayNode nodoDocenti = radice.putArray("docenti");
            for (Docente d : docenti) {
                ObjectNode obj = nodoDocenti.addObject();
                obj.put("email", d.getMail());
                obj.put("nome", d.getNome());
                obj.put("cognome", d.getCognome());
            }

            ArrayNode nodoPrenotazioni = radice.putArray("prenotazioni");
            for (Prenotazione p : prenotazioni) {
                ObjectNode obj = nodoPrenotazioni.addObject();
                obj.put("id", p.getId());
                obj.put("aula", p.getAula().getCodice());
                obj.put("docente", p.getDocente().getMail());
                obj.put("tipologia", p.getTipologia().name());
                obj.put("denominazione", p.getDenominazione());
                obj.put("data", p.getData().toString());
                obj.put("orarioInizio", p.getOrarioInizio().toString());
                obj.put("orarioFine", p.getOrarioFine().toString());
                if (p.getIdSerie() != null) {
                    obj.put("idSerie", p.getIdSerie());
                } else {
                    obj.putNull("idSerie");
                }
            }

            return mapper.writerWithDefaultPrettyPrinter().writeValueAsString(radice);
        } catch (IOException e) {
            throw new ArchivioException("Errore durante la serializzazione dell'archivio.", e);
        }
    }

    /**
     * @brief Serializza le impostazioni applicative correnti in JSON.
     */
    private String serializzaImpostazioni() throws ArchivioException {
        try {
            ObjectNode radice = mapper.createObjectNode();
            radice.put("versione", VERSIONE_FORMATO);
            radice.put("notificheAttive", impostazioni.isNotificheAttive());
            radice.put("modalitaVisualizzazione", impostazioni.getModalitaVisualizzazione().name());

            return mapper.writerWithDefaultPrettyPrinter().writeValueAsString(radice);
        } catch (IOException e) {
            throw new ArchivioException("Errore durante la serializzazione delle impostazioni.", e);
        }
    }

    /**
     * @brief Legge e valida un file JSON di archivio in un'istanza temporanea isolata.
     */
    private ArchivioFile leggiArchivioDa(Path file) throws ArchivioException {
        if (!Files.isRegularFile(file)) {
            throw new ArchivioException("Il file dell'archivio non esiste o non è un file regolare: " + file, null);
        }

        JsonNode radice;
        try {
            String contenuto = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
            radice = mapper.readTree(contenuto);
        } catch (IOException | SecurityException e) {
            throw new ArchivioException("Impossibile leggere il file dell'archivio " + file + ".", e);
        }

        if (radice == null || !radice.isObject()) {
            throw new ArchivioException("Il file dell'archivio non contiene un oggetto JSON valido.", null);
        }
        if (leggiIntero(radice, "versione") != VERSIONE_FORMATO) {
            throw new ArchivioException("Versione del file di archivio non supportata.", null);
        }

        JsonNode nodoEdifici = radice.get("edifici");
        JsonNode nodoDocenti = radice.get("docenti");
        JsonNode nodoAule = radice.get("aule");
        JsonNode nodoPrenotazioni = radice.get("prenotazioni");
        if (nodoEdifici == null || !nodoEdifici.isArray()
                || nodoDocenti == null || !nodoDocenti.isArray()
                || nodoAule == null || !nodoAule.isArray()
                || nodoPrenotazioni == null || !nodoPrenotazioni.isArray()) {
            throw new ArchivioException("Struttura del file di archivio incompleta o non valida.", null);
        }

        ArchivioFile temp = new ArchivioFile(file, percorsoImpostazioni);

        for (JsonNode n : nodoEdifici) {
            try {
                Edificio edificio = new Edificio(leggiTesto(n, "nome"));
                if (temp.edifici.contains(edificio)) {
                    throw new ArchivioException("Edificio duplicato nell'archivio: " + edificio.getNome(), null);
                }
                temp.edifici.add(edificio);
            } catch (ValidazioneException e) {
                throw new ArchivioException("Dati edificio non validi nel file: " + e.getMessage(), e);
            }
        }

        for (JsonNode n : nodoDocenti) {
            try {
                Docente docente = new Docente(
                        leggiTesto(n, "email"),
                        leggiTesto(n, "nome"),
                        leggiTesto(n, "cognome"));
                if (temp.docenti.contains(docente)) {
                    throw new ArchivioException("Docente duplicato nell'archivio: " + docente.getMail(), null);
                }
                temp.docenti.add(docente);
            } catch (ValidazioneException e) {
                throw new ArchivioException("Dati docente non validi nel file: " + e.getMessage(), e);
            }
        }

        temp.ricostruisciRiferimenti(radice);
        return temp;
    }

    /**
     * @brief Ricostruisce i riferimenti tra le entità a partire dalle chiavi lette dal file.
     *
     * Risolve prima l'edificio di ogni aula e poi l'aula e il docente di ogni prenotazione.
     * Un riferimento non risolvibile rende il file non valido.
     *
     * @param[in] radice Nodo radice del documento JSON letto dal file di archivio.
     *
     * @pre radice != null e docenti ed edifici sono già stati letti.
     *
     * @post Aule e prenotazioni in memoria fanno riferimento alle istanze di edifici, aule e docenti dell'archivio.
     */
    private void ricostruisciRiferimenti(JsonNode radice) throws ArchivioException {
        assert radice != null : "precondizione violata: radice null";

        List<Aula> nuoveAule = new ArrayList<>();
        for (JsonNode n : radice.get("aule")) {
            String codice = leggiTesto(n, "codice");
            String nome = leggiTesto(n, "nome");
            String nomeEdificio = leggiTesto(n, "edificio");
            String piano = leggiTesto(n, "piano");
            int capienza = leggiIntero(n, "capienza");

            try {
                Edificio chiaveEdificio = new Edificio(nomeEdificio);
                Edificio edificio = edifici.stream()
                        .filter(e -> e.equals(chiaveEdificio))
                        .findFirst()
                        .orElseThrow(() -> new ArchivioException(
                                "Riferimento a edificio inesistente: " + nomeEdificio, null));

                Aula aula = new Aula(codice, nome, edificio, piano, capienza);
                if (nuoveAule.contains(aula)) {
                    throw new ArchivioException("Aula duplicata nell'archivio: " + aula.getCodice(), null);
                }
                nuoveAule.add(aula);
            } catch (ValidazioneException e) {
                throw new ArchivioException("Dati aula non validi nel file: " + e.getMessage(), e);
            }
        }
        this.aule = nuoveAule;

        List<Prenotazione> nuovePrenotazioni = new ArrayList<>();
        Set<String> idVisti = new HashSet<>();
        Map<LocalDate, List<Prenotazione>> perGiornoTemp = new HashMap<>();

        for (JsonNode n : radice.get("prenotazioni")) {
            String id = leggiTesto(n, "id");
            String codiceAula = Formati.formattaStringa(leggiTesto(n, "aula"));
            String emailDocente = leggiTesto(n, "docente").trim();
            String tipologiaStr = leggiTesto(n, "tipologia");
            String denominazione = leggiTesto(n, "denominazione");
            String dataStr = leggiTesto(n, "data");
            String inizioStr = leggiTesto(n, "orarioInizio");
            String fineStr = leggiTesto(n, "orarioFine");

            String idSerie = null;
            JsonNode nodoIdSerie = n.get("idSerie");
            if (nodoIdSerie != null && !nodoIdSerie.isNull()) {
                if (!nodoIdSerie.isTextual()) {
                    throw new ArchivioException("Campo 'idSerie' non valido nel file di archivio.", null);
                }
                idSerie = nodoIdSerie.asText();
            }

            Aula aula = aule.stream()
                    .filter(a -> a.getCodice().equalsIgnoreCase(codiceAula))
                    .findFirst()
                    .orElseThrow(() -> new ArchivioException(
                            "Riferimento ad aula inesistente: " + codiceAula, null));

            Docente docente = docenti.stream()
                    .filter(d -> d.getMail().equalsIgnoreCase(emailDocente))
                    .findFirst()
                    .orElseThrow(() -> new ArchivioException(
                            "Riferimento a docente inesistente: " + emailDocente, null));

            try {
                TipoAttivita tipologia = TipoAttivita.valueOf(tipologiaStr);
                LocalDate data = LocalDate.parse(dataStr);
                LocalTime orarioInizio = LocalTime.parse(inizioStr);
                LocalTime orarioFine = LocalTime.parse(fineStr);

                Prenotazione p = (idSerie == null)
                        ? new Prenotazione(id, aula, docente, tipologia, denominazione, data, orarioInizio, orarioFine)
                        : new Prenotazione(id, aula, docente, tipologia, denominazione, data, orarioInizio, orarioFine, idSerie);

                if (!idVisti.add(p.getId())) {
                    throw new ArchivioException("Prenotazione duplicata nell'archivio (id: " + p.getId() + ").", null);
                }

                List<Prenotazione> delGiorno = perGiornoTemp.computeIfAbsent(data, k -> new ArrayList<>());
                for (Prenotazione esistente : delGiorno) {
                    if ((esistente.getAula().equals(aula) || esistente.getDocente().equals(docente))
                            && p.siSovrapponeA(esistente)) {
                        throw new ArchivioException(
                                "L'archivio contiene prenotazioni sovrapposte nella data " + data + ".", null);
                    }
                }
                delGiorno.add(p);
                nuovePrenotazioni.add(p);
            } catch (IllegalArgumentException | DateTimeParseException | ValidazioneException e) {
                throw new ArchivioException("Dati prenotazione non validi nel file: " + e.getMessage(), e);
            }
        }
        this.prenotazioni = nuovePrenotazioni;
    }

    private String leggiTesto(JsonNode nodo, String campo) throws ArchivioException {
        if (nodo == null || !nodo.isObject() || nodo.get(campo) == null || !nodo.get(campo).isTextual()) {
            throw new ArchivioException("Campo testuale '" + campo + "' mancante o non valido.", null);
        }
        return nodo.get(campo).asText();
    }

    private int leggiIntero(JsonNode nodo, String campo) throws ArchivioException {
        if (nodo == null || !nodo.isObject() || nodo.get(campo) == null || !nodo.get(campo).isInt()) {
            throw new ArchivioException("Campo intero '" + campo + "' mancante o non valido.", null);
        }
        return nodo.get(campo).asInt();
    }

    /**
     * @brief Allinea gli indici interni alla lista corrente delle prenotazioni.
     *
     * @post prenotazioniPerData, prenotazioniPerSerie e prenotazioniPerId contengono esattamente le prenotazioni in memoria.
     */
    private void ricostruisciIndici() {
        prenotazioniPerData.clear();
        prenotazioniPerSerie.clear();
        prenotazioniPerId.clear();

        for (Prenotazione p : prenotazioni) {
            prenotazioniPerId.put(p.getId(), p);

            List<Prenotazione> listaPerData = prenotazioniPerData.get(p.getData());
            if (listaPerData == null) {
                listaPerData = new ArrayList<>();
                prenotazioniPerData.put(p.getData(), listaPerData);
            }
            listaPerData.add(p);

            if (p.isRicorrente()) {
                List<Prenotazione> listaPerSerie = prenotazioniPerSerie.get(p.getIdSerie());
                if (listaPerSerie == null) {
                    listaPerSerie = new ArrayList<>();
                    prenotazioniPerSerie.put(p.getIdSerie(), listaPerSerie);
                }
                listaPerSerie.add(p);
            }
        }
    }
}