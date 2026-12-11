package it.unisa.diem.softeng.aulin.ui;

import java.io.IOException;
import java.util.concurrent.Callable;

import it.unisa.diem.softeng.aulin.model.Edificio;
import it.unisa.diem.softeng.aulin.model.ValidazioneException;
import it.unisa.diem.softeng.aulin.service.EdificioService;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.stage.Stage;

/**
 * @brief Controller della sezione Edifici e della relativa maschera di inserimento/modifica.
 *
 * Gestisce l'elenco tabellare degli edifici e le operazioni di inserimento, rinomina
 * e cancellazione tramite EdificioService.
 *
 * @invariant edificioService != null && dialoghi != null
 * 
 * @see EdificioService
 * @see Dialoghi
 */
public class EdificiController {
    private final EdificioService edificioService;
    private final Dialoghi dialoghi;
    private boolean sezioneInizializzata;

    // ------------------ Sezione ------------------
    @FXML
    private TableView<Edificio> tabella;
    @FXML
    private TableColumn<Edificio, String> colonnaNome;
    @FXML
    private Button pulsanteModifica;
    @FXML
    private Button pulsanteElimina;

    // ------------------ Maschera ------------------
    @FXML
    private TextField campoNome;
    @FXML
    private Label messaggioErrore;
    @FXML
    private Button pulsanteSalva;
    @FXML
    private Button pulsanteAnnulla;

    /**
     * @brief Costruisce il controller della sezione Edifici.
     *
     * @param[in] edificioService Servizio per la gestione degli edifici.
     * @param[in] dialoghi Gestore delle finestre di dialogo e delle maschere.
     * 
     * @pre edificioService != null && dialoghi != null
     * 
     * @post Il controller è pronto per gestire la vista Edifici e le sue maschere.
     */
    public EdificiController(EdificioService edificioService, Dialoghi dialoghi) {
        this.edificioService = edificioService;
        this.dialoghi = dialoghi;
    }

    /**
     * @brief Inizializza la vista della sezione Edifici alla prima invocazione da parte di @c FXMLLoader.
     *
     * Configura la tabella sulle entità Edificio e carica l'elenco corrente.
     *
     * @post Alla prima chiamata la tabella degli edifici è configurata e popolata.
     */
    @FXML
    public void initialize() {
        if (sezioneInizializzata) {
            return;
        }
        sezioneInizializzata = true;

        colonnaNome.setCellValueFactory(cella -> new SimpleStringProperty(cella.getValue().getNome()));

        pulsanteModifica.disableProperty().bind(tabella.getSelectionModel().selectedItemProperty().isNull());
        pulsanteElimina.disableProperty().bind(tabella.getSelectionModel().selectedItemProperty().isNull());

        tabella.setRowFactory(t -> {
            TableRow<Edificio> riga = new TableRow<>();
            riga.setOnMouseClicked(evento -> {
                if (evento.getClickCount() == 2 && !riga.isEmpty()) {
                    apriMaschera(riga.getItem());
                }
            });
            return riga;
        });

        tabella.setOnKeyPressed(evento -> {
            if (evento.getCode() == KeyCode.DELETE) {
                eliminaSelezionato();
            } else if (evento.getCode() == KeyCode.ENTER) {
                modificaSelezionato();
            }
        });

        aggiornaElenco();
    }

    /**
     * @brief Avvia l'inserimento di un nuovo edificio aprendo la maschera vuota.
     *
     * @post Viene invocato apriMaschera() per registrare un nuovo edificio.
     */
    @FXML
    public void nuovoEdificio() {
        apriMaschera();
    }

    /**
     * @brief Avvia la modifica del nome dell'edificio selezionato in tabella.
     *
     * Delega ad apriMaschera(Edificio) l'apertura della maschera precompilata.
     *
     * @post La maschera di modifica viene aperta per l'edificio selezionato, se presente.
     */
    @FXML
    public void modificaSelezionato() {
        Edificio selezionato = tabella.getSelectionModel().getSelectedItem();
        if (selezionato != null) {
            apriMaschera(selezionato);
        }
    }

    /**
     * @brief Elimina l'edificio selezionato previa conferma esplicita dell'operatore.
     *
     * Invoca @c edificioService.eliminaEdificio(...) tramite EsecutoreInBackground; se esistono aule
     * associate mostra l'elenco dei riferimenti pendenti tramite GestoreErrori.
     *
     * @post Se confermata e priva di aule associate, l'edificio è rimosso e la tabella aggiornata.
     */
    @FXML
    public void eliminaSelezionato() {
        Edificio selezionato = tabella.getSelectionModel().getSelectedItem();
        if (selezionato == null) {
            return;
        }

        String nome = selezionato.getNome();
        if (!dialoghi.conferma("Eliminare l'edificio \"" + nome + "\"?\n"
                + "Saranno eliminate anche tutte le sue aule (purché nessuna abbia prenotazioni).")) {
            return;
        }

        EsecutoreInBackground.esegui(() -> {
            edificioService.eliminaEdificio(nome);
            return null;
        }, risultato -> {
            aggiornaElenco();
            dialoghi.informa("Operazione completata", "L'edificio \"" + nome + "\" è stato eliminato.");
        }, errore -> dialoghi.errore(GestoreErrori.messaggioPer(errore)));
    }

    /**
     * @brief Apre la maschera modale vuota per inserire un nuovo edificio.
     *
     * Collega il salvataggio a @c edificioService.aggiungiEdificio(...) tramite EsecutoreInBackground.
     *
     * @post Alla conferma valida la maschera si chiude e la tabella si aggiorna; in errore resta aperta.
     */
    private void apriMaschera() {
        FXMLLoader loader = new FXMLLoader(EdificiController.class.getResource("fxml/MascheraEdificio.fxml"));
        loader.setController(this);
        Parent contenuto;
        try {
            contenuto = loader.load();
        } catch (IOException e) {
            throw new IllegalStateException("Impossibile caricare la maschera dell'edificio", e);
        }

        Stage finestra = dialoghi.apriMaschera(contenuto, "Nuovo edificio");
        pulsanteAnnulla.setOnAction(evento -> finestra.close());
        pulsanteSalva.setOnAction(evento -> {
            String nome = campoNome.getText();
            completaSalvataggio(finestra, () -> {
                edificioService.aggiungiEdificio(nome);
                return null;
            }, "L'edificio è stato registrato.");
        });
        finestra.show();
    }

    /**
     * @brief Apre la maschera modale precompilata per rinominare un edificio esistente.
     *
     * Collega il salvataggio a @c edificioService.modificaEdificio(...) passando il nome originale
     * di @c edificio.
     *
     * @param[in] edificio Edificio da modificare.
     * 
     * @pre edificio != null
     * 
     * @post Alla conferma valida l'edificio è aggiornato (riflettendosi su tutte le sue aule) e la maschera si chiude.
     */
    private void apriMaschera(Edificio edificio) {
        FXMLLoader loader = new FXMLLoader(EdificiController.class.getResource("fxml/MascheraEdificio.fxml"));
        loader.setController(this);
        Parent contenuto;
        try {
            contenuto = loader.load();
        } catch (IOException e) {
            throw new IllegalStateException("Impossibile caricare la maschera dell'edificio", e);
        }

        String nomeOriginale = edificio.getNome();
        campoNome.setText(nomeOriginale);

        Stage finestra = dialoghi.apriMaschera(contenuto, "Modifica edificio");
        pulsanteAnnulla.setOnAction(evento -> finestra.close());
        pulsanteSalva.setOnAction(evento -> {
            String nuovoNome = campoNome.getText();
            completaSalvataggio(finestra, () -> {
                edificioService.modificaEdificio(nomeOriginale, nuovoNome);
                return null;
            }, "Il nome dell'edificio è stato aggiornato per tutte le sue aule.");
        });
        finestra.show();
    }

    /**
     * @brief Esegue in background l'operazione di salvataggio della maschera e aggiorna l'interfaccia.
     *
     * Azzera eventuali segnalazioni di errore precedenti; se il salvataggio riesce chiude la finestra,
     * aggiorna l'elenco e mostra il messaggio di conferma, altrimenti riabilita il pulsante e mostra l'errore.
     *
     * @param[in] finestra Finestra modale della maschera.
     * @param[in] operazione Operazione del servizio da eseguire in background.
     * @param[in] messaggioEsito Messaggio informativo da mostrare in caso di successo.
     */
    private void completaSalvataggio(Stage finestra, Callable<Void> operazione, String messaggioEsito) {
        campoNome.getStyleClass().removeAll("campo-errato");
        messaggioErrore.setText("");
        pulsanteSalva.setDisable(true);

        EsecutoreInBackground.esegui(operazione,
                risultato -> {
                    finestra.close();
                    aggiornaElenco();
                    dialoghi.informa("Operazione completata", messaggioEsito);
                },
                errore -> {
                    pulsanteSalva.setDisable(false);
                    if (errore instanceof ValidazioneException) {
                        campoNome.getStyleClass().add("campo-errato");
                        campoNome.requestFocus();
                        messaggioErrore.setText(GestoreErrori.messaggioPer(errore));
                    } else {
                        dialoghi.errore(GestoreErrori.messaggioPer(errore));
                    }
                });
    }

    /**
     * @brief Aggiorna la tabella mostrando gli edifici registrati nell'archivio.
     */
    private void aggiornaElenco() {
        tabella.setItems(FXCollections.observableArrayList(edificioService.getTuttiEdifici()));
        // Gli oggetti modificati restano la stessa istanza: senza refresh le celle mostrerebbero i valori precedenti
        tabella.refresh();
    }
}