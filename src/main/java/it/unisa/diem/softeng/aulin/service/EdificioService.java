package it.unisa.diem.softeng.aulin.service;

import it.unisa.diem.softeng.aulin.model.Aula;
import it.unisa.diem.softeng.aulin.model.Edificio;
import it.unisa.diem.softeng.aulin.model.Formati;
import it.unisa.diem.softeng.aulin.model.Prenotazione;
import it.unisa.diem.softeng.aulin.model.ValidazioneException;
import it.unisa.diem.softeng.aulin.storage.ArchivioDati;
import it.unisa.diem.softeng.aulin.storage.ArchivioException;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.LinkedHashSet;

/**
 * @brief Servizio applicativo per la gestione dell'anagrafica degli edifici.
 *
 * Coordina inserimento, modifica, cancellazione ed elenco degli edifici.
 * Garantisce l'unicità del nome dell'edificio (case-insensitive), la propagazione
 * della modifica del nome a tutte le aule associate e la gestione della cancellazione:
 * se l'edificio contiene aule con prenotazioni collegate lancia RiferimentoPendenteException,
 * altrimenti elimina l'edificio insieme alle sue aule libere da prenotazioni.
 *
 * @invariant archivio != null
 *
 * @see Edificio
 * @see AulaService
 * @see ArchivioDati
 * @see RiferimentoPendenteException
 */
public class EdificioService {

    private final ArchivioDati archivio;

    /**
     * @brief Costruisce il servizio di gestione edifici iniettando l'archivio dati.
     *
     * @param[in] archivio Astrazione dell'archivio dati da utilizzare per lettura e persistenza.
     *
     * @pre archivio != null
     *
     * @post Il servizio opera sull'archivio fornito.
     */
    public EdificioService(ArchivioDati archivio) {
        //defensive programming
        assert archivio != null : "precondizione violata: archivio null";
        this.archivio = archivio;
    }

    /**
     * @brief Registra un nuovo edificio nell'archivio verificandone validità e unicità del nome.
     *
     * @param[in] nome Nome univoco dell'edificio.
     *
     * @pre nome != null && !nome.trim().isEmpty()
     * @pre Non esiste già un edificio con lo stesso nome (case-insensitive).
     *
     * @return Istanza di Edificio creata e salvata nell'archivio.
     *
     * @post L'edificio è aggiunto e salvato; in caso di errore di salvataggio lo stato in memoria è ripristinato.
     *
     * @throws ValidazioneException Se il nome è non valido o già presente nell'anagrafica edifici.
     * @throws ArchivioException Se il salvataggio dell'archivio fallisce.
     */
    public Edificio aggiungiEdificio(String nome) throws ArchivioException {
        
        Edificio nuovoEdificio = new Edificio(nome);
        verificaUnicità(nuovoEdificio);

        List<Edificio> vecchiaLista = archivio.getEdifici();
        List<Edificio> nuovaLista = new ArrayList<>(vecchiaLista);

        nuovaLista.add(nuovoEdificio);
        archivio.setEdifici(nuovaLista);
        try {
            archivio.salva();
        } catch(ArchivioException ex){
            archivio.setEdifici(vecchiaLista);
            throw ex;
        }

        return nuovoEdificio;
    }

    /**
     * @brief Modifica il nome di un edificio esistente aggiornando coerentemente tutte le aule associate.
     *
     * @param[in] nomeOriginale Nome corrente dell'edificio da modificare.
     * @param[in] nuovoNome Nuova denominazione da assegnare all'edificio.
     *
     * @pre Esiste un edificio con nomeOriginale (case-insensitive).
     * @pre nuovoNome != null && !nuovoNome.trim().isEmpty() e non coincide con il nome di un altro edificio.
     *
     * @post L'edificio e il campo edificio di tutte le aule associate riportano nuovoNome, e l'archivio è salvato;
     *       in caso di errore lo stato precedente di edifici e aule viene ripristinato.
     *
     * @throws ValidazioneException Se l'edificio originale non esiste, il nuovo nome non è valido o è duplicato.
     * @throws ArchivioException Se il salvataggio dell'archivio fallisce.
     */
    public void modificaEdificio(String nomeOriginale, String nuovoNome) throws ArchivioException {
        
        Edificio edificio = trovaEdificio(nomeOriginale);
        Edificio candidato = new Edificio(nuovoNome);

        if(!edificio.equals(candidato)){
            verificaUnicità(candidato);
        }
        edificio.setNome(nuovoNome);

        try {
            archivio.salva();
        } catch(ArchivioException ex){
            edificio.setNome(nomeOriginale);
            throw ex;
        }
    }

    /**
     * @brief Elimina un edificio e tutte le sue aule, purché nessuna di esse abbia prenotazioni.
     *
     * Se almeno un'aula appartenente all'edificio è referenziata da prenotazioni nell'archivio,
     * la cancellazione viene bloccata riportando sia le prenotazioni sia le aule coinvolte.
     *
     * @param[in] nome Nome identificativo dell'edificio da eliminare.
     *
     * @pre Esiste un edificio con il nome specificato (case-insensitive).
     * @pre Nessuna aula associata all'edificio ha prenotazioni collegate.
     *
     * @post L'edificio e tutte le sue aule (prive di prenotazioni) sono rimossi e l'archivio è salvato;
     *       in caso di errore lo stato in memoria viene ripristinato.
     *
     * @throws ValidazioneException Se il nome è nullo/vuoto o non corrisponde ad alcun edificio registrato.
     * @throws RiferimentoPendenteException Se esistono aule dell'edificio con prenotazioni collegate.
     * @throws ArchivioException Se il salvataggio dell'archivio fallisce.
     */
    public void eliminaEdificio(String nome) throws RiferimentoPendenteException, ArchivioException {
        Edificio edificio = trovaEdificio(nome);
        
        List<Aula> auleEdificio = new ArrayList<>();
        for (Aula a : archivio.getAule()){
            if(a.getEdificio().equals(edificio))
                auleEdificio.add(a);
        }

        List<Prenotazione> prenotazioniEdificio = new ArrayList<>();
        Set<Aula> aulePrenotate = new LinkedHashSet<>();
        for (Prenotazione p : archivio.getPrenotazioni()) {
            if (auleEdificio.contains(p.getAula())) {
                prenotazioniEdificio.add(p);
                aulePrenotate.add(p.getAula());
            }
        }

        if(!prenotazioniEdificio.isEmpty())
            throw new RiferimentoPendenteException(prenotazioniEdificio, new ArrayList<>(aulePrenotate));

        List<Edificio> vecchiEdifici = new ArrayList<>(archivio.getEdifici());
        List<Aula> vecchieAule = new ArrayList<>(archivio.getAule());

        List<Edificio> nuoviEdifici = new ArrayList<>(vecchiEdifici);
        nuoviEdifici.remove(edificio);

        List<Aula> nuoveAule = new ArrayList<>(vecchieAule);
        nuoveAule.removeAll(auleEdificio);

        archivio.setEdifici(nuoviEdifici);
        archivio.setAule(nuoveAule);

        try {
            archivio.salva();
        } catch (ArchivioException ex) {
            archivio.setEdifici(vecchiEdifici);
            archivio.setAule(vecchieAule);
            throw ex;
        }
        
    }

    /**
     * @brief Restituisce l'elenco completo di tutti gli edifici registrati nell'archivio.
     *
     * @return Lista degli edifici presenti nell'archivio (vuota se non ve ne sono), ordinata per nome.
     *
     * @post Lo stato interno dell'archivio non viene modificato.
     */
    public List<Edificio> getTuttiEdifici() {
        List<Edificio> lista = new ArrayList<>(archivio.getEdifici());
        lista.sort(Comparator.comparing(Edificio::getNome, String.CASE_INSENSITIVE_ORDER));
        return lista;
    }


    /**
     * Verifica che non sia presente in archivio un Edificio uguale a quello passato come parametro.
     * 
     * @throws ValidazioneException se esiste già un Edificio con lo stesso nome in archivio.
     */
    private void verificaUnicità(Edificio candidato){
        if(archivio.getEdifici().contains(candidato)){
            throw new ValidazioneException("nome", "Esiste già un edificio con questo nome."); 
        }
    }

    /**
     * Trova un Edificio in archivio ricercandolo per Nome.
     * 
     * @throws ValidazioneException se non esiste alcun Edificio con quel Nome in archivio.
     */
    private Edificio trovaEdificio(String nome){
        String n = Formati.formattaStringa(nome);
        for (Edificio e : archivio.getEdifici()){
            if (e.getNome().equalsIgnoreCase(n))
                return e;
        }
        throw new ValidazioneException("nome", "L'edificio " + nome + " non è registrato.");
    }

}