package it.unisa.diem.softeng.aulin.service;

import it.unisa.diem.softeng.aulin.model.Docente;
import it.unisa.diem.softeng.aulin.model.ValidazioneException;
import it.unisa.diem.softeng.aulin.storage.ArchivioDati;
import it.unisa.diem.softeng.aulin.storage.ArchivioException;
import it.unisa.diem.softeng.aulin.model.Formati;
import it.unisa.diem.softeng.aulin.model.Prenotazione;
import java.util.List;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Locale;

/**
 * @brief Servizio applicativo per la gestione dell'anagrafica dei docenti.
 *
 * Coordina l'inserimento, la modifica, la cancellazione e la consultazione ordinata
 * dei docenti, applicando le regole che coinvolgono più entità: unicità dell'indirizzo mail
 * (case-insensitive), blocco dell'eliminazione in presenza di prenotazioni collegate
 * e persistenza atomica con ripristino in memoria in caso di errore.
 *
 * @invariant archivio != null
 *
 * @see Docente
 * @see ArchivioDati
 * @see RiferimentoPendenteException
 */
public class DocenteService {
    private final ArchivioDati archivio;

    /**
     * @brief Costruisce il servizio di gestione docenti iniettando l'archivio dati.
     *
     * @param[in] archivio Astrazione dell'archivio dati da utilizzare per lettura e persistenza.
     *
     * @pre archivio != null
     *
     * @post Il servizio opera sull'archivio fornito.
     * 
     */
    public DocenteService(ArchivioDati archivio) {
        //defensive programming
        assert archivio != null : "precondizione violata: archivio null";
        this.archivio = archivio;
    }

    /**
     * @brief Registra un nuovo docente nell'archivio dopo aver verificato validità e unicità della mail.
     *
     * @param[in] email Indirizzo e-mail univoco del docente.
     * @param[in] nome Nome proprio del docente.
     * @param[in] cognome Cognome del docente.
     *
     * @pre email, nome e cognome rispettano le invarianti di Docente.
     * @pre Non esiste già un docente nell'archivio con la stessa e-mail (confronto case-insensitive).
     *
     * @return Istanza di Docente creata e salvata nell'archivio.
     *
     * @post Il nuovo docente è presente nell'archivio in memoria e persistito su file;
     *       in caso di errore di salvataggio lo stato in memoria viene ripristinato.
     *
     * @throws ValidazioneException Se i dati non sono validi o l'e-mail è già registrata.
     * @throws ArchivioException Se il salvataggio dell'archivio fallisce.
     */
    public Docente aggiungiDocente(String email, String nome, String cognome) throws ArchivioException {
        Docente nuovo = new Docente(email, nome, cognome);
        verificaEmailLibera(nuovo.getMail(), null);
        List<Docente> precedenti = archivio.getDocenti();
        List<Docente> aggiornati = new ArrayList<>(precedenti);
        aggiornati.add(nuovo);
        archivio.setDocenti(aggiornati);
        try{
            archivio.salva();
        } catch (ArchivioException e){
            archivio.setDocenti(precedenti);
            throw e;
        }
        return nuovo;
    }

    /**
     * @brief Modifica i dati anagrafici di un docente esistente garantendo l'unicità della nuova e-mail.
     *
     * Aggiornando l'istanza esistente di Docente, tutte le prenotazioni collegate
     * riflettono automaticamente i dati aggiornati preservando l'integrità referenziale.
     *
     * @param[in] emailOriginale Indirizzo e-mail corrente del docente da modificare.
     * @param[in] nuovaEmail Nuovo indirizzo e-mail del docente.
     * @param[in] nuovoNome Nuovo nome del docente.
     * @param[in] nuovoCognome Nuovo cognome del docente.
     *
     * @pre Esiste un docente nell'archivio identificato da emailOriginale (case-insensitive).
     * @pre nuovaEmail non è già assegnata a un altro docente diverso da quello in modifica.
     *
     * @post Il docente è aggiornato e l'archivio è salvato; in caso di errore lo stato precedente viene ripristinato.
     *
     * @throws ValidazioneException Se il docente originale non esiste, i nuovi dati non sono validi o la nuova e-mail è duplicata.
     * @throws ArchivioException Se il salvataggio dell'archivio fallisce.
     */
    public void modificaDocente(String emailOriginale, String nuovaEmail,
                                String nuovoNome, String nuovoCognome) throws ArchivioException {
        Docente docente = trova(emailOriginale);
        verificaEmailLibera(Formati.formattaStringa(nuovaEmail).toLowerCase(Locale.ROOT), docente);
        String vecchiaEmail = docente.getMail();
        String vecchioNome = docente.getNome();
        String vecchioCognome = docente.getCognome();
        docente.modifica(nuovaEmail, nuovoNome, nuovoCognome);
        try{
            archivio.salva();
        } catch (ArchivioException e){
            docente.modifica(vecchiaEmail, vecchioNome, vecchioCognome);
            throw e;
        }
    }
    

    /**
     * @brief Elimina un docente dall'archivio se non risultano prenotazioni a lui associate.
     *
     * @param[in] email Indirizzo e-mail identificativo del docente da eliminare.
     *
     * @pre Esiste un docente nell'archivio con l'e-mail specificata (case-insensitive).
     * @pre Nessuna prenotazione nell'archivio fa riferimento al docente.
     *
     * @post Il docente è rimosso dall'archivio e la modifica è salvata;
     *       in caso di errore lo stato in memoria viene ripristinato.
     *
     * @throws ValidazioneException Se l'e-mail è nulla/vuota o non corrisponde ad alcun docente registrato.
     * @throws RiferimentoPendenteException Se esistono prenotazioni collegate al docente (riportate nell'eccezione).
     * @throws ArchivioException Se il salvataggio dell'archivio fallisce.
     */
    public void eliminaDocente(String email) throws RiferimentoPendenteException, ArchivioException {
        Docente docente = trova(email);
        List<Prenotazione> collegate = new ArrayList<>();
        for(Prenotazione p : archivio.getPrenotazioni()){
            if(p.getDocente() == docente){
                collegate.add(p);
            }
        }
        if(!collegate.isEmpty()){
            throw new RiferimentoPendenteException(collegate, Collections.emptyList());
        }
        List<Docente> precedenti = archivio.getDocenti();
        List<Docente> aggiornati = new ArrayList <>(precedenti);
        aggiornati.remove(docente);
        archivio.setDocenti(aggiornati);
        try{
            archivio.salva();
        } catch (ArchivioException e) {
            archivio.setDocenti(precedenti);
            throw e;
        }
    }

    /**
     * @brief Restituisce tutti i docenti registrati ordinati alfabeticamente per cognome e nome.
     *
     * @return Lista dei docenti ordinata per cognome e, a parità, per nome (case-insensitive).
     *
     * @post Lo stato interno dell'archivio non viene modificato.
     */
    public List<Docente> getTuttiDocentiOrdinati() {
        List<Docente> elenco = new ArrayList<>(archivio.getDocenti());
        elenco.sort(Comparator.comparing(Docente::getCognome, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(Docente::getNome,String.CASE_INSENSITIVE_ORDER));
        return elenco;
    }

    /**
     * 
     * @param email e-mail del docente
     * 
     * @return il docente registrato con quellla e-mail
     * 
     * @throws ValidazioneException se il docente non è registrato
     */
    
    private Docente trova(String email){
        String e = Formati.formattaStringa(email);
        for(Docente d : archivio.getDocenti()){
            if(d.getMail().equalsIgnoreCase(e)){
                return d;
            }
        }
        throw new ValidazioneException ("email", "Il docente \"" + e + "\" non è registrato." );
    }
    
    
    


/**
 * @brief Verifica che l'e-mail non sia associata a un altro docente.
 * 
 * @param email email da verificare
 * @param escluso docente da non considerare (quello in modifica)
 * 
 * @throws ValidazioneException se l'e-mail è già usata.
 */

    private void verificaEmailLibera(String email, Docente escluso) {
        for (Docente d : archivio.getDocenti()) {
            if (d != escluso && d.getMail().equalsIgnoreCase(email)) {
                throw new ValidazioneException("email", "L'e-mail \"" + d.getMail() + "\" è già associata a "
                        + d.getCognome() + " " + d.getNome() + ".");
            }
        }
    }
}