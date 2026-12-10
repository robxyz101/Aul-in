package it.unisa.diem.softeng.aulin.ui;

import it.unisa.diem.softeng.aulin.model.ModalitaVisualizzazione;
import javafx.scene.Scene;
import javafx.scene.control.DialogPane;

import java.util.Arrays;
import java.util.List;

/**
 * @brief Gestisce la modalità di visualizzazione grafica attiva e i relativi fogli di stile CSS.
 *
 * Mantiene la modalità corrente (@c NORMALE, @c HIGH_CONTRAST o @c EYE_REST), applica
 * il foglio comune @c base.css insieme al foglio specifico del tema alla scena principale
 * e fornisce i metodi per uniformare finestre modali e @c DialogPane.
 *
 * @invariant scenaPrincipale != null
 * @invariant modalitaCorrente != null
 * 
 * @see ModalitaVisualizzazione
 * @see Dialoghi
 * @see ImpostazioniController
 */
public class GestoreTema {
    private final Scene scenaPrincipale;
    private ModalitaVisualizzazione modalitaCorrente;

    /**
     * @brief Costruisce il gestore del tema e applica subito la modalità iniziale alla scena principale.
     *
     * @param[in] scenaPrincipale Scena della finestra principale dell'applicazione.
     * @param[in] iniziale Modalità di visualizzazione salvata nelle impostazioni.
     * 
     * @pre scenaPrincipale != null && iniziale != null
     * 
     * @post getModalitaCorrente() == iniziale e la scena principale utilizza i relativi fogli CSS.
     */
    public GestoreTema(Scene scenaPrincipale, ModalitaVisualizzazione iniziale) {
        this.scenaPrincipale = scenaPrincipale;
        applica(iniziale == null ? ModalitaVisualizzazione.NORMALE : iniziale);
    }

    /**
     * @brief Cambia la modalità corrente e aggiorna i fogli di stile della scena principale.
     *
     * @param[in] modalita Nuova modalità di visualizzazione da attivare.
     * 
     * @pre modalita != null
     * 
     * @post getModalitaCorrente() == modalita e @c scenaPrincipale riflette immediatamente il nuovo tema.
     */
    public void applica(ModalitaVisualizzazione modalita) {
        this.modalitaCorrente = modalita;
        applicaA(scenaPrincipale);
    }

    /**
     * @brief Applica i fogli di stile della modalità corrente a una scena secondaria.
     *
     * Utilizzato da Dialoghi#apriMaschera(javafx.scene.Parent, String) per uniformare
     * le maschere modali e le finestre di dettaglio.
     *
     * @param[in] scena Scena a cui applicare il tema corrente.
     * 
     * @pre scena != null
     * 
     * @post La lista degli stylesheet di @c scena contiene @c base.css e il tema corrente.
     */
    public void applicaA(Scene scena) {scena.getStylesheets().setAll(fogliDiStile());}

    /**
     * @brief Applica i fogli di stile della modalità corrente a un pannello di dialogo JavaFX.
     *
     * Utilizzato da Dialoghi per stilizzare @c Alert e finestre di conferma o scelta.
     *
     * @param[in] pannello Pannello @c DialogPane da stilizzare.
     * 
     * @pre pannello != null
     * 
     * @post La lista degli stylesheet di @c pannello contiene @c base.css e il tema corrente.
     */
    public void applicaA(DialogPane pannello) {pannello.getStylesheets().setAll(fogliDiStile());}

    /**
     * @brief Restituisce la modalità di visualizzazione correntemente attiva.
     *
     * @return Valore corrente di ModalitaVisualizzazione (mai @c null).
     */
    public ModalitaVisualizzazione getModalitaCorrente() {
        return modalitaCorrente;
    }

    /**
     * @return il foglio comune e il foglio della modalità corrente
     */
    private List<String> fogliDiStile() {
        String tema;
        switch (modalitaCorrente) {
            case HIGH_CONTRAST:
                tema = "css/tema-high-contrast.css";
                break;
            case EYE_REST:
                tema = "css/tema-eye-rest.css";
                break;
            default:
                tema = "css/tema-normale.css";
        }
        return Arrays.asList(
                GestoreTema.class.getResource("css/base.css").toExternalForm(),
                GestoreTema.class.getResource(tema).toExternalForm());
    }
}