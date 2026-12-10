package it.unisa.diem.softeng.aulin.ui;

import it.unisa.diem.softeng.aulin.model.Impostazioni;
import it.unisa.diem.softeng.aulin.model.ModalitaVisualizzazione;
import it.unisa.diem.softeng.aulin.service.ImpostazioniService;
import javafx.fxml.FXML;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.Toggle;
import javafx.scene.control.ToggleGroup;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import java.io.File;
import java.time.LocalDate;

/**
 * @brief Controller della sezione Impostazioni.
 *
 * Consente di cambiare la modalità di visualizzazione grafica, attivare o
 * disattivare le notifiche e-mail ai docenti, importare un archivio da file previa
 * conferma e creare una copia di backup.
 *
 * @invariant impostazioniService != null && gestoreTema != null && dialoghi != null
 * 
 * @see ImpostazioniService
 * @see GestoreTema
 * @see Dialoghi
 */
public class ImpostazioniController {
    private final ImpostazioniService impostazioniService;
    private final GestoreTema gestoreTema;
    private final Dialoghi dialoghi;

    @FXML
    private ToggleGroup gruppoModalita;
    @FXML
    private RadioButton radioNormale;
    @FXML
    private RadioButton radioHighContrast;
    @FXML
    private RadioButton radioEyeRest;
    @FXML
    private CheckBox campoNotifiche;
    @FXML
    private Label statoNotifiche;
    @FXML
    private Label messaggioEsito;

    /**
     * @brief Costruisce il controller della sezione Impostazioni.
     *
     * @param[in] impostazioniService Servizio per impostazioni e gestione archivio.
     * @param[in] gestoreTema Gestore dei fogli di stile dell'interfaccia.
     * @param[in] dialoghi Gestore delle finestre di dialogo.
     * 
     * @pre impostazioniService != null && gestoreTema != null && dialoghi != null
     * 
     * @post Il controller è pronto per essere collegato alla vista Impostazioni.
     */
    public ImpostazioniController(ImpostazioniService impostazioniService,
                                  GestoreTema gestoreTema,
                                  Dialoghi dialoghi) {
        this.impostazioniService = impostazioniService;
        this.gestoreTema = gestoreTema;
        this.dialoghi = dialoghi;
    }

    /**
     * @brief Inizializza i controlli della pagina Impostazioni con i valori correnti salvati.
     *
     * Legge le impostazioni tramite ImpostazioniService e sincronizza i selettori
     * della modalità visiva e dello stato delle notifiche.
     *
     * @post I controlli riflettono fedelmente la configurazione corrente dell'applicazione.
     */
    @FXML
    public void initialize() {
        radioNormale.setUserData(ModalitaVisualizzazione.NORMALE);
        radioHighContrast.setUserData(ModalitaVisualizzazione.HIGH_CONTRAST);
        radioEyeRest.setUserData(ModalitaVisualizzazione.EYE_REST);

        aggiornaControlli();

        gruppoModalita.selectedToggleProperty().addListener((o, vecchio, nuovo) -> {
            if (nuovo != null) {
                cambiaModalita((ModalitaVisualizzazione) nuovo.getUserData());
            }
        });

        campoNotifiche.selectedProperty().addListener((o, vecchio, nuovo) -> attivaNotifiche(nuovo));
    }

    /**
     * @brief Applica immediatamente una nuova modalità di visualizzazione e ne salva la scelta.
     *
     * Invoca GestoreTema#applica(ModalitaVisualizzazione) e persiste l'impostazione
     * sul file delle impostazioni tramite ImpostazioniService; se il salvataggio fallisce
     * la modalità resta attiva nella sessione corrente e l'operatore ne è avvisato.
     *
     * @param[in] modalita Nuova modalità grafica selezionata dall'operatore.
     *
     * @pre modalita != null
     *
     * @post Il tema è applicato alla scena principale e salvato su file delle impostazioni salvo errori di I/O.
     */
    public void cambiaModalita(ModalitaVisualizzazione modalita) {
        if (modalita == gestoreTema.getModalitaCorrente() &&
                modalita == impostazioniService.getImpostazioni().getModalitaVisualizzazione()) {
            return;
        }

        gestoreTema.applica(modalita);

        EsecutoreInBackground.esegui(() -> {
            impostazioniService.aggiornaModalitaVisualizzazione(modalita);
            return null;
        }, risultato -> esito("Impostazioni salvate: modalità " + modalita + " attiva.", false),
                errore -> esito("La modalità " + modalita + " è attiva per questa sessione, ma non è stato possibile "
                        + "memorizzarla. " + GestoreErrori.messaggioPer(errore), true));
    }

    /**
     * @brief Attiva o disattiva l'invio delle notifiche e-mail ai docenti.
     *
     * Aggiorna e persiste la preferenza tramite ImpostazioniService, mostrando l'esito
     * o l'eventuale avviso di mancato salvataggio.
     *
     * @param[in] attive @c true per abilitare l'invio delle notifiche, @c false per disabilitarlo.
     * 
     * @post Lo stato delle notifiche è aggiornato e comunicato all'operatore.
     */
    public void attivaNotifiche(boolean attive) {
        if (attive == impostazioniService.getImpostazioni().isNotificheAttive()) {
            return;
        }

        EsecutoreInBackground.esegui(() -> {
            impostazioniService.aggiornaNotificheAttive(attive);
            return null;
        }, r -> {
            aggiornaStatoNotifiche();
            esito("Impostazioni salvate.", false);
        }, errore -> {
            aggiornaStatoNotifiche();
            esito("La scelta sulle notifiche vale per questa sessione, ma non è stato possibile memorizzarla. "
                    + GestoreErrori.messaggioPer(errore), true);
        });
    }

    /**
     * @brief Avvia il caricamento di un archivio da un file selezionato dall'operatore.
     *
     * Apre un @c FileChooser nativo, chiede conferma con Dialoghi#conferma(String) se
     * l'archivio corrente non è vuoto e invoca @c impostazioniService.importaArchivio(...).
     * L'importazione riguarda soltanto i dati e non altera le impostazioni né il tema corrente.
     *
     * @post Se confermata e valida, i dati dell'archivio sono sostituiti, le impostazioni restano invariate
     *       e viene mostrato l'esito all'operatore.
     */
    @FXML
    public void caricaArchivio() {
        FileChooser selettore = new FileChooser();

        selettore.setTitle("Carica archivio da file");
        selettore.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Archivio Aul-In (*.json)", "*.json"),
                new FileChooser.ExtensionFilter("Tutti i file", "*.*"));
        File file = selettore.showOpenDialog(finestra());

        if (file == null) {
            return;
        }

        if (!impostazioniService.isArchivioVuoto() &&
                !dialoghi.conferma("Il caricamento sostituirà tutti i dati "
                + "presenti (edifici, aule, docenti e prenotazioni) con quelli del file \""
                + file.getName() + "\". Le impostazioni non cambiano. Continuare?")) {
            return;
        }

        EsecutoreInBackground.esegui(() -> {
            impostazioniService.importaArchivio(file.toPath());
            return null;
        }, risultato -> {
            esito("Archivio caricato da \"" + file.getName() + "\".", false);
            dialoghi.informa("Archivio caricato", "L'archivio è stato caricato dal file \"" + file.getName() + "\".");
        }, errore -> {
            esito("Archivio non caricato.", true);
            dialoghi.errore(GestoreErrori.messaggioPer(errore) + "\n\nL'archivio corrente non è stato modificato.");
        });
    }

    /**
     * @brief Crea una copia di backup dell'archivio dati corrente nel percorso scelto dall'operatore.
     *
     * Apre un @c FileChooser nativo per il salvataggio ed esegue @c impostazioniService.esportaBackup(...),
     * esportando i soli dati dell'archivio (senza le impostazioni) e segnalando esito o errori
     * tramite Dialoghi e GestoreErrori.
     *
     * @post Il file di backup viene generato senza alterare l'archivio attivo né le impostazioni,
     *       oppure è segnalato l'errore.
     */
    @FXML
    public void creaBackup() {
        FileChooser selettore = new FileChooser();

        selettore.setTitle("Crea backup dell'archivio");
        selettore.setInitialFileName("aulin-backup-" + LocalDate.now() + ".json");
        selettore.getExtensionFilters().add(new FileChooser.ExtensionFilter("Archivio Aul-In (*.json)", "*.json"));

        File file = selettore.showSaveDialog(finestra());

        if (file == null) {
            return;
        }

        EsecutoreInBackground.esegui(() -> {
            impostazioniService.esportaBackup(file.toPath());
            return null;
        }, risultato -> esito("Backup creato in \"" + file.getAbsolutePath() + "\".", false),
                errore -> {
                    esito("Backup non creato.", true);
                    dialoghi.errore(GestoreErrori.messaggioPer(errore));
                });
    }

    /**
     * @brief Allinea i controlli della pagina alle impostazioni correnti.
     */
    private void aggiornaControlli() {
        Impostazioni impostazioni = impostazioniService.getImpostazioni();
        for (Toggle t : gruppoModalita.getToggles()) {
            if (t.getUserData() == impostazioni.getModalitaVisualizzazione()) {
                gruppoModalita.selectToggle(t);
            }
        }
        campoNotifiche.setSelected(impostazioni.isNotificheAttive());
        aggiornaStatoNotifiche();
    }

    /**
     * @brief Mostra lo stato corrente dell'invio delle notifiche.
     */
    private void aggiornaStatoNotifiche() {
        statoNotifiche.setText(
                impostazioniService.getImpostazioni().isNotificheAttive()
                ? "Stato corrente: attivo (valore predefinito)."
                : "Stato corrente: disattivato.");
    }

    /**
     * @brief Mostra il messaggio di esito sotto le impostazioni.
     *
     * @param testo  testo del messaggio
     * @param errore true se il messaggio segnala un errore
     */
    private void esito(String testo, boolean errore) {
        messaggioEsito.setText(testo);
        messaggioEsito.getStyleClass().removeAll("messaggio-successo", "messaggio-errore");
        messaggioEsito.getStyleClass().add(errore ? "messaggio-errore" : "messaggio-successo");
    }

    /**
     * @return la finestra principale, proprietaria delle finestre di scelta dei file
     */
    private Window finestra() {
        return messaggioEsito.getScene() == null ? null : messaggioEsito.getScene().getWindow();
    }
}