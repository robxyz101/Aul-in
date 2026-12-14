package it.unisa.diem.softeng.aulin.ui;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Pane;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.util.Callback;

import java.io.IOException;
import java.util.Arrays;
import javafx.scene.control.TableView;

/**
 * @brief Controller della finestra principale e della navigazione tra le sezioni.
 *
 * Gestisce il menu laterale per passare tra Prenotazioni, Aule, Docenti, Edifici,
 * Dashboard e Impostazioni, carica le viste FXML nell'area centrale mediante
 * la controller factory e coordina l'aggiornamento del banner di configurazione iniziale.
 *
 * @invariant fabbricaController != null
 * 
 * @see AulinApp
 * @see ConfigurazioneInizialeController
 */
public class FinestraPrincipaleController {
    private final Callback<Class<?>, Object> fabbricaController;
    private ConfigurazioneInizialeController bannerController;

    @FXML
    private BorderPane root;
    @FXML
    private Pane contenuto;
    @FXML
    private Pane areaBanner;
    @FXML
    private Label titoloSezione;
    @FXML
    private Button menuDashboard;
    @FXML
    private Button menuPrenotazioni;
    @FXML
    private Button menuEdifici;
    @FXML
    private Button menuAule;
    @FXML
    private Button menuDocenti;
    @FXML
    private Button menuImpostazioni;

    /**
     * @brief Costruisce il controller della finestra principale.
     *
     * @param[in] fabbricaController Callback di creazione dei controller configurata da AulinApp.
     * 
     * @pre fabbricaController != null
     * 
     * @post Il controller è pronto a caricare le viste delle sezioni e il banner iniziale.
     */
    public FinestraPrincipaleController(Callback<Class<?>, Object> fabbricaController) {
        this.fabbricaController = fabbricaController;
    }

    /**
     * @brief Inizializza la finestra principale al caricamento del relativo file FXML.
     *
     * Carica il banner di configurazione iniziale, ne collega l'azione verso le impostazioni,
     * aggiorna lo stato del banner e mostra all'avvio la sezione Prenotazioni.
     *
     * @post Il banner riflette le anagrafiche mancanti e l'area centrale visualizza Prenotazioni.
     */
    @FXML
    public void initialize() {
        caricaBanner("fxml/ConfigurazioneIniziale.fxml");
        mostraPrenotazioni();
    }

    /**
     * @brief Carica e visualizza la sezione di gestione delle prenotazioni.
     *
     * @post L'area centrale mostra la vista Prenotazioni e lo stato del banner è aggiornato.
     */
    @FXML
    public void mostraPrenotazioni() {
        caricaVista("fxml/Prenotazioni.fxml");
        evidenzia(menuPrenotazioni, "Prenotazioni");
    }

    /**
     * @brief Carica e visualizza la sezione di gestione dell'anagrafica aule.
     *
     * @post L'area centrale mostra la vista Aule e lo stato del banner è aggiornato.
     */
    @FXML
    public void mostraAule() {
        caricaVista("fxml/Aule.fxml");
        evidenzia(menuAule, "Aule");
    }

    /**
     * @brief Carica e visualizza la sezione di gestione dell'anagrafica docenti.
     *
     * @post L'area centrale mostra la vista Docenti e lo stato del banner è aggiornato.
     */
    @FXML
    public void mostraDocenti() {
        caricaVista("fxml/Docenti.fxml");
        evidenzia(menuDocenti, "Docenti");
    }

    /**
     * @brief Carica e visualizza la sezione di gestione dell'anagrafica edifici.
     *
     * @post L'area centrale mostra la vista Edifici e lo stato del banner è aggiornato.
     */
    @FXML
    public void mostraEdifici() {
        caricaVista("fxml/Edifici.fxml");
        evidenzia(menuEdifici, "Edifici");
    }

    /**
     * @brief Carica e visualizza la sezione opzionale della dashboard di controllo.
     *
     * @post L'area centrale mostra la vista Dashboard e lo stato del banner è aggiornato.
     */
    @FXML
    public void mostraDashboard() {
        caricaVista("fxml/Dashboard.fxml");
        evidenzia(menuDashboard, "Dashboard");
    }

    /**
     * @brief Carica e visualizza la sezione delle impostazioni applicative.
     *
     * @post L'area centrale mostra la vista Impostazioni e lo stato del banner è aggiornato.
     */
    @FXML
    public void mostraImpostazioni() {
        caricaVista("fxml/Impostazioni.fxml");
        evidenzia(menuImpostazioni, "Impostazioni");
    }

    /**
     * @brief Carica una vista FXML di sezione mediante @c fabbricaController e la inserisce nell'area centrale.
     *
     * Invoca inoltre l'aggiornamento dello stato del banner di configurazione iniziale, se presente.
     *
     * @param[in] fxml Percorso della risorsa FXML della sezione da caricare.
     * 
     * @pre fxml != null && !fxml.trim().isEmpty()
     * 
     * @post La vista caricata sostituisce il contenuto precedente dell'area centrale.
     */
    private void caricaVista(String fxml) {
        FXMLLoader loader = new FXMLLoader(FinestraPrincipaleController.class.getResource(fxml));

        loader.setControllerFactory(fabbricaController);

        try {
            Parent vista = loader.load();
            contenuto.getChildren().setAll(vista);
            
            // dopo ogni inserimento, modifica o cancellazione la sezione ricarica la tabella:
            // a ogni ricarica si aggiorna anche il banner
            Node tabella = vista.lookup(".table-view");
            if (tabella instanceof TableView) {
                ((TableView<?>) tabella).itemsProperty().addListener((o, prima, dopo) -> {
                    if (bannerController != null) {
                        bannerController.aggiornaStato();
                    }
                });
            }
        } catch (IOException e) {
            throw new IllegalStateException("Impossibile caricare la vista " + fxml, e);
        }
        if (bannerController != null) {
            bannerController.aggiornaStato();
        }
    }

    /**
     * @brief Carica la vista FXML del banner di configurazione iniziale nella parte superiore della finestra.
     *
     * Memorizza il relativo ConfigurazioneInizialeController e registra il callback
     * per l'apertura della sezione Impostazioni.
     *
     * @param[in] fxml Percorso della risorsa FXML del banner.
     * 
     * @pre fxml != null && !fxml.trim().isEmpty()
     * 
     * @post @c bannerController è inizializzato e il banner è inserito nell'intestazione della finestra.
     */
    private void caricaBanner(String fxml) {
        FXMLLoader loader = new FXMLLoader(FinestraPrincipaleController.class.getResource(fxml));

        loader.setControllerFactory(fabbricaController);

        try {
            Node banner = loader.load();
            areaBanner.getChildren().setAll(banner);
        } catch (IOException e) {
            throw new IllegalStateException("Impossibile caricare il banner " + fxml, e);
        }

        bannerController = loader.getController();
        bannerController.setApriImpostazioni(this::mostraImpostazioni);
    }

    /**
     * @brief Evidenzia la voce di menu della sezione mostrata e ne aggiorna il titolo.
     *
     * @param voce   voce di menu della sezione
     * @param titolo nome della sezione
     */
    private void evidenzia(Button voce, String titolo) {
        for (Button b : Arrays.asList(menuDashboard, menuPrenotazioni, menuEdifici, menuAule, menuDocenti,
                menuImpostazioni)) {
            b.getStyleClass().remove("voce-menu-attiva");
        }

        voce.getStyleClass().add("voce-menu-attiva");
        titoloSezione.setText(titolo);

        Window finestra = root.getScene() == null ? null : root.getScene().getWindow();
        if (finestra instanceof Stage) {
            ((Stage) finestra).setTitle("Aul-In – " + titolo);
        }
    }
}