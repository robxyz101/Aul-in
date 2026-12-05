package it.unisa.diem.softeng.aulin.ui;

import it.unisa.diem.softeng.aulin.service.ImpostazioniService;
import javafx.fxml.FXML;

/**
 * @brief Controller del banner superiore di configurazione iniziale (UC1, BF05).
 *
 * Verifica tramite @ref ImpostazioniService quali anagrafiche minime (edifici, aule, docenti)
 * manchino ancora per operare, visualizza il banner elencando i soli elementi mancanti
 * e offre un collegamento diretto alla sezione Impostazioni per importare un archivio (FI5.1, FI5.2).
 *
 * @invariant impostazioniService != null
 *
 * @see FinestraPrincipaleController
 * @see ImpostazioniService
 */
public class ConfigurazioneInizialeController {
    private final ImpostazioniService impostazioniService;
    private Runnable apriImpostazioni;

    /**
     * @brief Costruisce il controller del banner di configurazione iniziale.
     *
     * @param[in] impostazioniService Servizio per verificare lo stato delle anagrafiche minime.
     *
     * @pre impostazioniService != null
     *
     * post Il controller è pronto a verificare lo stato di configurazione iniziale.
     */
    public ConfigurazioneInizialeController(ImpostazioniService impostazioniService) {
        this.impostazioniService = impostazioniService;
    }

    /**
     * @brief Registra l'azione da eseguire quando l'operatore seleziona il collegamento a Impostazioni.
     *
     * @param[in] apriImpostazioni Callback fornito da @ref FinestraPrincipaleController.
     *
     * @pre apriImpostazioni != null
     *
     * @post La pressione del pulsante "Vai a Impostazioni" invoca @c apriImpostazioni.
     */
    public void setApriImpostazioni(Runnable apriImpostazioni) {
        this.apriImpostazioni = apriImpostazioni;
    }

    /**
     * @brief Aggiorna la visibilità e il contenuto del banner in base alle anagrafiche mancanti.
     *
     * Interroga @c impostazioniService.getAnagraficheMancanti(): se la lista è vuota nasconde
     * il banner; altrimenti lo mostra indicando i soli elementi ancora da inserire (FI5.1).
     *
     * @post Il banner è visibile se e solo se manca almeno un'anagrafica minima.
     */
    public void aggiornaStato() {

    }

    /**
     * @brief Gestore FXML del pulsante di accesso rapido alla sezione Impostazioni.
     *
     * Invoca il callback @c apriImpostazioni se configurato.
     *
     * @post Se @c apriImpostazioni != null, la finestra principale apre la sezione Impostazioni.
     */
    @FXML
    private void vaiAImpostazioni() {

    }
}