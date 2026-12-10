package it.unisa.diem.softeng.aulin.ui;

import it.unisa.diem.softeng.aulin.model.Docente;
import it.unisa.diem.softeng.aulin.model.ValidazioneException;
import it.unisa.diem.softeng.aulin.service.DocenteService;
import it.unisa.diem.softeng.aulin.service.RicercaService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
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
 * @brief Controller della sezione Docenti e della relativa maschera di inserimento/modifica.
 *
 * Gestisce l'elenco tabellare ordinato per cognome e nome, la ricerca per cognome o mail
 * e le operazioni di inserimento, modifica e cancellazione dei docenti.
 *
 * @invariant docenteService != null && ricercaService != null && dialoghi != null
 * 
 * @see DocenteService
 * @see RicercaService
 * @see Dialoghi
 */
public class DocentiController {
    private final DocenteService docenteService;
    private final RicercaService ricercaService;
    private final Dialoghi dialoghi;
    private boolean sezioneInizializzata;
    
    //------------------------------------------------------------------ sezione
    @FXML
    private TextField cercaTesto;
    @FXML
    private TableView<Docente> tabella;
    @FXML
    private TableColumn<Docente, String> colonnaCognome;
    @FXML
    private TableColumn<Docente, String> colonnaNome;
    @FXML
    private TableColumn<Docente, String> colonnaEmail;
    @FXML
    private Label segnapostoTabella;
    @FXML
    private Button pulsanteModifica;
    @FXML
    private Button pulsanteElimina;
    
     // --------------------------------------------------------------- maschera
    @FXML
    private TextField campoEmail;
    @FXML
    private TextField campoNome;
    @FXML
    private TextField campoCognome;
    @FXML
    private Label messaggioErrore;
    @FXML
    private Button pulsanteSalva;
    @FXML
    private Button pulsanteAnnulla;

    /**
     * @brief Costruisce il controller della sezione Docenti.
     *
     * @param[in] docenteService Servizio per la gestione dei docenti.
     * @param[in] ricercaService Servizio per la ricerca nell'anagrafica docenti.
     * @param[in] dialoghi Gestore delle finestre di dialogo e delle maschere.
     * 
     * @pre docenteService != null && ricercaService != null && dialoghi != null
     * 
     * @post Il controller è pronto per gestire la vista Docenti e le sue maschere.
     */
    public DocentiController(DocenteService docenteService,
                             RicercaService ricercaService,
                             Dialoghi dialoghi) {
        this.docenteService = docenteService;
        this.ricercaService = ricercaService;
        this.dialoghi = dialoghi;
    }

    /**
     * @brief Inizializza la vista della sezione Docenti alla prima invocazione da parte di @c FXMLLoader.
     *
     * Configura le colonne della tabella sulle entità Docente e carica l'elenco ordinato.
     *
     * @post Alla prima chiamata la tabella dei docenti è configurata e popolata.
     */
    @FXML
    public void initialize() {
        if(sezioneInizializzata){
            return;
        }
        sezioneInizializzata = true;
        colonnaCognome.setCellValueFactory (c -> new SimpleStringProperty(c.getValue().getCognome()));
        colonnaNome.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNome()));
        colonnaEmail.setCellValueFactory(c -> new SimpleStringProperty (c.getValue().getMail()));
        pulsanteModifica.disableProperty().bind(tabella.getSelectionModel().selectedItemProperty().isNull());
        pulsanteElimina.disableProperty().bind(tabella.getSelectionModel().selectedItemProperty().isNull());
        tabella.setRowFactory(t -> {
            TableRow<Docente> riga = new TableRow<>();
            riga.setOnMouseClicked(e -> {
                if(e.getClickCount() == 2 && !riga.isEmpty()){
                    apriMaschera(riga.getItem());
                }
            });
            return riga;
        });
        
        tabella.setOnKeyPressed (e -> {
            if(e.getCode() == KeyCode.DELETE){
                eliminaSelezionato();    
            } else if (e.getCode() == KeyCode.ENTER){
                modificaSelezionato();
            }
        });
        cerca();   
    }

    /**
     * @brief Filtra l'elenco dei docenti in base al testo di ricerca (cognome o mail).
     *
     * Invoca @c ricercaService.cercaDocenti(...) e aggiorna la tabella, segnalando l'eventuale
     * assenza di corrispondenze.
     *
     * @post La tabella visualizza i soli docenti corrispondenti al criterio di ricerca.
     */
    @FXML
    public void cerca() {
        List<Docente> risultato = ricercaService.cercaDocenti(cercaTesto.getText()); 
        boolean criteri = cercaTesto.getText() != null && !cercaTesto.getText().trim().isEmpty();
        segnapostoTabella.setText(criteri ? "Nessun docente corrisponde alla ricerca." : "Nessun docente registrato.");
        tabella.setItems(FXCollections.observableArrayList(risultato));
         // gli oggetti modificati restano gli stessi: senza refresh le celle mostrerebbero i valori precedenti
        tabella.refresh();
    }
 
    /**
     * @brief Avvia l'inserimento di un nuovo docente aprendo la maschera vuota.
     *
     * @post Viene invocato apriMaschera() per l'inserimento di un nuovo docente.
     */
    @FXML
    public void nuovoDocente() {
        apriMaschera();
    }

    /**
     * @brief Avvia la modifica del docente selezionato in tabella.
     *
     * Delega ad apriMaschera(Docente) l'apertura della maschera precompilata.
     *
     * @post La maschera di modifica viene aperta per il docente selezionato, se presente.
     */
    @FXML
    public void modificaSelezionato() {
        Docente selezionato = tabella.getSelectionModel().getSelectedItem();
        if(selezionato != null){
            apriMaschera(selezionato);
        }
    }

    /**
     * @brief Elimina il docente selezionato previa conferma esplicita dell'operatore.
     *
     * Invoca @c docenteService.eliminaDocente(...) tramite EsecutoreInBackground; in caso di prenotazioni
     * collegate mostra l'errore formattato da GestoreErrori.
     *
     * @post Se confermata e priva di riferimenti pendenti, il docente è rimosso e la tabella aggiornata.
     */
    @FXML
    public void eliminaSelezionato() {
        Docente d = tabella.getSelectionModel().getSelectedItem();
        if (d == null || !dialoghi.conferma("Eliminare il docente " + d.getCognome() + " " + d.getNome()
                + " (" + d.getMail() + ")?")) {
            return;
        }
        String email = d.getMail();
        EsecutoreInBackground.esegui(() -> {
            docenteService.eliminaDocente(email);
            return null;
        }, r -> {
            cerca();
            dialoghi.informa("Operazione completata", "Il docente è stato eliminato.");
        }, errore -> dialoghi.errore(GestoreErrori.messaggioPer(errore)));
    }

    /**
     * @brief Apre la maschera modale vuota per inserire un nuovo docente.
     *
     * Collega il salvataggio a @c docenteService.aggiungiDocente(...) tramite EsecutoreInBackground.
     *
     * @post Alla conferma valida la maschera si chiude e la tabella si aggiorna; in errore resta aperta.
     */
    private void apriMaschera() {
        FXMLLoader loader = new FXMLLoader(DocentiController.class.getResource("fxml/MascheraDocente.fxml"));
        loader.setController(this);
        Parent contenuto;
        try {
            contenuto = loader.load();
        } catch (IOException e) {
            throw new IllegalStateException("Impossibile caricare la maschera del docente", e);
        }
        Stage finestra = dialoghi.apriMaschera(contenuto, "Nuovo docente");
        pulsanteAnnulla.setOnAction(e -> finestra.close());
        pulsanteSalva.setOnAction(e -> {
            pulisciErrori();
            String email = campoEmail.getText();
            String nome = campoNome.getText();
            String cognome = campoCognome.getText();
            esegui(finestra, () -> {
                docenteService.aggiungiDocente(email, nome, cognome);
                return null;
            }, "Il docente è stato registrato.");
        });
        finestra.show();
    }

    /**
     * @brief Apre la maschera modale precompilata per modificare un docente esistente.
     *
     * Collega il salvataggio a @c docenteService.modificaDocente(...) passando l'e-mail originale
     * di @c d.
     *
     * @param[in] d Docente da modificare.
     * @pre d != null
     * @post Alla conferma valida il docente è aggiornato e la maschera si chiude; in errore resta aperta.
     */
    private void apriMaschera(Docente d) {
        FXMLLoader loader = new FXMLLoader(DocentiController.class.getResource("fxml/MascheraDocente.fxml"));
        loader.setController(this);
        Parent contenuto;
        try {
            contenuto = loader.load();
        } catch (IOException e) {
            throw new IllegalStateException("Impossibile caricare la maschera del docente", e);
        }
        campoEmail.setText(d.getMail());
        campoNome.setText(d.getNome());
        campoCognome.setText(d.getCognome());
        String emailOriginale = d.getMail();
        Stage finestra = dialoghi.apriMaschera(contenuto, "Modifica docente");
        pulsanteAnnulla.setOnAction(e -> finestra.close());
        pulsanteSalva.setOnAction(e -> {
            pulisciErrori();
            String email = campoEmail.getText();
            String nome = campoNome.getText();
            String cognome = campoCognome.getText();
            esegui(finestra, () -> {
                docenteService.modificaDocente(emailOriginale, email, nome, cognome);
                return null;
            }, "I dati del docente sono stati aggiornati.");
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
     * @return i controlli della maschera, indicizzati per nome del campo
     */
    private Map<String, Node> campiMaschera() {
        Map<String, Node> campi = new HashMap<>();
        campi.put("email", campoEmail);
        campi.put("nome", campoNome);
        campi.put("cognome", campoCognome);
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
}

