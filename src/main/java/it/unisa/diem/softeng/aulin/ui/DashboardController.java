package it.unisa.diem.softeng.aulin.ui;

import it.unisa.diem.softeng.aulin.model.Aula;
import it.unisa.diem.softeng.aulin.model.Prenotazione;
import it.unisa.diem.softeng.aulin.service.RicercaService;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.StringConverter;
import java.io.IOException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;

/**
 * @brief Controller della sezione opzionale Dashboard di controllo.
 *
 * Presenta lo stato di occupazione delle aule ("Libera" / "Occupata") nelle quattro
 * viste Periodo (giornaliera, settimanale, mensile, annuale), consente di filtrare
 * per aula o edificio e permette di consultare il dettaglio di una prenotazione in modale.
 *
 * @invariant ricercaService != null && dialoghi != null
 *
 * @see Periodo
 * @see RicercaService
 * @see Dialoghi
 */
public class DashboardController {

    private static final DateTimeFormatter FORMATO_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FORMATO_DATA_ESTESA = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.ITALIAN);
    private static final DateTimeFormatter FORMATO_GIORNO = DateTimeFormatter.ofPattern("EEE dd/MM", Locale.ITALIAN);
    private static final DateTimeFormatter FORMATO_MESE = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ITALIAN);
    private static final DateTimeFormatter FORMATO_ORA = DateTimeFormatter.ofPattern("HH:mm");
    private static final String TUTTI_GLI_EDIFICI = "Tutti";

    /** @brief Numero massimo di prenotazioni elencate in un giorno della vista mensile. */
    private static final int VOCI_PER_GIORNO = 4;

    /**
     * @brief Prima ora mostrata di norma nella vista giornaliera; l'intervallo
     * si allarga se una prenotazione del giorno inizia prima.
     */
    private static final int PRIMA_ORA = 8;

    /**
     * @brief Ultima ora mostrata di norma nella vista giornaliera; l'intervallo
     * si allarga se una prenotazione del giorno finisce dopo.
     */
    private static final int ULTIMA_ORA = 20;

    private final RicercaService ricercaService;
    private final Dialoghi dialoghi;
    private boolean sezioneInizializzata;

    // ---------------------------- Sezione --------------------------
    @FXML
    private ComboBox<Periodo> campoPeriodo;
    @FXML
    private DatePicker campoRiferimento;
    @FXML
    private ComboBox<Aula> filtroAula;
    @FXML
    private ComboBox<String> filtroEdificio;
    @FXML
    private Label titoloPeriodo;
    @FXML
    private Label messaggioInformativo;
    @FXML
    private ScrollPane areaVista;

    // ---------------------------- Dettaglio ----------------------------
    @FXML
    private Label dettaglioData;
    @FXML
    private Label dettaglioOrario;
    @FXML
    private Label dettaglioAula;
    @FXML
    private Label dettaglioEdificio;
    @FXML
    private Label dettaglioDocente;
    @FXML
    private Label dettaglioEmail;
    @FXML
    private Label dettaglioTipo;
    @FXML
    private Label dettaglioDenominazione;
    @FXML
    private Label dettaglioRicorrenza;
    @FXML
    private Button pulsanteChiudi;

    /**
     * @brief Costruisce il controller della Dashboard.
     *
     * @param[in] ricercaService Servizio di lettura delle prenotazioni e delle aule.
     * @param[in] dialoghi Gestore delle finestre di dialogo e modali.
     *
     * @pre ricercaService != null && dialoghi != null
     *
     * @post Il controller è pronto per inizializzare la vista della dashboard.
     */
    public DashboardController(RicercaService ricercaService, Dialoghi dialoghi) {
        this.ricercaService = ricercaService;
        this.dialoghi = dialoghi;
    }

    /**
     * @brief Inizializza la dashboard alla prima invocazione da parte di @c FXMLLoader.
     *
     * Popola i selettori di vista (Periodo), data, aula ed edificio e visualizza
     * la vista giornaliera del giorno corrente. Le invocazioni successive, dovute al
     * caricamento della finestra di dettaglio con questo stesso controller, non
     * reinizializzano la sezione.
     *
     * @post Alla prima chiamata la vista giornaliera della data odierna è renderizzata con gli stati delle aule.
     */
    @FXML
    public void initialize() {
        if (sezioneInizializzata) {
            return;
        }
        sezioneInizializzata = true;
        campoPeriodo.setItems(FXCollections.observableArrayList(Periodo.values()));
        campoPeriodo.setValue(Periodo.GIORNALIERO);
        campoRiferimento.setValue(LocalDate.now());

        List<Aula> aule = ricercaService.cercaAule(null, null);
        filtroAula.setItems(FXCollections.observableArrayList(aule));
        filtroAula.setConverter(new StringConverter<Aula>() {
            /**
             * @param aula aula da mostrare nell'elenco
             * @return il nome dell'aula, oppure la stringa vuota
             */
            @Override
            public String toString(Aula aula) {
                return aula == null ? "" : aula.getNome();
            }

            /**
             * La tendina non è modificabile: il testo non viene mai riconvertito in un'aula.
             *
             * @param testo testo mostrato
             * @return l'aula selezionata
             */
            @Override
            public Aula fromString(String testo) {
                return filtroAula.getValue();
            }
        });
        
        ListCell<Aula> cellaPulsante = new ListCell<Aula>() {
            @Override
            protected void updateItem(Aula aula, boolean vuota) {
                super.updateItem(aula, vuota);
                setText(vuota || aula == null ? "Tutte" : aula.getNome());
            }
        };
        
        // testo iniziale, prima che la ComboBox chiami updateItem
        cellaPulsante.setText("Tutte");
        filtroAula.setButtonCell(cellaPulsante);
        
        TreeSet<String> edifici = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (Aula a : aule) {
            edifici.add(a.getEdificio().getNome());
        }
        
        ObservableList<String> scelte = FXCollections.observableArrayList(TUTTI_GLI_EDIFICI);
        scelte.addAll(edifici);
        filtroEdificio.setItems(scelte);
        filtroEdificio.setValue(TUTTI_GLI_EDIFICI);

        campoPeriodo.valueProperty().addListener((o, vecchio, nuovo) -> {
            if (nuovo != null) {
                cambiaVista(nuovo);
            }
        });
        
        campoRiferimento.valueProperty().addListener((o, vecchio, nuovo) -> filtra());
        filtra();
    }

    /**
     * @brief Commuta la dashboard sul periodo specificato.
     *
     * Se il selettore mostra già @c periodo aggiorna la vista con filtra(); altrimenti
     * imposta il selettore, il cui listener richiama questo metodo.
     *
     * @param[in] periodo Ampiezza della vista da visualizzare.
     *
     * @pre periodo != null
     *
     * @post Il selettore del periodo vale @c periodo e la dashboard mostra la vista corrispondente.
     */
    public void cambiaVista(Periodo periodo) {
        if (campoPeriodo.getValue() != periodo) {
            campoPeriodo.setValue(periodo);
            return;
        }
        filtra();
    }

    /**
     * @brief Ricostruisce la vista attiva applicando i filtri correnti (aula, edificio e data di riferimento).
     *
     * Calcola gli estremi dell'intervallo del periodo selezionato che contiene la data di riferimento
     * (il giorno, la settimana da lunedì a domenica, il mese o l'anno), seleziona le aule che
     * corrispondono ai filtri, interroga @c ricercaService.getPrenotazioniPerPeriodo(...) e mostra
     * la vista richiesta: fasce orarie, griglia settimanale, calendario mensile o conteggi annuali.
     * Senza data di riferimento usa la data odierna; senza periodo usa la vista giornaliera.
     *
     * @post La vista corrente è aggiornata in base ai filtri selezionati dall'operatore; se nel periodo
     * non ci sono prenotazioni viene segnalato che tutte le aule sono libere, se nessuna aula
     * corrisponde ai filtri viene mostrato un avviso al posto della vista.
     */
    @FXML
    public void filtra() {
        LocalDate riferimento = campoRiferimento.getValue() == null ? LocalDate.now() : campoRiferimento.getValue();
        Periodo periodo = campoPeriodo.getValue() == null ? Periodo.GIORNALIERO : campoPeriodo.getValue();
        LocalDate da;
        LocalDate a;
        
        switch (periodo) {
            case SETTIMANALE:
                da = riferimento.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
                a = da.plusDays(6);
                titoloPeriodo.setText("Settimana dal " + da.format(FORMATO_DATA) + " al " + a.format(FORMATO_DATA));
                break;
            case MENSILE:
                da = riferimento.withDayOfMonth(1);
                a = riferimento.with(TemporalAdjusters.lastDayOfMonth());
                titoloPeriodo.setText(capitalizza(riferimento.format(FORMATO_MESE)));
                break;
            case ANNUALE:
                da = riferimento.withDayOfYear(1);
                a = riferimento.with(TemporalAdjusters.lastDayOfYear());
                titoloPeriodo.setText("Anno " + riferimento.getYear());
                break;
            default:
                da = riferimento;
                a = riferimento;
                titoloPeriodo.setText(capitalizza(riferimento.format(FORMATO_DATA_ESTESA)));
        }

        Aula aulaFiltro = filtroAula.getValue();
        String edificio = TUTTI_GLI_EDIFICI.equals(filtroEdificio.getValue()) ? null : filtroEdificio.getValue();
        
        List<Aula> aule = new ArrayList<>();
        for (Aula aula : ricercaService.cercaAule(null, null)) {
            boolean corrispondeAiFiltri = (aulaFiltro == null || aula.equals(aulaFiltro))
                    && (edificio == null || aula.getEdificio().getNome().equalsIgnoreCase(edificio));
            if (corrispondeAiFiltri) {
                aule.add(aula);
            }
        }
        
        List<Prenotazione> prenotazioni = ricercaService.getPrenotazioniPerPeriodo(da, a,
                aulaFiltro == null ? null : aulaFiltro.getCodice(), edificio);

        boolean nessuna = !aule.isEmpty() && prenotazioni.isEmpty();
        messaggioInformativo.setVisible(nessuna);
        messaggioInformativo.setManaged(nessuna);
        messaggioInformativo.setText("Nessuna prenotazione nel periodo indicato: tutte le aule risultano libere.");

        if (aule.isEmpty()) {
            Label vuoto = new Label("Nessuna aula corrisponde ai filtri indicati.");
            vuoto.getStyleClass().add("testo-secondario");
            areaVista.setContent(vuoto);
            return;
        }
        
        areaVista.setFitToWidth(periodo == Periodo.MENSILE);
        Node vista;
        switch (periodo) {
            case SETTIMANALE:
                vista = vistaSettimanale(da, aule, prenotazioni);
                break;
            case MENSILE:
                vista = vistaMensile(da, prenotazioni);
                break;
            case ANNUALE:
                vista = vistaAnnuale(riferimento.getYear(), aule, prenotazioni);
                break;
            default:
                vista = vistaGiornaliera(da, aule, prenotazioni);
        }
        areaVista.setContent(vista);
    }

    //  -------------------------- Viste --------------------------

    /**
     * @brief Stato libera/occupata di ogni aula per ogni fascia oraria di un'ora del giorno.
     *
     * Le fasce vanno da PRIMA_ORA a ULTIMA_ORA, allargate se una prenotazione del giorno
     * inizia prima o finisce dopo. Le celle occupate aprono il dettaglio della prenotazione al clic.
     *
     * @param[in] giorno Giorno da rappresentare.
     * @param[in] aule Aule da mostrare, già filtrate.
     * @param[in] prenotazioni Prenotazioni del giorno.
     *
     * @return la griglia aule × fasce orarie
     */
    private Node vistaGiornaliera(LocalDate giorno, List<Aula> aule, List<Prenotazione> prenotazioni) {
        int primaOra = PRIMA_ORA;
        int ultimaOra = ULTIMA_ORA;
        for (Prenotazione p : prenotazioni) {
            primaOra = Math.min(primaOra, p.getOrarioInizio().getHour());
            int fine = p.getOrarioFine().getHour() + (p.getOrarioFine().getMinute() > 0 ? 1 : 0);
            ultimaOra = Math.max(ultimaOra, Math.min(fine, 24));
        }
        GridPane griglia = nuovaGriglia();
        griglia.add(intestazione("Aula"), 0, 0);
        for (int h = primaOra; h < ultimaOra; h++) {
            griglia.add(intestazione(String.format("%02d:00", h)), h - primaOra + 1, 0);
        }
        int riga = 1;
        for (Aula aula : aule) {
            griglia.add(intestazioneAula(aula), 0, riga);
            
            for (int h = primaOra; h < ultimaOra; h++) {
                LocalTime inizioFascia = LocalTime.of(h, 0);
                LocalTime fineFascia = h == 23 ? LocalTime.MAX : inizioFascia.plusHours(1);
                
                Prenotazione occupante = null;
                for (Prenotazione p : prenotazioni) {
                    if (p.getAula().equals(aula) && p.getData().equals(giorno)
                            && p.getOrarioInizio().isBefore(fineFascia) && inizioFascia.isBefore(p.getOrarioFine())) {
                        occupante = p;
                        break;
                    }
                }
                
                Label cella;
                if (occupante == null) {
                    cella = etichettaStato("Libera", "stato-libera");
                } else {
                    cella = etichettaStato("Occupata", "stato-occupata");
                    apriDettaglioAlClic(cella, occupante);
                }
                cella.setMinWidth(78);
                griglia.add(cella, h - primaOra + 1, riga);
            }
            riga++;
        }
        return griglia;
    }

    /**
     * @brief Prenotazioni di ogni aula nei sette giorni della settimana.
     *
     * Ogni cella elenca le prenotazioni dell'aula nel giorno, ciascuna apribile nel dettaglio;
     * se non ce ne sono mostra lo stato "Libera".
     *
     * @param[in] lunedi Primo giorno della settimana da rappresentare.
     * @param[in] aule Aule da mostrare, già filtrate.
     * @param[in] prenotazioni Prenotazioni della settimana.
     *
     * @return la griglia aule × giorni della settimana
     */
    private Node vistaSettimanale(LocalDate lunedi, List<Aula> aule, List<Prenotazione> prenotazioni) {
        GridPane griglia = nuovaGriglia();
        griglia.add(intestazione("Aula"), 0, 0);
        
        for (int g = 0; g < 7; g++) {
            LocalDate giorno = lunedi.plusDays(g);
            griglia.add(intestazione(capitalizza(giorno.format(FORMATO_GIORNO))), g + 1, 0);
        }
        
        int riga = 1;
        for (Aula aula : aule) {
            griglia.add(intestazioneAula(aula), 0, riga);
            for (int g = 0; g < 7; g++) {
                LocalDate giorno = lunedi.plusDays(g);
                
                VBox cella = new VBox(3);
                cella.getStyleClass().add("cella-dashboard");
                cella.setMinWidth(130);
                
                for (Prenotazione p : prenotazioni) {
                    if (p.getAula().equals(aula) && p.getData().equals(giorno)) {
                        cella.getChildren().add(etichettaPrenotazione(p.getOrarioInizio().format(FORMATO_ORA) + "–"
                                + p.getOrarioFine().format(FORMATO_ORA) + "  " + p.getDenominazione(), p));
                    }
                }
                
                if (cella.getChildren().isEmpty()) {
                    cella.getChildren().add(etichettaStato("Libera", "stato-libera"));
                }
                griglia.add(cella, g + 1, riga);
            }
            riga++;
        }
        return griglia;
    }

    /**
     * @brief Calendario del mese con le prenotazioni di ogni giorno.
     *
     * Ogni giorno elenca al più VOCI_PER_GIORNO prenotazioni, apribili nel dettaglio, seguite
     * dal numero di quelle non mostrate; un giorno senza prenotazioni mostra "Tutte libere".
     *
     * @param[in] primoGiorno Primo giorno del mese da rappresentare.
     * @param[in] prenotazioni Prenotazioni del mese, già filtrate per aula ed edificio.
     *
     * @return la griglia del calendario, con una colonna per giorno della settimana
     */
    private Node vistaMensile(LocalDate primoGiorno, List<Prenotazione> prenotazioni) {
        GridPane griglia = nuovaGriglia();
        
        for (int g = 0; g < 7; g++) {
            ColumnConstraints colonna = new ColumnConstraints();
            colonna.setPercentWidth(100.0 / 7);
            griglia.getColumnConstraints().add(colonna);
            griglia.add(intestazione(capitalizza(
                    DayOfWeek.of(g + 1).getDisplayName(TextStyle.FULL, Locale.ITALIAN))), g, 0);
        }
        
        int scarto = primoGiorno.getDayOfWeek().getValue() - 1;
        int giorni = primoGiorno.lengthOfMonth();
        
        for (int d = 1; d <= giorni; d++) {
            LocalDate giorno = primoGiorno.withDayOfMonth(d);
            int posizione = scarto + d - 1;
            VBox cella = new VBox(3);
            
            cella.getStyleClass().add("giorno-calendario");
            cella.setMinSize(100, 96);
            
            Label numero = new Label(String.valueOf(d));
            numero.getStyleClass().add("numero-giorno");
            cella.getChildren().add(numero);
            
            List<Prenotazione> delGiorno = new ArrayList<>();
            
            for (Prenotazione p : prenotazioni) {
                if (p.getData().equals(giorno)) {
                    delGiorno.add(p);
                }
            }
            
            for (int i = 0; i < Math.min(VOCI_PER_GIORNO, delGiorno.size()); i++) {
                Prenotazione p = delGiorno.get(i);
                cella.getChildren().add(etichettaPrenotazione(p.getAula().getCodice() + " "
                        + p.getOrarioInizio().format(FORMATO_ORA) + " " + p.getDenominazione(), p));
            }
            if (delGiorno.size() > VOCI_PER_GIORNO) {
                Label altre = new Label("+" + (delGiorno.size() - VOCI_PER_GIORNO) + " altre");
                altre.getStyleClass().add("testo-secondario");
                cella.getChildren().add(altre);
            }
            if (delGiorno.isEmpty()) {
                cella.getChildren().add(etichettaStato("Tutte libere", "stato-libera"));
            }
            griglia.add(cella, posizione % 7, posizione / 7 + 1);
        }
        return griglia;
    }

    /**
     * @brief Riepilogo per mese del numero di prenotazioni di ogni aula.
     *
     * Aggiunge una colonna con il totale annuo di ogni aula e una riga con i totali di ogni mese.
     *
     * @param[in] anno Anno da rappresentare.
     * @param[in] aule Aule da mostrare, già filtrate.
     * @param[in] prenotazioni Prenotazioni dell'anno.
     *
     * @return la griglia aule × mesi con i conteggi e i totali
     */
    private Node vistaAnnuale(int anno, List<Aula> aule, List<Prenotazione> prenotazioni) {
        GridPane griglia = nuovaGriglia();
        griglia.add(intestazione("Aula"), 0, 0);
        
        for (int m = 1; m <= 12; m++) {
            LocalDate primo = LocalDate.of(anno, m, 1);
            griglia.add(intestazione(capitalizza(
                    primo.getMonth().getDisplayName(TextStyle.SHORT, Locale.ITALIAN))), m, 0);
        }
        griglia.add(intestazione("Totale"), 13, 0);
        int[] totaliMese = new int[13];
        int riga = 1;
        
        for (Aula aula : aule) {
            griglia.add(intestazioneAula(aula), 0, riga);
            int[] conteggi = new int[13];
            for (Prenotazione p : prenotazioni) {
                if (p.getAula().equals(aula)) {
                    conteggi[p.getData().getMonthValue()]++;
                }
            }
            
            int totale = 0;
            
            for (int m = 1; m <= 12; m++) {
                totale += conteggi[m];
                totaliMese[m] += conteggi[m];
                Label cella = etichettaStato(String.valueOf(conteggi[m]),
                        conteggi[m] > 0 ? "stato-occupata" : "stato-libera");
                cella.setMinWidth(52);
                griglia.add(cella, m, riga);
            }
            griglia.add(intestazione(String.valueOf(totale)), 13, riga);
            riga++;
        }
        
        griglia.add(intestazione("Totale"), 0, riga);
        int complessivo = 0;
        
        for (int m = 1; m <= 12; m++) {
            complessivo += totaliMese[m];
            griglia.add(intestazione(String.valueOf(totaliMese[m])), m, riga);
        }
        griglia.add(intestazione(String.valueOf(complessivo)), 13, riga);
        return griglia;
    }

    /**
     * @brief Apre una finestra modale con il dettaglio completo della prenotazione selezionata.
     *
     * Carica la vista di dettaglio registrando @c this come controller e la visualizza tramite
     * Dialoghi#apriMaschera(javafx.scene.Parent, String) con il tema corrente applicato.
     *
     * @param[in] p Prenotazione di cui mostrare i dettagli.
     *
     * @pre p != null
     *
     * @post La finestra modale di dettaglio di @c p viene mostrata all'operatore.
     */
    private void apriDettaglio(Prenotazione p) {
        FXMLLoader loader = new FXMLLoader(DashboardController.class.getResource("fxml/DettaglioPrenotazione.fxml"));
        loader.setController(this);
        Parent contenuto;
        try {
            contenuto = loader.load();
        } catch (IOException e) {
            throw new IllegalStateException("Impossibile caricare il dettaglio della prenotazione", e);
        }
        dettaglioData.setText(capitalizza(p.getData().format(FORMATO_DATA_ESTESA)));
        dettaglioOrario.setText(p.getOrarioInizio().format(FORMATO_ORA) + "–" + p.getOrarioFine().format(FORMATO_ORA));
        
        dettaglioAula.setText(p.getAula().getCodice() + " – " + p.getAula().getNome() + " (piano "
                + p.getAula().getPiano() + ", " + p.getAula().getCapienza() + " posti)");
        dettaglioEdificio.setText(p.getAula().getEdificio().getNome());
        
        dettaglioDocente.setText(p.getDocente().getCognome() + " " + p.getDocente().getNome());
        dettaglioEmail.setText(p.getDocente().getMail());
        
        dettaglioTipo.setText(p.getTipologia().toString());
        dettaglioDenominazione.setText(p.getDenominazione());
        
        dettaglioRicorrenza.setText(p.isRicorrente() ? "Occorrenza di una serie settimanale" : "Prenotazione singola");
        
        Stage finestra = dialoghi.apriMaschera(contenuto, "Dettaglio prenotazione");
        pulsanteChiudi.setOnAction(e -> finestra.close());
        
        finestra.show();
    }

    // -------------------------- Metodi di supporto --------------------------

    /**
     * @brief Rende l'etichetta cliccabile: al clic apre il dettaglio della prenotazione.
     *
     * Imposta anche il cursore a mano e un suggerimento con denominazione, docente e orario.
     *
     * @param[in] etichetta Etichetta che rappresenta la prenotazione.
     * @param[in] p Prenotazione da aprire al clic.
     */
    private void apriDettaglioAlClic(Label etichetta, Prenotazione p) {
        etichetta.setCursor(Cursor.HAND);
        etichetta.setTooltip(new Tooltip(p.getDenominazione() + " – " + p.getDocente() + "\n"
                + p.getOrarioInizio().format(FORMATO_ORA) + "–" + p.getOrarioFine().format(FORMATO_ORA)));
        etichetta.setOnMouseClicked(e -> apriDettaglio(p));
    }

    /**
     * @brief Crea l'etichetta di una prenotazione per le viste settimanale e mensile.
     *
     * @param[in] testo Testo da mostrare.
     * @param[in] p Prenotazione rappresentata.
     *
     * @return l'etichetta con lo stile "Occupata", che al clic apre il dettaglio di @c p
     */
    private Label etichettaPrenotazione(String testo, Prenotazione p) {
        Label etichetta = new Label(testo);
        etichetta.getStyleClass().addAll("voce-prenotazione", "stato-occupata");
        etichetta.setMaxWidth(Double.MAX_VALUE);
        apriDettaglioAlClic(etichetta, p);
        return etichetta;
    }

    /**
     * @return una griglia vuota con lo stile della dashboard
     */
    private static GridPane nuovaGriglia() {
        GridPane griglia = new GridPane();
        griglia.getStyleClass().add("griglia-dashboard");
        griglia.setHgap(4);
        griglia.setVgap(4);
        return griglia;
    }

    /**
     * @param[in] testo Testo dell'intestazione.
     *
     * @return un'etichetta di intestazione che occupa tutta la cella
     */
    private static Label intestazione(String testo) {
        Label etichetta = new Label(testo);
        etichetta.getStyleClass().add("intestazione-dashboard");
        etichetta.setMaxWidth(Double.MAX_VALUE);
        etichetta.setMaxHeight(Double.MAX_VALUE);
        return etichetta;
    }

    /**
     * @param[in] aula Aula della riga.
     *
     * @return l'intestazione della riga, con il nome dell'aula e l'edificio tra parentesi
     *         e un suggerimento con codice, piano e capienza
     */
    private static Label intestazioneAula(Aula aula) {
        Label etichetta = intestazione(aula.getNome() + " (" + aula.getEdificio().getNome() + ")");
        etichetta.setTooltip(new Tooltip("Aula " + aula.getCodice() + " – piano " + aula.getPiano() + ", "
                + aula.getCapienza() + " posti"));
        etichetta.setMinWidth(170);
        return etichetta;
    }

    /**
     * @param[in] testo Testo dello stato, ad esempio "Libera" o "Occupata".
     * @param[in] classe Classe di stile dello stato, ad esempio "stato-libera" o "stato-occupata".
     *
     * @return l'etichetta dello stato, che occupa tutta la cella
     */
    private static Label etichettaStato(String testo, String classe) {
        Label etichetta = new Label(testo);
        etichetta.getStyleClass().addAll("cella-stato", classe);
        etichetta.setMaxWidth(Double.MAX_VALUE);
        etichetta.setMaxHeight(Double.MAX_VALUE);
        return etichetta;
    }

    /**
     * @param[in] testo Testo da modificare.
     *
     * @return il testo con la sola iniziale resa maiuscola
     */
    private static String capitalizza(String testo) {
        return testo.isEmpty() ? testo : Character.toUpperCase(testo.charAt(0)) + testo.substring(1);
    }
}