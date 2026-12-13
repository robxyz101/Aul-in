package it.unisa.diem.softeng.aulin.ui;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * @brief Classe principale JavaFX responsabile dell'avvio e della composizione della GUI.
 *
 * Riceve i servizi applicativi da @c Main tramite i metodi statici di avvio,
 * inizializza @ref GestoreTema con la modalità salvata e @ref Dialoghi,
 * configura la controller factory e apre la finestra principale. In caso di archivio
 * illeggibile all'avvio mostra unicamente la finestra di errore.
 *
 * @see Servizi
 *
 * @see FinestraPrincipaleController
 * @see GestoreTema
 * @see Dialoghi
 */
public class AulinApp extends Application {
    private static Servizi servizi;
    private static String erroreAvvio;
    private GestoreTema gestoreTema;
    private Dialoghi dialoghi;

    private static final int LUNGHEZZA_MESSAGGIO_BREVE = 200;
    /**
     * @brief Avvia l'interfaccia grafica JavaFX in modalità normale con i servizi forniti.
     *
     * Memorizza il contenitore @c servizi nell'attributo statico, azzera @c erroreAvvio
     * e invoca @c Application.launch().
     *
     * @param[in] servizi Contenitore dei servizi applicativi già inizializzati da @c Main.
     *
     * @pre servizi != null
     *
     * @post Il runtime JavaFX è avviato e @ref start(Stage) apre la finestra principale.
     */
    public static void avvia(Servizi servizi) {
        AulinApp.servizi = servizi;
        Application.launch(AulinApp.class);
    }

    /**
     * @brief Avvia JavaFX nella sola modalità di segnalazione errore critico all'avvio.
     *
     * Utilizzato da @c Main quando @c ArchivioFile.carica() lancia @c ArchivioException:
     * mostra il messaggio di errore in una finestra di dialogo JavaFX e termina
     * senza scrivere sul file di archivio.
     *
     * @param[in] messaggio Descrizione dell'errore di caricamento da mostrare all'operatore.
     *
     * @pre messaggio != null && !messaggio.trim().isEmpty()
     *
     * @post Il runtime JavaFX è avviato per visualizzare l'errore e terminare alla chiusura.
     */
    public static void avviaConErrore(String messaggio) {
        AulinApp.erroreAvvio = messaggio;
        Application.launch(AulinApp.class);
    }

    /**
     * @brief Punto di ingresso del ciclo di vita JavaFX per la costruzione dello stage primario.
     *
     * Se @c erroreAvvio è valorizzato mostra il dialogo di errore e chiude l'applicazione;
     * altrimenti crea la scena principale, legge la modalità di visualizzazione salvata,
     * istanzia @ref GestoreTema e @ref Dialoghi, carica la vista principale tramite
     * @c FXMLLoader con controller factory @ref creaController(Class) e mostra lo stage.
     *
     * @param[in] stage Finestra principale fornita dal runtime JavaFX.
     *
     * @pre stage != null
     * @pre È stato invocato @ref avvia(Servizi) oppure @ref avviaConErrore(String).
     *
     * @post La finestra principale è visibile con il tema applicato, oppure viene mostrato l'errore di avvio.
     */
    @Override
    public void start(Stage stage) {
        for (int lato : new int[] {16, 32, 48, 64, 128, 256}) {
            stage.getIcons().add(new Image(
                    AulinApp.class.getResource("icone/aulin-" + lato + ".png").toExternalForm()));
        }

        if (erroreAvvio != null) {
            Alert alert = new Alert(Alert.AlertType.ERROR, "", new ButtonType("Chiudi", ButtonBar.ButtonData.CANCEL_CLOSE));
            ((Stage) alert.getDialogPane().getScene().getWindow()).getIcons().setAll(stage.getIcons());
            alert.setResizable(false);
            alert.setTitle("Aul-In – Errore dell'archivio");
            alert.setHeaderText("Impossibile aprire l'archivio di Aul-In");
            String testo = erroreAvvio + "\n\nIl file non è stato modificato. L'applicazione verrà chiusa.";

            if (testo.length() > LUNGHEZZA_MESSAGGIO_BREVE) {
                TextArea area = new TextArea(testo);
                area.setEditable(false);
                area.setWrapText(true);
                area.setPrefColumnCount(50);
                area.setPrefRowCount(8);
                alert.getDialogPane().setContent(area);
            } else {
                Label etichetta = new Label(testo);
                etichetta.setWrapText(true);
                etichetta.setMaxWidth(520);
                alert.getDialogPane().setContent(etichetta);
            }

            alert.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
            alert.showAndWait();
            Platform.exit();
            return;
        }

        Scene scena = new Scene(new StackPane(), 1180, 720);
        gestoreTema = new GestoreTema(scena, servizi.getImpostazioniService().getImpostazioni().getModalitaVisualizzazione());
        dialoghi = new Dialoghi(gestoreTema, stage);

        FXMLLoader loader = new FXMLLoader(AulinApp.class.getResource("fxml/FinestraPrincipale.fxml"));
        loader.setControllerFactory(this::creaController);
        Parent radice;

        try {
            radice = loader.load();
        } catch (IOException e) {
            throw new IllegalStateException("Impossibile caricare la finestra principale", e);
        }

        scena.setRoot(radice);

        stage.setTitle("Aul-In – Prenotazioni");
        stage.setMinWidth(980);
        stage.setMinHeight(620);
        stage.setScene(scena);
        stage.setMaximized(true);
        stage.show();
    }

    /**
     * @brief Fabbrica dei controller invocata da @c FXMLLoader per l'iniezione delle dipendenze.
     *
     * Istanzia il controller richiesto fornendogli tramite costruttore i soli servizi
     * e componenti di supporto (@ref Dialoghi, @ref GestoreTema) di cui dipende.
     *
     * @param[in] tipo Classe del controller richiesta dal file FXML.
     *
     * @return Istanza configurata del controller richiesto.
     *
     * @pre tipo != null
     *
     * @post Il controller restituito dispone di tutte le dipendenze necessarie.
     *
     * @throws IllegalArgumentException Se la classe @c tipo non è riconosciuta dalla fabbrica.
     */
    private Object creaController(Class<?> tipo) {
        if (tipo == FinestraPrincipaleController.class) {
            return new FinestraPrincipaleController(this::creaController);
        }

        if (tipo == ConfigurazioneInizialeController.class) {
            return new ConfigurazioneInizialeController(servizi.getImpostazioniService());
        }

        if (tipo == PrenotazioniController.class) {
            return new PrenotazioniController(  servizi.getRicercaService(),
                                                servizi.getPrenotazioneService(),
                                                dialoghi);
        }

        if (tipo == AuleController.class) {
            return new AuleController(  servizi.getAulaService(),
                                        servizi.getEdificioService(),
                                        servizi.getRicercaService(),
                                        dialoghi);
        }

        if (tipo == DocentiController.class) {
            return new DocentiController(   servizi.getDocenteService(),
                                            servizi.getRicercaService(),
                                            dialoghi);
        }

        if (tipo == EdificiController.class) {
            return new EdificiController(servizi.getEdificioService(),
                                            dialoghi);
        }

        if (tipo == DashboardController.class) {
            return new DashboardController(servizi.getRicercaService(),
                                            dialoghi);
        }

        if (tipo == ImpostazioniController.class) {
            return new ImpostazioniController(servizi.getImpostazioniService(),
                                                gestoreTema,
                                                dialoghi);
        }

        throw new IllegalArgumentException("Controller non previsto: " + tipo.getName());
    }
}