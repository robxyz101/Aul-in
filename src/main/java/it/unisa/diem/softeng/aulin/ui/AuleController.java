package it.unisa.diem.softeng.aulin.ui;

import it.unisa.diem.softeng.aulin.model.Aula;
import it.unisa.diem.softeng.aulin.model.Edificio;
import it.unisa.diem.softeng.aulin.model.ValidazioneException;
import it.unisa.diem.softeng.aulin.service.AulaService;
import it.unisa.diem.softeng.aulin.service.EdificioService;
import it.unisa.diem.softeng.aulin.service.RicercaService;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.stage.Stage;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;

/**
 * @brief Controller della sezione Aule e della relativa maschera di inserimento/modifica.
 *
 * Gestisce la visualizzazione tabellare, la ricerca per nome, codice o capienza minima,
 * e le operazioni CRUD sulle aule, verificando la presenza di almeno un edificio
 * registrato prima dell'inserimento.
 *
 * @invariant aulaService != null && edificioService != null && ricercaService != null && dialoghi != null
 *
 * @see AulaService
 * @see EdificioService
 * @see RicercaService
 * @see Dialoghi
 */
public class AuleController {

    /** @brief Servizio per inserimento, modifica, cancellazione ed elenco delle aule. */
    private final AulaService aulaService;

    /** @brief Servizio utilizzato per caricare l'elenco degli edifici registrati nella maschera. */
    private final EdificioService edificioService;

    /** @brief Servizio per la ricerca delle aule per nome, codice e capienza minima. */
    private final RicercaService ricercaService;

    /** @brief Gestore delle finestre di dialogo e delle maschere modali. */
    private final Dialoghi dialoghi;
    private boolean sezioneInizializzata;

    // ------------------ Sezione ------------------
    @FXML
    private TextField cercaTesto;
    @FXML
    private TextField cercaCapienza;
    @FXML
    private TableView<Aula> tabella;
    @FXML
    private TableColumn<Aula, String> colonnaCodice;
    @FXML
    private TableColumn<Aula, String> colonnaNome;
    @FXML
    private TableColumn<Aula, String> colonnaEdificio;
    @FXML
    private TableColumn<Aula, String> colonnaPiano;
    @FXML
    private TableColumn<Aula, Integer> colonnaCapienza;
    @FXML
    private Label segnapostoTabella;
    @FXML
    private Button pulsanteNuova;
    @FXML
    private Button pulsanteModifica;
    @FXML
    private Button pulsanteElimina;
    @FXML
    private Label avvisoEdifici;

    // ------------------ Maschera ------------------
    @FXML
    private TextField campoCodice;
    @FXML
    private TextField campoNome;
    @FXML
    private ComboBox<Edificio> campoEdificio;
    @FXML
    private TextField campoPiano;
    @FXML
    private TextField campoCapienza;
    @FXML
    private Label messaggioErrore;
    @FXML
    private Button pulsanteSalva;
    @FXML
    private Button pulsanteAnnulla;

    /**
     * @brief Costruisce il controller della sezione Aule.
     *
     * @param[in] aulaService Servizio per la gestione delle aule.
     * @param[in] edificioService Servizio per il recupero degli edifici registrati.
     * @param[in] ricercaService Servizio per la ricerca filtrata delle aule.
     * @param[in] dialoghi Gestore delle finestre di dialogo e delle maschere.
     *
     * @pre Tutti i parametri sono diversi da @c null.
     *
     * @post Il controller è pronto per gestire la vista Aule e le sue maschere.
     */
    public AuleController(AulaService aulaService,
                          EdificioService edificioService,
                          RicercaService ricercaService,
                          Dialoghi dialoghi) {
        this.aulaService = aulaService;
        this.edificioService = edificioService;
        this.ricercaService = ricercaService;
        this.dialoghi = dialoghi;
    }

    /**
     * @brief Inizializza la vista della sezione Aule alla prima invocazione da parte di @c FXMLLoader.
     *
     * Configura le colonne della tabella sulle entità Aula e carica l'elenco corrente.
     *
     * @post Alla prima chiamata la tabella delle aule è configurata e popolata.
     */
    @FXML
    public void initialize() {
        if (sezioneInizializzata) {
            return;
        }
        sezioneInizializzata = true;
        colonnaCodice.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCodice()));
        colonnaNome.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNome()));
        colonnaEdificio.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getEdificio().getNome()));
        colonnaPiano.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPiano()));
        colonnaCapienza.setCellValueFactory(c -> new SimpleObjectProperty<>(c.getValue().getCapienza()));

        pulsanteModifica.disableProperty().bind(tabella.getSelectionModel().selectedItemProperty().isNull());
        pulsanteElimina.disableProperty().bind(tabella.getSelectionModel().selectedItemProperty().isNull());
        boolean edificiPresenti = !edificioService.getTuttiEdifici().isEmpty();
        pulsanteNuova.setDisable(!edificiPresenti);
        avvisoEdifici.setVisible(!edificiPresenti);
        avvisoEdifici.setManaged(!edificiPresenti);

        tabella.setRowFactory(t -> {
            TableRow<Aula> riga = new TableRow<>();
            riga.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !riga.isEmpty()) {
                    apriMaschera(riga.getItem());
                }
            });
            return riga;
        });
        tabella.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.DELETE) {
                eliminaSelezionata();
            } else if (e.getCode() == KeyCode.ENTER) {
                modificaSelezionata();
            }
        });
        cerca();
    }

    /**
     * @brief Filtra l'elenco delle aule secondo i criteri di ricerca inseriti.
     *
     * Interroga RicercaService per testo (nome o codice) e capienza minima;
     * segnala eventuali valori non validi o l'assenza di risultati.
     *
     * @post La tabella visualizza le sole aule corrispondenti ai criteri indicati.
     */
    @FXML
    public void cerca() {
        String testoCapienza = cercaCapienza.getText() == null ? "" : cercaCapienza.getText().trim();
        Integer capienza = null;
        if (!testoCapienza.isEmpty()) {
            try {
                capienza = Integer.valueOf(testoCapienza);
            } catch (NumberFormatException e) {
                dialoghi.errore("La capienza minima deve essere un numero intero.");
                return;
            }
        }
        List<Aula> risultato = ricercaService.cercaAule(cercaTesto.getText(), capienza);
        boolean criteri = !testoCapienza.isEmpty() || !vuoto(cercaTesto.getText());
        segnapostoTabella.setText(criteri ? "Nessuna aula corrisponde ai criteri di ricerca." : "Nessuna aula registrata.");
        tabella.setItems(FXCollections.observableArrayList(risultato));
        // gli oggetti modificati restano gli stessi: senza refresh le celle mostrerebbero i valori precedenti
        tabella.refresh();
    }

    /**
     * @brief Avvia l'inserimento di una nuova aula.
     *
     * Verifica tramite EdificioService che esista almeno un edificio registrato;
     * in caso affermativo apre la maschera vuota con apriMaschera().
     *
     * @post La maschera di inserimento è aperta, oppure viene mostrato l'avviso di edifici mancanti.
     */
    @FXML
    public void nuovaAula() {
        apriMaschera();
    }

    /**
     * @brief Avvia la modifica dell'aula correntemente selezionata in tabella.
     *
     * Delega ad apriMaschera(Aula) l'apertura della maschera precompilata.
     *
     * @post La maschera di modifica viene aperta per l'aula selezionata, se presente.
     */
    @FXML
    public void modificaSelezionata() {
        Aula selezionata = tabella.getSelectionModel().getSelectedItem();
        if (selezionata != null) {
            apriMaschera(selezionata);
        }
    }

    /**
     * @brief Elimina l'aula selezionata previa conferma esplicita dell'operatore.
     *
     * Invoca @c aulaService.eliminaAula(...) tramite EsecutoreInBackground; in caso di prenotazioni
     * collegate mostra l'elenco dei riferimenti pendenti tramite GestoreErrori.
     *
     * @post Se confermata e priva di prenotazioni collegate, l'aula è rimossa e la tabella aggiornata.
     */
    @FXML
    public void eliminaSelezionata() {
        Aula a = tabella.getSelectionModel().getSelectedItem();
        if (a == null || !dialoghi.conferma("Eliminare l'aula " + a.getCodice() + " – " + a.getNome() + "?")) {
            return;
        }
        String codice = a.getCodice();
        EsecutoreInBackground.esegui(() -> {
            aulaService.eliminaAula(codice);
            return null;
        }, r -> {
            cerca();
            dialoghi.informa("Operazione completata", "L'aula " + codice + " è stata eliminata.");
        }, errore -> dialoghi.errore(GestoreErrori.messaggioPer(errore)));
    }

    /**
     * @brief Apre la maschera modale vuota per inserire una nuova aula.
     *
     * Popola il selettore degli edifici da EdificioService e collega il salvataggio
     * a @c aulaService.aggiungiAula(...) tramite EsecutoreInBackground.
     *
     * @post Alla conferma valida la maschera si chiude e la tabella si aggiorna; in errore resta aperta.
     */
    private void apriMaschera() {
        FXMLLoader loader = new FXMLLoader(AuleController.class.getResource("fxml/MascheraAula.fxml"));
        loader.setController(this);
        Parent contenuto;
        try {
            contenuto = loader.load();
        } catch (IOException e) {
            throw new IllegalStateException("Impossibile caricare la maschera dell'aula", e);
        }
        campoEdificio.setItems(FXCollections.observableArrayList(edificioService.getTuttiEdifici()));
        Stage finestra = dialoghi.apriMaschera(contenuto, "Nuova aula");
        pulsanteAnnulla.setOnAction(e -> finestra.close());
        pulsanteSalva.setOnAction(e -> {
            pulisciErrori();
            int capienza;
            try {
                capienza = leggiCapienza();
            } catch (ValidazioneException ex) {
                mostraErroreMaschera(ex);
                return;
            }
            String codice = campoCodice.getText();
            String nome = campoNome.getText();
            Edificio edificio = campoEdificio.getValue();
            String piano = campoPiano.getText();
            esegui(finestra, () -> {
                aulaService.aggiungiAula(codice, nome, edificio, piano, capienza);
                return null;
            }, "L'aula è stata registrata.");
        });
        finestra.show();
    }

    /**
     * @brief Apre la maschera modale precompilata per modificare un'aula esistente.
     *
     * Collega il salvataggio a @c aulaService.modificaAula(...) passando il codice originale
     * di @c a senza mantenere stato di modifica nel controller.
     *
     * @param[in] a Aula da modificare.
     * @pre a != null
     * @post Alla conferma valida l'aula è aggiornata e la maschera si chiude; in errore resta aperta.
     */
    private void apriMaschera(Aula a) {
        FXMLLoader loader = new FXMLLoader(AuleController.class.getResource("fxml/MascheraAula.fxml"));
        loader.setController(this);
        Parent contenuto;
        try {
            contenuto = loader.load();
        } catch (IOException e) {
            throw new IllegalStateException("Impossibile caricare la maschera dell'aula", e);
        }
        campoEdificio.setItems(FXCollections.observableArrayList(edificioService.getTuttiEdifici()));
        campoCodice.setText(a.getCodice());
        campoNome.setText(a.getNome());
        campoEdificio.setValue(a.getEdificio());
        campoPiano.setText(a.getPiano());
        campoCapienza.setText(String.valueOf(a.getCapienza()));
        String codiceOriginale = a.getCodice();
        Stage finestra = dialoghi.apriMaschera(contenuto, "Modifica aula " + codiceOriginale);
        pulsanteAnnulla.setOnAction(e -> finestra.close());
        pulsanteSalva.setOnAction(e -> {
            pulisciErrori();
            int capienza;
            try {
                capienza = leggiCapienza();
            } catch (ValidazioneException ex) {
                mostraErroreMaschera(ex);
                return;
            }
            String codice = campoCodice.getText();
            String nome = campoNome.getText();
            Edificio edificio = campoEdificio.getValue();
            String piano = campoPiano.getText();
            esegui(finestra, () -> {
                aulaService.modificaAula(codiceOriginale, codice, nome, edificio, piano, capienza);
                return null;
            }, "I dati dell'aula sono stati aggiornati.");
        });
        finestra.show();
    }

    /**
     * @brief Esegue in background il salvataggio della maschera: se riesce chiude la finestra, aggiorna l'elenco e mostra l'esito; in caso di errore la finestra resta aperta.
     *
     * @param finestra   finestra della maschera
     * @param operazione operazione del servizio
     * @param esito      messaggio di esito
     */
    private void esegui(Stage finestra, Callable<Void> operazione, String esito) {
        Button salva = pulsanteSalva;
        salva.setDisable(true);
        EsecutoreInBackground.esegui(operazione,
                r -> {
                    finestra.close();
                    cerca();
                    dialoghi.informa("Operazione completata", esito);
                },
                errore -> {
                    salva.setDisable(false);
                    mostraErroreMaschera(errore);
                });
    }

    /**
     * @return la capienza digitata
     * @throws ValidazioneException se il testo non è un numero intero
     */
    private int leggiCapienza() {
        String testo = campoCapienza.getText() == null ? "" : campoCapienza.getText().trim();
        try {
            return Integer.parseInt(testo);
        } catch (NumberFormatException e) {
            throw new ValidazioneException("capienza", "La capienza deve essere un numero intero maggiore di zero.");
        }
    }

    /**
     * @return i controlli della maschera, indicizzati per nome del campo
     */
    private Map<String, Node> campiMaschera() {
        Map<String, Node> campi = new HashMap<>();
        campi.put("codice", campoCodice);
        campi.put("nome", campoNome);
        campi.put("edificio", campoEdificio);
        campi.put("piano", campoPiano);
        campi.put("capienza", campoCapienza);
        return campi;
    }

    /**
     * @brief Evidenzia il campo errato e il vincolo violato, oppure mostra l'errore in una finestra di dialogo.
     *
     * @param errore eccezione lanciata dall'operazione
     */
    private void mostraErroreMaschera(Exception errore) {
        if (errore instanceof ValidazioneException) {
            ValidazioneException v = (ValidazioneException) errore;
            Node campo = campiMaschera().get(GestoreErrori.campoErrato(v));
            if (campo != null) {
                campo.getStyleClass().add("campo-errato");
                campo.requestFocus();
            }
            messaggioErrore.setText(GestoreErrori.messaggioPer(v));
        } else {
            messaggioErrore.setText("");
            dialoghi.errore(GestoreErrori.messaggioPer(errore));
        }
    }

    /**
     * @brief Rimuove l'evidenziazione dei campi errati e il messaggio di errore.
     */
    private void pulisciErrori() {
        for (Node campo : campiMaschera().values()) {
            campo.getStyleClass().removeAll("campo-errato");
        }
        messaggioErrore.setText("");
    }

    /**
     * @param testo testo da verificare
     * @return true se il testo è nullo o vuoto
     */
    private static boolean vuoto(String testo) {
        return testo == null || testo.trim().isEmpty();
    }
}