package it.unisa.diem.softeng.aulin.model;

/**
 * @brief Rappresenta le preferenze globali di configurazione dell'applicazione.
 *
 * Memorizza lo stato di attivazione delle notifiche mail ai docenti e la
 * modalità di visualizzazione grafica attiva.
 *
 * @invariant modalitaVisualizzazione != null
 *
 * @see ModalitaVisualizzazione
 */
public class Impostazioni {
    private boolean notificheAttive = true;
    private ModalitaVisualizzazione modalitaVisualizzazione = ModalitaVisualizzazione.NORMALE;

    /**
     * @brief Costruisce le impostazioni con i valori predefiniti di sistema.
     *
     * @post isNotificheAttive() == true
     * @post getModalitaVisualizzazione() == ModalitaVisualizzazione.NORMALE
     */
    public Impostazioni() {}

    /**
     * @brief Costruisce le impostazioni con i parametri specificati.
     *
     * @param[in] notificheAttive true per abilitare l'invio di mail ai docenti, false altrimenti.
     * @param[in] modalitaVisualizzazione Tema grafico da applicare all'interfaccia.
     *
     * @pre modalitaVisualizzazione != null
     *
     * @post isNotificheAttive() == notificheAttive
     * @post getModalitaVisualizzazione() == modalitaVisualizzazione
     *
     * @throws ValidazioneException Se modalitaVisualizzazione è null.
     */
    public Impostazioni(boolean notificheAttive, ModalitaVisualizzazione modalitaVisualizzazione) {
        this.notificheAttive = notificheAttive;
        setModalitaVisualizzazione(modalitaVisualizzazione);
    }

    /**
     * @brief Indica se l'invio automatico delle notifiche mail è attivo.
     *
     * @return true se le notifiche sono attive, false altrimenti.
     */
    public boolean isNotificheAttive() {
        return notificheAttive;
    }

    /**
     * @brief Abilita o disabilita l'invio delle notifiche mail ai docenti.
     *
     * @param[in] attive Nuovo stato di attivazione delle notifiche.
     *
     * @post isNotificheAttive() == attive
     */
    public void setNotificheAttive(boolean attive) {
        this.notificheAttive = attive;
    }

    /**
     * @brief Restituisce la modalità di visualizzazione correntemente selezionata.
     *
     * @return Modalità di visualizzazione attiva (mai null).
     */
    public ModalitaVisualizzazione getModalitaVisualizzazione() {
        return modalitaVisualizzazione;
    }

    /**
     * @brief Imposta la modalità di visualizzazione grafica.
     *
     * @param[in] modalita Nuova modalità di visualizzazione.
     *
     * @pre modalita != null
     *
     * @post getModalitaVisualizzazione() == modalita
     *
     * @throws ValidazioneException Se modalita è null.
     */
    public void setModalitaVisualizzazione(ModalitaVisualizzazione modalita) {
        if (modalita == null){
            throw  new ValidazioneException("modalitaVisualizzazione", "La modalità di visualizzazione è obbligatoria.");
        }
        this.modalitaVisualizzazione = modalita;
    }
}