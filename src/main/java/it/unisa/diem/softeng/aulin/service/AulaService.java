package it.unisa.diem.softeng.aulin.service;

import it.unisa.diem.softeng.aulin.model.Aula;
import it.unisa.diem.softeng.aulin.model.Edificio;
import it.unisa.diem.softeng.aulin.model.Formati;
import it.unisa.diem.softeng.aulin.model.Prenotazione;
import it.unisa.diem.softeng.aulin.model.ValidazioneException;
import it.unisa.diem.softeng.aulin.storage.ArchivioDati;
import it.unisa.diem.softeng.aulin.storage.ArchivioException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * @brief Servizio applicativo per la gestione dell'anagrafica delle aule.
 *
 * Gestisce inserimento, modifica, cancellazione ed elenco delle aule didattiche,
 * garantendo l'unicità del codice (case-insensitive), l'appartenenza di ogni aula
 * a un edificio registrato, il blocco della cancellazione se esistono prenotazioni
 * collegate e la persistenza atomica con ripristino in caso di errore.
 *
 * @invariant archivio != null
 *
 * @see Aula
 * @see EdificioService
 * @see ArchivioDati
 * @see RiferimentoPendenteException
 */
public class AulaService {

    private final ArchivioDati archivio;

    /**
     * @brief Costruisce il servizio di gestione aule iniettando l'archivio dati.
     *
     * @param[in] archivio Astrazione dell'archivio dati da utilizzare per lettura e persistenza.
     *
     * @pre archivio != null
     *
     * @post Il servizio opera sull'archivio fornito.
     */
    public AulaService(ArchivioDati archivio) {
        //defensive programming
        assert archivio != null : "precondizione violata: archivio null";
        this.archivio = archivio;
    }

    /**
     * @brief Registra una nuova aula nell'archivio dopo aver verificato validità, unicità del codice ed edificio.
     *
     * @param[in] codice Codice identificativo univoco dell'aula.
     * @param[in] nome Denominazione descrittiva dell'aula.
     * @param[in] edificio Edificio registrato in cui si trova l'aula.
     * @param[in] piano Piano o livello dell'edificio.
     * @param[in] capienza Numero massimo di posti disponibili (> 0).
     *
     * @pre Tutti i parametri rispettano le invarianti di Aula.
     * @pre Non esiste già un'aula con lo stesso codice (case-insensitive).
     * @pre edificio != null ed è registrato nell'anagrafica degli edifici.
     *
     * @return Istanza di Aula creata e salvata nell'archivio.
     *
     * @post La nuova aula è aggiunta e l'archivio è salvato; in caso di errore lo stato in memoria è ripristinato.
     *
     * @throws ValidazioneException Se i dati non sono validi, il codice è duplicato o l'edificio non è registrato.
     * @throws ArchivioException Se il salvataggio dell'archivio fallisce.
     */
    public Aula aggiungiAula(String codice, String nome, Edificio edificio,
                             String piano, int capienza) throws ArchivioException {

        Edificio edificioRegistrato = trovaEdificioRegistrato(edificio);
        Aula nuovaAula = new Aula(codice, nome, edificioRegistrato, piano, capienza);
        verificaUnicità(nuovaAula);

        List<Aula> vecchiaLista = archivio.getAule();
        List<Aula> nuovaLista = new ArrayList<>(vecchiaLista);

        nuovaLista.add(nuovaAula);
        archivio.setAule(nuovaLista);
        try {
            archivio.salva();
        } catch(ArchivioException ex){
            archivio.setAule(vecchiaLista);
            throw ex;
        }

        return nuovaAula;
    }

    /**
     * @brief Modifica i dati di un'aula esistente mantenendo l'unicità del codice e la coerenza dei riferimenti.
     *
     * @param[in] codiceOriginale Codice identificativo corrente dell'aula da modificare.
     * @param[in] codice Nuovo codice identificativo dell'aula.
     * @param[in] nome Nuova denominazione dell'aula.
     * @param[in] edificio Nuovo edificio.
     * @param[in] piano Nuovo piano dell'edificio.
     * @param[in] capienza Nuova capienza massima (> 0).
     *
     * @pre Esiste un'aula identificata da codiceOriginale (case-insensitive).
     * @pre Il nuovo codice non appartiene già a un'altra aula.
     * @pre edificio != null ed è registrato nell'anagrafica degli edifici.
     *
     * @post L'aula è aggiornata (riflettendosi sulle prenotazioni collegate) e l'archivio è salvato;
     *       in caso di errore lo stato precedente viene ripristinato.
     *
     * @throws ValidazioneException Se l'aula originale non esiste, i dati non sono validi, il codice è duplicato o l'edificio non è registrato.
     * @throws ArchivioException Se il salvataggio dell'archivio fallisce.
     */
    public void modificaAula(String codiceOriginale, String codice, String nome,
                             Edificio edificio, String piano, int capienza) throws ArchivioException {
        
        Aula aula = trovaAula(codiceOriginale);
        Edificio edificioRegistrato = trovaEdificioRegistrato(edificio);       
        Aula candidato = new Aula(codice, nome, edificioRegistrato, piano, capienza);

        if(!aula.equals(candidato)){
            verificaUnicità(candidato);
        }
        String nomeOriginale = aula.getNome();
        Edificio edificioOriginale = aula.getEdificio();
        String pianoOriginale = aula.getPiano();
        int capienzaOriginale = aula.getCapienza();
        aula.modifica(codice, nome, edificioRegistrato, piano, capienza);

        try {
            archivio.salva();
        } catch(ArchivioException ex){
            aula.modifica(codiceOriginale, nomeOriginale, edificioOriginale, pianoOriginale, capienzaOriginale);
            throw ex;
        }
    }

    /**
     * @brief Elimina un'aula dall'archivio se non esistono prenotazioni ad essa collegate.
     *
     * @param[in] codice Codice identificativo dell'aula da eliminare.
     *
     * @pre Esiste un'aula nell'archivio con il codice specificato (case-insensitive).
     * @pre Nessuna prenotazione nell'archivio fa riferimento all'aula.
     *
     * @post L'aula è rimossa dall'archivio e la modifica è salvata;
     *       in caso di errore lo stato in memoria viene ripristinato.
     *
     * @throws ValidazioneException Se il codice è nullo/vuoto o non corrisponde ad alcuna aula registrata.
     * @throws RiferimentoPendenteException Se esistono prenotazioni associate all'aula.
     * @throws ArchivioException Se il salvataggio dell'archivio fallisce.
     */
    public void eliminaAula(String codice) throws RiferimentoPendenteException, ArchivioException {
        Aula aula = trovaAula(codice);

        List<Prenotazione> prenotazioniAula = new ArrayList<>();
        for(Prenotazione p : archivio.getPrenotazioni()){
            if(p.getAula().equals(aula))
                prenotazioniAula.add(p);
        }

        if(!prenotazioniAula.isEmpty())
            throw new RiferimentoPendenteException(prenotazioniAula, Collections.emptyList());

        List<Aula> vecchieAule = new ArrayList<>(archivio.getAule());
        List<Aula> nuoveAule = new ArrayList<>(vecchieAule);
        nuoveAule.remove(aula);

        archivio.setAule(nuoveAule);
        try {
            archivio.salva();
        } catch (ArchivioException ex) {
            archivio.setAule(vecchieAule);
            throw ex;
        }
    }

    /**
     * @brief Restituisce l'elenco completo di tutte le aule registrate nell'archivio.
     *
     * @return Lista delle aule presenti nell'archivio (vuota se non ve ne sono), ordinate per nome.
     *
     * @post Lo stato interno dell'archivio non viene modificato.
     */
    public List<Aula> getTutteAule() {
        List<Aula> lista = new ArrayList<>(archivio.getAule());
        lista.sort(Comparator.comparing(Aula::getNome, String.CASE_INSENSITIVE_ORDER));
        return lista;
    }


    /**
     * Verifica che non sia presente in archivio un'Aula uguale a quella passata come parametro.
     * 
     * @throws ValidazioneException se esiste già un'Aula con lo stesso codice in archivio.
     */
    private void verificaUnicità(Aula candidato){
        if(archivio.getAule().contains(candidato)){
            throw new ValidazioneException("codice", "Esiste già un'aula con questo codice."); 
        }
    }

    /**
     * Trova un'Aula in archivio ricercandola per Codice.
     * 
     * @throws ValidazioneException se non esiste alcun Aula con quel Codice in archivio.
     */
    private Aula trovaAula(String codice){
        String c = Formati.formattaStringa(codice);
        for (Aula a : archivio.getAule()){
            if (a.getCodice().equalsIgnoreCase(c))
                return a;
        }
        throw new ValidazioneException("codice", "L'aula " + codice + " non è registrata.");
    }

    /**
     * Verifica che l'edificio passato come parametro al costruttore di aula e al metodo modifica() 
     * sia registrato in archivio e ne restituisce l'istanza condivisa.
     *
     * @throws ValidazioneException se l'edificio è nullo o non è registrato in archivio.
     */
    private Edificio trovaEdificioRegistrato(Edificio edificio) {
        if (edificio == null) 
            throw new ValidazioneException("edificio", "Selezionare un edificio registrato.");

        for (Edificio e : archivio.getEdifici()) {
            if (e.equals(edificio))
                return e;
        }
        
        throw new ValidazioneException("edificio", "L'edificio " + edificio.getNome() + " non è registrato.");
    }

}