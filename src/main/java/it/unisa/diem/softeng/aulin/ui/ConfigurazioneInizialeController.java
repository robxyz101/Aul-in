package it.unisa.diem.softeng.aulin.ui;

import it.unisa.diem.softeng.aulin.service.ImpostazioniService;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;
import java.util.List;

/**
 * @brief Controller del banner superiore di configurazione iniziale.
 *
 * Verifica tramite ImpostazioniService quali anagrafiche minime (edifici, aule, docenti)
 * manchino ancora per operare, visualizza il banner elencando i soli elementi mancanti
 * e offre un collegamento diretto alla sezione Impostazioni per importare un archivio.
 *
 * @invariant impostazioniService != null
 *
 * @see FinestraPrincipaleController
 * @see ImpostazioniService
 */
public class ConfigurazioneInizialeController {
    private final ImpostazioniService impostazioniService;
    private Runnable apriImpostazioni;
    
    @FXML
    private Pane banner;
    @FXML
    private Label dettaglioBanner;

    /**
     * @brief Costruisce il controller del banner di configurazione iniziale.
     *
     * @param[in] impostazioniService Servizio per verificare lo stato delle anagrafiche minime.
     *
     * @pre impostazioniService != null
     *
     * @post Il controller è pronto a verificare lo stato di configurazione iniziale.
     */
    public ConfigurazioneInizialeController(ImpostazioniService impostazioniService) {
        this.impostazioniService = impostazioniService;
    }

    /**
     * @brief Registra l'azione da eseguire quando l'operatore seleziona il collegamento a Impostazioni.
     *
     * @param[in] apriImpostazioni Callback fornito da FinestraPrincipaleController.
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
     * il banner; altrimenti lo mostra indicando i soli elementi ancora da inserire.
     *
     * @post Il banner è visibile se e solo se manca almeno un'anagrafica minima.
     */
    public void aggiornaStato() {
        List<String> mancanti = impostazioniService.getAnagraficheMancanti();
        boolean visibile = !mancanti.isEmpty();
        banner.setVisible(visibile);
        banner.setManaged(visibile);
        if (visibile){
                dettaglioBanner.setText("Inserisci almeno " + String.join(", ", mancanti)
                    + ", oppure carica un archivio.");
        }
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
        if (apriImpostazioni != null){
            apriImpostazioni.run();
        }
    }
}

