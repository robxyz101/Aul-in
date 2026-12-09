package it.unisa.diem.softeng.aulin.service;

import it.unisa.diem.softeng.aulin.model.Impostazioni;
import it.unisa.diem.softeng.aulin.model.ModalitaVisualizzazione;
import it.unisa.diem.softeng.aulin.model.ValidazioneException;
import it.unisa.diem.softeng.aulin.storage.ArchivioDati;
import it.unisa.diem.softeng.aulin.storage.ArchivioException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * @brief Servizio applicativo per la gestione delle impostazioni e delle operazioni sull'archivio.
 *
 * Gestisce lettura e aggiornamento delle preferenze (stato delle notifiche e-mail e modalità
 * di visualizzazione), verifica al primo avvio se l'archivio è vuoto o privo delle anagrafiche
 * minime e delega ad ArchivioDati la creazione dei backup e l'importazione da file esterno.
 * Nel caso di errore durante il salvataggio delle impostazioni, le modifiche restano comunque
 * attive in memoria per la sessione corrente e viene rilanciata ArchivioException per avvisare l'operatore.
 *
 * @invariant archivio != null
 *
 * @see Impostazioni
 * @see ModalitaVisualizzazione
 * @see ArchivioDati
 */
public class ImpostazioniService {
    private final ArchivioDati archivio;

    /**
     * @brief Costruisce il servizio impostazioni iniettando l'archivio dati.
     *
     * @param[in] archivio Astrazione dell'archivio dati da utilizzare.
     *
     * @pre archivio != null
     *
     * @post Il servizio opera sull'archivio fornito.
     */
    public ImpostazioniService(ArchivioDati archivio) {
        //defensive programming
        assert archivio != null : "precondizione violata: archivio null";
        this.archivio = archivio;
    }

    /**
     * @brief Restituisce le impostazioni applicative correntemente attive.
     *
     * @return Oggetto Impostazioni corrente (mai null).
     *
     * @post Lo stato interno dell'archivio non viene modificato.
     */
    public Impostazioni getImpostazioni() {
        return archivio.getImpostazioni();
    }

    /**
     * @brief Verifica se l'archivio è privo di dati anagrafici e di prenotazioni.
     *
     * Utilizzato all'avvio per stabilire se proporre la configurazione iniziale guidata.
     *
     * @return true se tutte le liste dell'archivio (edifici, aule, docenti, prenotazioni) sono vuote, false altrimenti.
     *
     * @post Lo stato interno dell'archivio non viene modificato.
     */
    public boolean isArchivioVuoto() {
        return archivio.getEdifici().isEmpty() &&
               archivio.getAule().isEmpty() &&
               archivio.getDocenti().isEmpty() &&
               archivio.getPrenotazioni().isEmpty();
    }

    /**
     * @brief Restituisce le anagrafiche minime ancora assenti nell'archivio.
     *
     * Utilizzato per mostrare all'operatore gli elementi che mancano per completare
     * la configurazione iniziale (almeno un edificio, un'aula e un docente).
     *
     * @return Lista delle anagrafiche mancanti (vuota se sono presenti tutte).
     *
     * @post Lo stato interno dell'archivio non viene modificato.
     */
    public List<String> getAnagraficheMancanti() {
        List<String> anagraficheMancanti = new ArrayList<>();

        if(archivio.getEdifici().isEmpty()){
            anagraficheMancanti.add("1 Edificio");
        }

        if(archivio.getAule().isEmpty()){
            anagraficheMancanti.add("1 Aula");
        }

        if(archivio.getDocenti().isEmpty()){
            anagraficheMancanti.add("1 Docente");
        }

        return anagraficheMancanti;
    }

    /**
     * @brief Verifica se l'archivio contiene almeno un edificio, un'aula e un docente.
     *
     * Utilizzato per stabilire se la configurazione minima dell'archivio è completa.
     *
     * @return true se edifici, aule e docenti contengono almeno un elemento ciascuno, false altrimenti.
     *
     * @post Lo stato interno dell'archivio non viene modificato.
     */
    public boolean isConfigurazioneMinimaCompleta() {
        return getAnagraficheMancanti().isEmpty();
    }

    /**
     * @brief Attiva o disattiva l'invio delle notifiche mail ai docenti con effetto immediato.
     *
     * Se il salvataggio su file fallisce, l'impostazione resta comunque attiva in memoria
     * per la sessione corrente e viene rilanciata ArchivioException.
     *
     * @param[in] attive true per attivare le notifiche mail, false per disattivarle.
     *
     * @post getImpostazioni().isNotificheAttive() == attive.
     *
     * @throws ArchivioException Se la persistenza su file dell'archivio fallisce.
     */
    public void aggiornaNotificheAttive(boolean attive) throws ArchivioException {
        archivio.getImpostazioni().setNotificheAttive(attive);
        archivio.salvaImpostazioni();
    }

    /**
     * @brief Aggiorna la modalità di visualizzazione grafica dell'interfaccia.
     *
     * Se il salvataggio su file fallisce, la modalità scelta resta attiva in memoria
     * per la sessione corrente e viene rilanciata ArchivioException.
     *
     * @param[in] modalita Nuova modalità di visualizzazione (NORMALE, HIGH_CONTRAST o EYE_REST).
     *
     * @pre modalita != null
     *
     * @post getImpostazioni().getModalitaVisualizzazione() == modalita.
     *
     * @throws ValidazioneException Se modalita è null.
     * @throws ArchivioException Se la persistenza su file dell'archivio fallisce.
     */
    public void aggiornaModalitaVisualizzazione(ModalitaVisualizzazione modalita) throws ArchivioException {
        archivio.getImpostazioni().setModalitaVisualizzazione(modalita);
        archivio.salvaImpostazioni();
    }

    /**
     * @brief Esporta una copia di backup dell'archivio corrente nel percorso specificato.
     *
     * @param[in] percorso Percorso del file di destinazione del backup.
     *
     * @pre percorso != null
     *
     * @post Una copia integra dell'archivio è salvata in percorso senza alterare l'archivio attivo.
     *
     * @throws ValidazioneException Se percorso è null.
     * @throws ArchivioException Se si verifica un errore di scrittura del file di backup.
     */
    public void esportaBackup(Path percorso) throws ArchivioException {
        archivio.creaBackup(percorso);
    }

    /**
     * @brief Importa e valida un archivio da file esterno sostituendo quello corrente.
     *
     * @param[in] percorso Percorso del file archivio da importare.
     *
     * @pre percorso != null
     *
     * @post Se il file è valido, sostituisce atomicamente l'archivio corrente;
     *       in caso di errore l'archivio precedente resta invariato.
     *
     * @throws ValidazioneException Se percorso è null.
     * @throws ArchivioException Se il file non esiste, è illeggibile, danneggiato o semanticamente non valido.
     */
    public void importaArchivio(Path percorso) throws ArchivioException {
        archivio.importaDaFile(percorso);
    }
}