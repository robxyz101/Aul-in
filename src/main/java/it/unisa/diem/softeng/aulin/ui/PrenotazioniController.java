package it.unisa.diem.softeng.aulin.ui;

import it.unisa.diem.softeng.aulin.model.Aula;
import it.unisa.diem.softeng.aulin.model.Docente;
import it.unisa.diem.softeng.aulin.model.Prenotazione;
import it.unisa.diem.softeng.aulin.model.TipoAttivita;
import it.unisa.diem.softeng.aulin.model.ValidazioneException;
import it.unisa.diem.softeng.aulin.service.EsitoInvio;
import it.unisa.diem.softeng.aulin.service.PrenotazioneService;
import it.unisa.diem.softeng.aulin.service.RicercaService;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.CheckBoxTableCell;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.StringConverter;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeSet;
import java.util.concurrent.Callable;

/**
 * @brief Controller della sezione Prenotazioni e della relativa maschera di inserimento/modifica.
 *
 * Gestisce l'elenco tabellare ordinato per data e ora, i filtri per aula, docente e
 * intervallo di date, l'inserimento singolo e ricorrente con
 * consultazione delle aule libere, la modifica,
 * la cancellazione con gestione delle serie e il reinvio delle notifiche fallite.
 *
 * @invariant ricercaService != null && prenotazioneService != null && dialoghi != null
 * @see PrenotazioneService
 * @see RicercaService
 * @see Dialoghi
 * @see EsecutoreInBackground
 * @see GestoreErrori
 */
public class PrenotazioniController {

    private static final DateTimeFormatter FORMATO_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FORMATO_ORA = DateTimeFormatter.ofPattern("HH:mm");

    private static final String TUTTI_GLI_EDIFICI = "Tutti";

    /** @brief Prima ora selezionabile nella maschera di prenotazione. */
    private static final int PRIMA_ORA = 8;
    /** @brief Ultima ora selezionabile nella maschera di prenotazione. */
    private static final int ULTIMA_ORA = 20;

    private final RicercaService ricercaService;
    private final PrenotazioneService prenotazioneService;

    private final Dialoghi dialoghi;
    private boolean sezioneInizializzata;

    // ------------------- Sezione -------------------
    @FXML
    private ComboBox<Aula> filtroAula;
    @FXML
    private ComboBox<Docente> filtroDocente;
    @FXML
    private DatePicker filtroDal;
    @FXML
    private DatePicker filtroAl;
    @FXML
    private TableView<Prenotazione> tabella;
    @FXML
    private Label conteggioPrenotazioni;
    @FXML
    private TableColumn<Prenotazione, String> colonnaData;
    @FXML
    private TableColumn<Prenotazione, String> colonnaOrario;
    @FXML
    private TableColumn<Prenotazione, String> colonnaAula;
    @FXML
    private TableColumn<Prenotazione, String> colonnaDocente;
    @FXML
    private TableColumn<Prenotazione, String> colonnaTipo;
    @FXML
    private TableColumn<Prenotazione, String> colonnaDenominazione;
    @FXML
    private TableColumn<Prenotazione, Boolean> colonnaRicorrenza;
    @FXML
    private Label segnapostoTabella;
    @FXML
    private Button pulsanteNuova;
    @FXML
    private Button pulsanteModifica;
    @FXML
    private Button pulsanteCancella;
    @FXML
    private Label avvisoAnagrafiche;

    // ------------------- Maschera di modifica e creazione -------------------
    @FXML
    private ComboBox<Docente> campoDocente;
    @FXML
    private DatePicker campoData;
    @FXML
    private ComboBox<LocalTime> campoInizio;
    @FXML
    private ComboBox<LocalTime> campoFine;
    @FXML
    private ComboBox<Aula> campoAula;
    @FXML
    private ComboBox<TipoAttivita> campoTipo;
    @FXML
    private TextField campoDenominazione;
    @FXML
    private CheckBox campoRicorrenza;
    @FXML
    private DatePicker campoFineRicorrenza;
    @FXML
    private Label messaggioErrore;
    @FXML
    private Button pulsanteSalva;
    @FXML
    private Button pulsanteAnnulla;
    @FXML
    private VBox pannelloAuleLibere;
    @FXML
    private Label titoloAuleLibere;
    @FXML
    private TextField campoCapienzaMinima;
    @FXML
    private ComboBox<String> campoEdificioLibere;
    @FXML
    private TableView<Aula> tabellaAuleLibere;
    @FXML
    private TableColumn<Aula, String> colonnaLibereCodice;
    @FXML
    private TableColumn<Aula, String> colonnaLibereNome;
    @FXML
    private TableColumn<Aula, String> colonnaLibereEdificio;
    @FXML
    private TableColumn<Aula, String> colonnaLiberePiano;
    @FXML
    private TableColumn<Aula, String> colonnaLibereCapienza;
    @FXML
    private Label statoAuleLibere;

    /**
     * @brief Costruisce il controller della sezione Prenotazioni.
     *
     * @param[in] ricercaService Servizio per letture, filtri e ricerca delle aule disponibili.
     * @param[in] prenotazioneService Servizio per operazioni di scrittura e notifiche.
     * @param[in] dialoghi Gestore delle finestre di dialogo e delle maschere.
     *
     * @pre ricercaService != null && prenotazioneService != null && dialoghi != null
     *
     * @post Il controller è pronto per essere associato alla vista FXML della sezione.
     */
    public PrenotazioniController(RicercaService ricercaService, PrenotazioneService prenotazioneService, Dialoghi dialoghi) {
        this.ricercaService = ricercaService;
        this.prenotazioneService = prenotazioneService;
        this.dialoghi = dialoghi;
    }

    /**
     * @brief Inizializza la vista della sezione alla prima invocazione da parte di @c FXMLLoader.
     *
     * Configura le colonne della tabella sulle entità Prenotazione, popola i filtri,
     * carica l'elenco iniziale e disabilita il comando di nuova prenotazione se mancano
     * aule o docenti. Le invocazioni successive dovute al caricamento della maschera
     * non reinizializzano la sezione.
     *
     * @post Alla prima chiamata la tabella e i filtri della sezione sono configurati e popolati.
     */
    @FXML
    public void initialize() {
        if (sezioneInizializzata) {
            return;
        }
        sezioneInizializzata = true;

        //Orario
        colonnaData.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getData().format(FORMATO_DATA)));
        colonnaOrario.setCellValueFactory(c -> new SimpleStringProperty(orario(c.getValue())));

        //Campi aula, docente, tipologia e denominazione
        colonnaAula.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getAula().getNome()
                + " (" + c.getValue().getAula().getEdificio().getNome() + ")"));
        colonnaDocente.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDocente().toString()));
        colonnaTipo.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTipologia().toString()));
        colonnaDenominazione.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDenominazione()));

        //Checkbox per la ricorrenza
        colonnaRicorrenza.setCellValueFactory(c -> new SimpleBooleanProperty(c.getValue().isRicorrente()));
        colonnaRicorrenza.setCellFactory(CheckBoxTableCell.forTableColumn(colonnaRicorrenza));

        List<Aula> aule = ricercaService.cercaAule(null, null);
        List<Docente> docenti = ricercaService.cercaDocenti("");
        
        filtroAula.setItems(FXCollections.observableArrayList(aule));
        
        // accanto al nome dell'aula si mostra l'edificio tra parentesi
        filtroAula.setConverter(new StringConverter<Aula>() {
            @Override
            public String toString(Aula a) {
                return a == null ? "" : a.getNome() + " (" + a.getEdificio().getNome() + ")";
            }

            @Override
            public Aula fromString(String s) {
                return filtroAula.getValue();
            }
        });
        
        filtroDocente.setItems(FXCollections.observableArrayList(docenti));
        filtroDocente.setButtonCell(PrenotazioniController.<Docente>cellaFiltro("Tutti"));

        pulsanteModifica.disableProperty().bind(tabella.getSelectionModel().selectedItemProperty().isNull());
        pulsanteCancella.disableProperty().bind(tabella.getSelectionModel().selectedItemProperty().isNull());

        boolean anagraficheMinime = !aule.isEmpty() && !docenti.isEmpty();
        pulsanteNuova.setDisable(!anagraficheMinime);
        avvisoAnagrafiche.setVisible(!anagraficheMinime);
        avvisoAnagrafiche.setManaged(!anagraficheMinime);

        tabella.setRowFactory(t -> {
            TableRow<Prenotazione> riga = new TableRow<>();
            riga.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !riga.isEmpty()) {
                    apriMaschera(riga.getItem());
                }
            });
            return riga;
        });

        tabella.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.DELETE) {
                cancellaSelezionata();
            } else if (e.getCode() == KeyCode.ENTER) {
                modificaSelezionata();
            }
        });
        applicaFiltri();
    }

    /**
     * @brief Applica i filtri selezionati (aula, docente, intervallo di date) all'elenco prenotazioni.
     *
     * Invoca @c ricercaService.filtraPrenotazioni(...) e aggiorna la tabella; segnala eventuali
     * intervalli di date non validi o l'assenza di risultati.
     *
     * @post La tabella riflette i soli elementi corrispondenti ai filtri, oppure mostra l'errore di validazione.
     */
    @FXML
    public void applicaFiltri() {
        try {
            LocalDate dal = leggiData(filtroDal, "daData");
            LocalDate al = leggiData(filtroAl, "aData");

            Aula aula = filtroAula.getValue();
            Docente docente = filtroDocente.getValue();

            List<Prenotazione> risultato = ricercaService.filtraPrenotazioni(
                    aula == null ? null : aula.getCodice(), docente == null ? null : docente.getMail(), dal, al);
            boolean filtriAttivi = aula != null || docente != null || dal != null || al != null;

            segnapostoTabella.setText(filtriAttivi ? "Nessuna prenotazione corrisponde ai filtri indicati." : "Nessuna prenotazione presente.");
            tabella.setItems(FXCollections.observableArrayList(risultato));
            // gli oggetti modificati restano gli stessi: senza refresh le celle mostrerebbero i valori precedenti
            tabella.refresh();

            // conteggio in basso a destra: "x di X prenotazioni" con i filtri, "X prenotazioni" senza;
            // il totale è richiesto all'archivio solo se i filtri riducono l'elenco
            int totale = filtriAttivi ? ricercaService.filtraPrenotazioni(null, null, null, null).size()
                    : risultato.size();
            String nome = totale == 1 ? " prenotazione" : " prenotazioni";
            conteggioPrenotazioni.setText(risultato.size() == totale
                    ? totale + nome : risultato.size() + " di " + totale + nome);
        } catch (ValidazioneException e) {
            dialoghi.errore(GestoreErrori.messaggioPer(e));
        }
    }

    /**
     * @brief Ripristina tutti i criteri di filtro ai valori vuoti e ricarica l'elenco completo.
     *
     * @post I controlli di filtro sono azzerati e la tabella mostra tutte le prenotazioni ordinate.
     */
    @FXML
    public void azzeraFiltri() {
        filtroAula.setValue(null);
        filtroDocente.setValue(null);
        filtroDal.setValue(null);
        filtroDal.getEditor().clear();
        filtroAl.setValue(null);
        filtroAl.getEditor().clear();
        applicaFiltri();
    }

    /**
     * @brief Avvia l'inserimento di una nuova prenotazione singola o ricorrente.
     *
     * Delega ad apriMaschera() l'apertura della maschera vuota, che verifica prima
     * la presenza di almeno un'aula e un docente.
     *
     * @post La maschera di inserimento viene aperta, oppure viene mostrato l'avviso di anagrafiche mancanti.
     */
    @FXML
    public void nuovaPrenotazione() {
        apriMaschera();
    }

    /**
     * @brief Avvia la modifica della prenotazione correntemente selezionata in tabella.
     *
     * Se una riga è selezionata delega ad apriMaschera(Prenotazione) l'apertura
     * della maschera precompilata con i dati della prenotazione.
     *
     * @post La maschera di modifica viene aperta per la prenotazione selezionata, se presente.
     */
    @FXML
    public void modificaSelezionata() {
        Prenotazione selezionata = tabella.getSelectionModel().getSelectedItem();
        if (selezionata != null) {
            apriMaschera(selezionata);
        }
    }

    /**
     * @brief Avvia la cancellazione della prenotazione selezionata in tabella.
     *
     * Per una prenotazione singola chiede conferma esplicita tramite Dialoghi#conferma(String).
     * Per una prenotazione ricorrente chiede la variante tramite Dialoghi#scegli(String, String...)
     * (singola occorrenza, future o intera serie): la scelta, annullabile, vale come conferma.
     * Esegue l'operazione in background con EsecutoreInBackground e gestisce l'esito tramite
     * mostraEsito(EsitoInvio).
     *
     * @post Se confermata e riuscita, la tabella è aggiornata e l'esito viene comunicato all'operatore.
     */
    @FXML
    public void cancellaSelezionata() {
        Prenotazione p = tabella.getSelectionModel().getSelectedItem();
        if (p == null) {
            return;
        }
        Callable<EsitoInvio> operazione;
        if (p.isRicorrente()) {
            Optional<Integer> scelta = dialoghi.scegli(
                    "La prenotazione appartiene a una serie. Che cosa si vuole cancellare?",
                    "Solo questa occorrenza", "Questa e le successive", "Intera serie");
            if (!scelta.isPresent()) {
                return;
            }
            switch (scelta.get()) {
                case 0:
                    operazione = () -> prenotazioneService.cancellaSingolaOccorrenza(p.getId());
                    break;
                case 1:
                    operazione = () -> prenotazioneService.cancellaOccorrenzeFuture(p.getId());
                    break;
                default:
                    operazione = () -> prenotazioneService.cancellaInteraSerie(p.getIdSerie());
            }
        } else {
            if (!dialoghi.conferma("Cancellare la prenotazione del " + p.getData().format(FORMATO_DATA)
                    + " (" + orario(p) + ", aula " + p.getAula().getCodice() + ", " + p.getDenominazione() + ")?")) {
                return;
            }
            operazione = () -> prenotazioneService.cancellaSingolaOccorrenza(p.getId());
        }
        EsecutoreInBackground.esegui(operazione,
                esito -> {
                    applicaFiltri();
                    mostraEsito(esito);
                },
                errore -> dialoghi.errore(GestoreErrori.messaggioPer(errore)));
    }


    /**
     * @brief Apre la maschera modale vuota per inserire una nuova prenotazione singola o ricorrente.
     *
     * Carica la vista della maschera registrando @c this come controller, la apre tramite
     * Dialoghi#apriMaschera(javafx.scene.Parent, String) e collega il salvataggio
     * alle operazioni di creazione di PrenotazioneService eseguite tramite EsecutoreInBackground.
     *
     * @post Alla conferma valida la maschera si chiude e la tabella si aggiorna; in caso di errore resta aperta.
     */
    private void apriMaschera() {
        if (ricercaService.cercaAule(null, null).isEmpty() || ricercaService.cercaDocenti("").isEmpty()) {
            dialoghi.informa("Anagrafiche mancanti", "Per inserire una prenotazione servono almeno un'aula e "
                    + "un docente: inseriscili dalle sezioni Aule e Docenti.");
            return;
        }

        FXMLLoader loader = new FXMLLoader(PrenotazioniController.class.getResource("fxml/MascheraPrenotazione.fxml"));
        loader.setController(this);
        Parent contenuto;

        try {
            contenuto = loader.load();
        } catch (IOException e) {
            throw new IllegalStateException("Impossibile caricare la maschera di prenotazione", e);
        }
        preparaCampi();
        campoData.setValue(LocalDate.now());
        campoTipo.setValue(TipoAttivita.LEZIONE);

        Stage finestra = dialoghi.apriMaschera(contenuto, "Nuova prenotazione");
        pulsanteAnnulla.setOnAction(e -> finestra.close());
        pulsanteSalva.setOnAction(e -> {
            pulisciErrori();
            LocalDate data;
            LocalDate dataFine;
            try {
                data = leggiData(campoData, "data");
                dataFine = campoRicorrenza.isSelected() ? leggiData(campoFineRicorrenza, "dataFine") : null;
            } catch (ValidazioneException ex) {
                mostraErroreMaschera(ex);
                return;
            }
            String codiceAula = campoAula.getValue() == null ? null : campoAula.getValue().getCodice();
            String emailDocente = campoDocente.getValue() == null ? null : campoDocente.getValue().getMail();
            TipoAttivita tipo = campoTipo.getValue();
            String denominazione = campoDenominazione.getText();
            LocalTime inizio = campoInizio.getValue();
            LocalTime fine = campoFine.getValue();

            Callable<EsitoInvio> operazione = campoRicorrenza.isSelected()
                    ? () -> prenotazioneService.creaPrenotazioneRicorrente(codiceAula, emailDocente, tipo,
                            denominazione, data, dataFine, inizio, fine)
                    : () -> prenotazioneService.creaPrenotazioneSingola(codiceAula, emailDocente, tipo,
                            denominazione, data, inizio, fine);
            esegui(finestra, operazione);
        });
        finestra.show();
    }

    /**
     * @brief Apre la maschera modale precompilata per modificare una prenotazione esistente.
     *
     * Disabilita i controlli di attivazione ricorrenza, chiede tramite Dialoghi#scegli
     * la portata della modifica se @c p appartiene a una serie, ed esegue l'aggiornamento
     * tramite EsecutoreInBackground mantenendo aperta la maschera in caso di errore.
     *
     * @param[in] p Prenotazione selezionata da modificare.
     *
     * @pre p != null
     *
     * @post Alla conferma valida la prenotazione (o le occorrenze future) viene aggiornata e la maschera si chiude.
     */
    private void apriMaschera(Prenotazione p) {
        FXMLLoader loader = new FXMLLoader(PrenotazioniController.class.getResource("fxml/MascheraPrenotazione.fxml"));
        loader.setController(this);
        Parent contenuto;
        try {
            contenuto = loader.load();
        } catch (IOException e) {
            throw new IllegalStateException("Impossibile caricare la maschera di prenotazione", e);
        }

        preparaCampi();
        campoDocente.setValue(p.getDocente());
        campoData.setValue(p.getData());
        campoInizio.setValue(p.getOrarioInizio());
        campoFine.setValue(p.getOrarioFine());
        campoAula.setValue(p.getAula());
        campoTipo.setValue(p.getTipologia());
        campoDenominazione.setText(p.getDenominazione());
        campoRicorrenza.setSelected(p.isRicorrente());
        campoRicorrenza.setText(p.isRicorrente() ? "Fa parte di una serie settimanale" : "Ripeti ogni settimana");

        campoRicorrenza.setDisable(true);
        campoFineRicorrenza.setDisable(true);

        Stage finestra = dialoghi.apriMaschera(contenuto, "Modifica prenotazione");
        pulsanteAnnulla.setOnAction(e -> finestra.close());
        pulsanteSalva.setOnAction(e -> {
            pulisciErrori();
            LocalDate data;
            try {
                data = leggiData(campoData, "data");
            } catch (ValidazioneException ex) {
                mostraErroreMaschera(ex);
                return;
            }
            boolean occorrenzeFuture = false;
            if (p.isRicorrente()) {
                Optional<Integer> scelta = dialoghi.scegli(
                        "La prenotazione appartiene a una serie. A quali occorrenze applicare la modifica?\n"
                        + "Con «Questa e le successive» ogni occorrenza mantiene la propria data.",
                        "Solo questa occorrenza", "Questa e le successive");
                if (!scelta.isPresent()) {
                    return;
                }
                occorrenzeFuture = scelta.get() == 1;
            }

            String codiceAula = campoAula.getValue() == null ? null : campoAula.getValue().getCodice();
            String emailDocente = campoDocente.getValue() == null ? null : campoDocente.getValue().getMail();
            TipoAttivita tipo = campoTipo.getValue();
            String denominazione = campoDenominazione.getText();
            LocalTime inizio = campoInizio.getValue();
            LocalTime fine = campoFine.getValue();

            Callable<EsitoInvio> operazione = occorrenzeFuture
                    ? () -> prenotazioneService.modificaOccorrenzeFuture(p.getId(), codiceAula, emailDocente, tipo,
                            denominazione, inizio, fine)
                    : () -> prenotazioneService.modificaSingolaOccorrenza(p.getId(), codiceAula, emailDocente, tipo,
                            denominazione, data, inizio, fine);
            esegui(finestra, operazione);
        });
        finestra.show();
    }

    /**
     * @brief Abilita o disabilita il selettore della data di termine nella maschera al cambio dell'opzione ricorrenza.
     *
     * Collegato nel file FXML della maschera al controllo "Ripeti ogni settimana".
     *
     * @post La visibilità/abilitazione della data di termine è coerente con lo stato della ricorrenza.
     */
    @FXML
    private void attivaRicorrenza() {
        campoFineRicorrenza.setDisable(!campoRicorrenza.isSelected());
        if (!campoRicorrenza.isSelected()) {
            campoFineRicorrenza.setValue(null);
            campoFineRicorrenza.getEditor().clear();
        }
    }

    /**
     * @brief Mostra le aule disponibili per data, fascia oraria e criteri inseriti nella maschera.
     *
     * Interroga RicercaService per ottenere le aule libere e l'eventuale proposta
     * dell'aula ottimale senza abbandonare l'inserimento corrente.
     *
     * @post Il pannello delle aule libere nella maschera è aggiornato con i risultati o con un avviso se vuoto.
     */
    @FXML
    private void mostraAuleLibere() {
        boolean primaApertura = !pannelloAuleLibere.isVisible();
        pannelloAuleLibere.setVisible(true);
        pannelloAuleLibere.setManaged(true);
        if (primaApertura && pannelloAuleLibere.getScene() != null) {
            pannelloAuleLibere.getScene().getWindow().sizeToScene();
        }
        tabellaAuleLibere.getItems().clear();
        LocalDate data;
        try {
            data = leggiData(campoData, "data");
        } catch (ValidazioneException e) {
            statoAuleLibere.setText(e.getMessage());
            return;
        }
        LocalTime inizio = campoInizio.getValue();
        LocalTime fine = campoFine.getValue();
        if (data == null || inizio == null || fine == null || !fine.isAfter(inizio)) {
            titoloAuleLibere.setText("Aule libere");
            statoAuleLibere.setText("Indica la data, l'ora di inizio e un'ora di fine successiva per cercare le aule libere.");
            return;
        }
        Integer capienza = null;
        String testoCapienza = campoCapienzaMinima.getText() == null ? "" : campoCapienzaMinima.getText().trim();
        if (!testoCapienza.isEmpty()) {
            try {
                capienza = Integer.valueOf(testoCapienza);
            } catch (NumberFormatException e) {
                statoAuleLibere.setText("La capienza minima deve essere un numero intero.");
                return;
            }
        }
        String edificio = TUTTI_GLI_EDIFICI.equals(campoEdificioLibere.getValue()) ? null : campoEdificioLibere.getValue();
        titoloAuleLibere.setText("Aule libere (" + data.format(FORMATO_DATA) + ", " + inizio.format(FORMATO_ORA)
                + "–" + fine.format(FORMATO_ORA) + ")");

        List<Aula> libere = ricercaService.trovaAuleDisponibili(data, inizio, fine, capienza, edificio);
        Optional<Aula> proposta = ricercaService.proponiAulaOttimale(data, inizio, fine,
                capienza == null ? 1 : capienza, edificio);
        tabellaAuleLibere.setUserData(proposta.orElse(null));
        tabellaAuleLibere.setItems(FXCollections.observableArrayList(libere));
        tabellaAuleLibere.refresh();
        if (proposta.isPresent()) {
            tabellaAuleLibere.getSelectionModel().select(proposta.get());
        }

        StringBuilder stato = new StringBuilder();
        if (libere.isEmpty()) {
            stato.append("Nessuna aula libera con questi criteri: prova a variare capienza, edificio o fascia oraria.");
        } else {
            stato.append("L'aula proposta ha la capienza minima sufficiente; a parità, il codice in ordine alfabetico.");
        }
        Aula scelta = campoAula.getValue();
        if (scelta != null) {
            List<Prenotazione> occupazioni = ricercaService.trovaOccupazioniAula(scelta.getCodice(), data, inizio, fine);
            stato.append("\n");
            if (occupazioni.isEmpty()) {
                stato.append("L'aula ").append(scelta.getCodice()).append(" è libera nella fascia indicata.");
            } else {
                Prenotazione o = occupazioni.get(0);
                stato.append("L'aula ").append(scelta.getCodice()).append(" è occupata: ").append(o.getDenominazione())
                        .append(", ").append(o.getDocente()).append(", ").append(orario(o)).append('.');
            }
        }
        statoAuleLibere.setText(stato.toString());
    }

    /**
     * @brief Imposta nel campo aula della maschera l'aula selezionata dal pannello delle aule libere.
     *
     * @post Il selettore dell'aula della maschera punta all'aula scelta dall'elenco delle aule disponibili.
     */
    @FXML
    private void usaAulaSelezionata() {
        Aula selezionata = tabellaAuleLibere.getSelectionModel().getSelectedItem();
        if (selezionata == null) {
            statoAuleLibere.setText("Seleziona un'aula nell'elenco delle aule libere.");
            return;
        }
        campoAula.setValue(selezionata);
        statoAuleLibere.setText("Aula " + selezionata.getCodice() + " inserita nella prenotazione.");
    }

    // ------------------- Metodi privati di supporto -------------------

    /**
     * @brief Popola i controlli della maschera: docenti, aule, tipi di attività, orari a passi di 15 minuti dalle 8:00 alle 20:00 ed edifici del pannello delle aule libere.
     *        Scelta l'ora di inizio, imposta l'ora di fine a due ore dopo.
     */
    private void preparaCampi() {
        List<Aula> aule = ricercaService.cercaAule(null, null);
        campoDocente.setItems(FXCollections.observableArrayList(ricercaService.cercaDocenti("")));
        campoAula.setItems(FXCollections.observableArrayList(aule));
        campoAula.setConverter(new StringConverter<Aula>() {
            /**
             * @param a aula da mostrare
             * @return il nome dell'aula seguito dall'edificio tra parentesi, oppure la stringa vuota
             */
            @Override
            public String toString(Aula a) {
                return a == null ? "" : a.getNome() + " (" + a.getEdificio().getNome() + ")";
            }

            /**
             * La tendina non è modificabile: il testo non viene mai riconvertito in un'aula.
             *
             * @param s testo mostrato
             * @return l'aula selezionata
             */
            @Override
            public Aula fromString(String s) {
                return campoAula.getValue();
            }
        });
        campoTipo.setItems(FXCollections.observableArrayList(TipoAttivita.values()));

        ObservableList<LocalTime> orari = FXCollections.observableArrayList();
        for (int quarto = PRIMA_ORA * 4; quarto <= ULTIMA_ORA * 4; quarto++) {
            orari.add(LocalTime.of(quarto / 4, (quarto % 4) * 15));
        }
        StringConverter<LocalTime> convertitore = new StringConverter<LocalTime>() {
            /**
             * @param t orario da mostrare
             * @return l'orario nel formato hh:mm, oppure la stringa vuota
             */
            @Override
            public String toString(LocalTime t) {
                return t == null ? "" : t.format(FORMATO_ORA);
            }

            /**
             * @param s testo nel formato hh:mm
             * @return l'orario corrispondente, oppure {@code null} se il testo è vuoto
             */
            @Override
            public LocalTime fromString(String s) {
                return s == null || s.trim().isEmpty() ? null : LocalTime.parse(s.trim(), FORMATO_ORA);
            }
        };

        // l'inizio va dalle 8:00 alle 19:45, la fine dalle 8:15 alle 20:00
        campoInizio.setItems(FXCollections.observableArrayList(orari.subList(0, orari.size() - 1)));
        campoInizio.setConverter(convertitore);
        campoFine.setItems(FXCollections.observableArrayList(orari.subList(1, orari.size())));
        campoFine.setConverter(convertitore);

        // come suggerimento, scelto l'inizio la fine è impostata a due ore dopo, senza superare le 20:00
        LocalTime ultimoOrario = orari.get(orari.size() - 1);
        campoInizio.valueProperty().addListener((osservato, precedente, inizio) -> {
            if (inizio != null) {
                LocalTime fine = inizio.plusHours(2);
                campoFine.setValue(fine.isAfter(ultimoOrario) ? ultimoOrario : fine);
            }
        });

        TreeSet<String> edifici = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (Aula a : aule) {
            edifici.add(a.getEdificio().getNome());
        }
        ObservableList<String> scelteEdificio = FXCollections.observableArrayList(TUTTI_GLI_EDIFICI);
        scelteEdificio.addAll(edifici);
        campoEdificioLibere.setItems(scelteEdificio);
        campoEdificioLibere.setValue(TUTTI_GLI_EDIFICI);

        TableView<Aula> tabellaLibere = tabellaAuleLibere;
        colonnaLibereCodice.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCodice()));
        colonnaLibereNome.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNome()));
        colonnaLibereEdificio.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getEdificio().getNome()));
        colonnaLiberePiano.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPiano()));
        colonnaLibereCapienza.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getCapienza()
                + (c.getValue().equals(tabellaLibere.getUserData()) ? " (proposta)" : "")));
        tabellaAuleLibere.setPlaceholder(new Label("Nessuna aula da mostrare."));

        pannelloAuleLibere.setVisible(false);
        pannelloAuleLibere.setManaged(false);
        campoFineRicorrenza.setDisable(true);
    }

    /**
     * @brief Esegue in background l'operazione di salvataggio: se riesce chiude la
     * finestra, aggiorna l'elenco e mostra l'esito; in caso di errore la
     * finestra resta aperta con i dati inseriti.
     *
     * @param[in] finestra Finestra della maschera da chiudere in caso di successo.
     * @param[in] operazione Operazione di creazione o modifica da eseguire su PrenotazioneService.
     */
    private void esegui(Stage finestra, Callable<EsitoInvio> operazione) {
        Button salva = pulsanteSalva;
        salva.setDisable(true);
        EsecutoreInBackground.esegui(operazione,
                esito -> {
                    finestra.close();
                    applicaFiltri();
                    mostraEsito(esito);
                },
                errore -> {
                    salva.setDisable(false);
                    mostraErroreMaschera(errore);
                });
    }

    /**
     * @brief Comunica all'operatore l'esito dell'operazione e dell'eventuale notifica mail.
     *
     * Se @c esito vale @c EsitoInvio.FALLITO, segnala che l'operazione sulla prenotazione
     * è comunque riuscita, propone il reinvio con Dialoghi#proponiReinvio(String) e,
     * in caso di conferma, invoca @c prenotazioneService.reinviaNotifica() tramite EsecutoreInBackground.
     *
     * @param[in] esito Esito restituito dal servizio al termine dell'operazione sulla prenotazione.
     *
     * @pre esito != null
     *
     * @post L'operatore è informato dell'esito e può richiedere il reinvio in caso di errore SMTP.
     */
    private void mostraEsito(EsitoInvio esito) {
        if (esito == EsitoInvio.FALLITO) {
            if (dialoghi.proponiReinvio("L'operazione è stata completata, ma la notifica e-mail al docente "
                    + "non è stata recapitata. Vuoi riprovare l'invio?")) {
                EsecutoreInBackground.esegui(prenotazioneService::reinviaNotifica, this::mostraEsito,
                        errore -> dialoghi.errore(GestoreErrori.messaggioPer(errore)));
            }
        } else if (esito == EsitoInvio.INVIATO) {
            dialoghi.informa("Operazione completata", "Operazione completata. La notifica è stata inviata al docente.");
        } else {
            dialoghi.informa("Operazione completata", "Operazione completata.");
        }
    }

    /**
     * @return i controlli della maschera, indicizzati per nome del campo
     */
    private Map<String, Node> campiMaschera() {
        Map<String, Node> campi = new HashMap<>();
        campi.put("docente", campoDocente);
        campi.put("data", campoData);
        campi.put("orarioInizio", campoInizio);
        campi.put("orarioFine", campoFine);
        campi.put("aula", campoAula);
        campi.put("tipologia", campoTipo);
        campi.put("denominazione", campoDenominazione);
        campi.put("dataFine", campoFineRicorrenza);
        return campi;
    }

    /**
     * @brief Evidenzia il campo errato e il vincolo violato, oppure mostra l'errore in una finestra di dialogo, ad esempio l'elenco dei conflitti.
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
     * @param p prenotazione
     * @return la fascia oraria nel formato hh:mm–hh:mm
     */
    private static String orario(Prenotazione p) {
        return p.getOrarioInizio().format(FORMATO_ORA) + "–" + p.getOrarioFine().format(FORMATO_ORA);
    }

    /**
     * @brief Legge la data anche se l'operatore l'ha digitata senza confermarla.
     *
     * Converte il testo dell'editor del selettore e ne aggiorna il valore.
     *
     * @param[in] selettore Selettore di data da leggere.
     * @param[in] campo Nome del campo da indicare nell'eventuale ValidazioneException.
     *
     * @return la data inserita, oppure @c null se il campo è vuoto.
     *
     * @throws ValidazioneException se il testo non è una data valida nel formato gg/mm/aaaa.
     */
    private static LocalDate leggiData(DatePicker selettore, String campo) {
        String testo = selettore.getEditor().getText();
        if (testo == null || testo.trim().isEmpty()) {
            selettore.setValue(null);
            return null;
        }
        try {
            LocalDate data = selettore.getConverter().fromString(testo.trim());
            selettore.setValue(data);
            return data;
        } catch (DateTimeParseException e) {
            throw new ValidazioneException(campo, "La data \"" + testo.trim() + "\" non è valida: usa il formato gg/mm/aaaa.");
        }
    }

    /**
     * @param <T>        tipo degli elementi del filtro
     * @param testoTutti testo mostrato quando il filtro non è impostato
     * @return la cella del pulsante del filtro
     */
    private static <T> ListCell<T> cellaFiltro(String testoTutti) {
        ListCell<T> cella = new ListCell<T>() {
            @Override
            protected void updateItem(T elemento, boolean vuota) {
                super.updateItem(elemento, vuota);
                if (vuota || elemento == null) {
                    setText(testoTutti);
                } else {
                    setText(elemento.toString());
                }
            }
        };
        // testo iniziale, prima che la ComboBox chiami updateItem
        cella.setText(testoTutti);
        return cella;
    }
}
