package it.unisa.diem.softeng.aulin.ui;

import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar.ButtonData;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.layout.Region;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * @brief Gestore centralizzato delle finestre di dialogo e delle maschere modali.
 *
 * Offre un punto unico per conferme di cancellazione, messaggi informativi e di errore,
 * scelte multiple sulle serie ricorrenti, proposta di reinvio notifiche
 * e apertura delle maschere modali, applicando sempre la modalità di visualizzazione
 * corrente tramite GestoreTema.
 *
 * @invariant gestoreTema != null && proprietario != null
 * @see GestoreTema
 */
public class Dialoghi {
    
    private final GestoreTema gestoreTema;
    private final Window proprietario;
    /** @brief Lunghezza oltre la quale un messaggio di errore è mostrato in un'area scorrevole. */
    private static final int LUNGHEZZA_MESSAGGIO_BREVE = 300;
    /** @brief Numero di righe oltre il quale un messaggio di errore è mostrato in un'area scorrevole. */
    private static final int RIGHE_MESSAGGIO_BREVE = 8;
    

    /**
     * @brief Costruisce il gestore dei dialoghi associato al tema e alla finestra proprietaria.
     *
     * @param[in] gestoreTema Gestore del tema grafico attivo.
     * @param[in] proprietario Finestra principale proprietaria delle finestre modali.
     * 
     * @pre gestoreTema != null && proprietario != null
     * 
     * @post Ogni finestra creata da questa istanza eredita proprietario e tema corrente.
     */
    public Dialoghi(GestoreTema gestoreTema, Window proprietario) {
        this.gestoreTema = gestoreTema;
        this.proprietario = proprietario;
    }

    /**
     * @brief Mostra una finestra di conferma modale e attende la risposta dell'operatore.
     *
     * @param[in] messaggio Testo della richiesta di conferma.
     * 
     * @return @c true se l'operatore conferma, @c false se annulla o chiude la finestra.
     * 
     * @pre messaggio != null && !messaggio.trim().isEmpty()
     * 
     * @post Il dialogo è stato mostrato con il tema corrente applicato.
     */
    public boolean conferma(String messaggio) {
        ButtonType conferma = new ButtonType ("Conferma", ButtonData.OK_DONE);
        ButtonType annulla = new ButtonType ("Annulla", ButtonData.CANCEL_CLOSE);
        Alert alert = crea(Alert.AlertType.CONFIRMATION, "Conferma", messaggio, conferma, annulla );
        return alert.showAndWait().filter( b -> b == conferma).isPresent();
    }

    /**
     * @brief Mostra un messaggio informativo di esito all'operatore.
     *
     * @param[in] titolo Titolo della finestra di dialogo.
     * @param[in] messaggio Testo informativo da mostrare.
     * 
     * @pre titolo != null && messaggio != null
     * 
     * @post Il dialogo informativo è stato mostrato con il tema corrente applicato.
     */
    public void informa(String titolo, String messaggio) {
        crea(Alert.AlertType.INFORMATION, titolo, messaggio, new ButtonType ("Ok", ButtonData.OK_DONE))
                .showAndWait();
    }

    /**
     * @brief Mostra una finestra di errore modale all'operatore.
     *
     * Per messaggi lunghi (come elenchi completi di conflitti o riferimenti pendenti)
     * utilizza un'area di testo scorrevole così che nessuna voce venga omessa.
     *
     * @param[in] messaggio Testo completo dell'errore da visualizzare.
     * 
     * @pre messaggio != null && !messaggio.trim().isEmpty()
     * 
     * @post Il dialogo di errore è stato mostrato con il tema corrente applicato.
     */
    public void errore(String messaggio) {
        Alert alert = crea(Alert.AlertType.ERROR, "Operazione non riuscita", messaggio,
                new ButtonType("Chiudi", ButtonData.CANCEL_CLOSE));
        if (messaggio != null && (messaggio.length() > LUNGHEZZA_MESSAGGIO_BREVE
                || messaggio.split("\n").length > RIGHE_MESSAGGIO_BREVE)) {
            TextArea area = new TextArea(messaggio);
            area.setEditable(false);
            area.setWrapText(true);
            area.setPrefColumnCount(52);
            area.setPrefRowCount(12);
            area.getStyleClass().add("testo-dialogo");
            alert.getDialogPane().setContent(area);
        }
        alert.getDialogPane().getStyleClass().add("dialogo-errore");
        alert.showAndWait();
    }

    /**
     * @brief Segnala il mancato invio di una notifica e-mail e propone all'operatore di ritentare.
     *
     * @param[in] messaggio Descrizione dell'avviso di mancato invio.
     * 
     * @return @c true se l'operatore sceglie di reinviare la notifica, @c false altrimenti.
     * 
     * @pre messaggio != null && !messaggio.trim().isEmpty()
     * 
     * @post Il dialogo è stato mostrato con il tema corrente applicato.
     */
    public boolean proponiReinvio(String messaggio) {
        ButtonType reinvia = new ButtonType("Reinvia", ButtonData.OK_DONE);
        ButtonType chiudi = new ButtonType("Chiudi", ButtonData.CANCEL_CLOSE);
        Alert alert = crea(Alert.AlertType.WARNING, "Notifica non recapitata", messaggio, reinvia, chiudi);
        return alert.showAndWait().filter(b -> b == reinvia).isPresent();
       
    }

    /**
     * @brief Chiede all'operatore di selezionare una tra più opzioni esplicite.
     *
     * Utilizzato per scegliere la portata di una modifica o cancellazione su una serie
     * ricorrente (es. singola occorrenza, occorrenze future, intera serie).
     *
     * @param[in] messaggio Testo esplicativo della scelta richiesta.
     * @param[in] opzioni Etichette delle opzioni presentate all'operatore.
     * 
     * @return @c Optional contenente l'indice (base 0) dell'opzione scelta, oppure vuoto in caso di annullamento.
     * 
     * @pre messaggio != null && opzioni != null && opzioni.length > 0
     * 
     * @post Il dialogo di scelta è stato mostrato con il tema corrente applicato.
     */
    public Optional<Integer> scegli(String messaggio, String... opzioni) {
        List<ButtonType> pulsanti = new ArrayList<>();
        for (String opzione : opzioni) {
            pulsanti.add(new ButtonType(opzione, ButtonData.OTHER));
        }
        ButtonType annulla = new ButtonType("Annulla", ButtonData.CANCEL_CLOSE);
        pulsanti.add(annulla);
        Alert alert = crea(Alert.AlertType.CONFIRMATION, "Scelta richiesta", messaggio,
                pulsanti.toArray(new ButtonType[0]));
        Optional<ButtonType> scelta = alert.showAndWait();
        if (!scelta.isPresent() || scelta.get() == annulla) {
            return Optional.empty();
        }
        int indice = pulsanti.indexOf(scelta.get());
        return indice >= 0 && indice < opzioni.length ? Optional.of(indice) : Optional.<Integer>empty();
    
    }

    /**
     * @brief Crea e prepara una finestra modale (@c Stage) per ospitare una maschera FXML.
     *
     * Imposta la finestra principale come proprietaria, crea una nuova @c Scene con @c contenuto,
     * vi applica la modalità di visualizzazione corrente tramite GestoreTema#applicaA(javafx.scene.Scene)
     * e imposta il titolo specificato.
     *
     * @param[in] contenuto Nodo radice caricato dal file FXML della maschera o del dettaglio.
     * @param[in] titolo Titolo della finestra modale.
     * 
     * @return @c Stage modale configurato e pronto per la visualizzazione.
     * 
     * @pre contenuto != null && titolo != null
     * 
     * @post Lo @c Stage restituito ha proprietario, modalità modale e fogli di stile correnti applicati.
     */
    public Stage apriMaschera(Parent contenuto, String titolo) {
        Stage finestra = new Stage();
        finestra.initOwner(proprietario);
        finestra.initModality(Modality.WINDOW_MODAL);
        finestra.setTitle(titolo);
        if (proprietario instanceof Stage) {
            finestra.getIcons().setAll(((Stage) proprietario).getIcons());
        }
        Scene scena = new Scene(contenuto);
        gestoreTema.applicaA(scena);
        finestra.setScene(scena);
        finestra.setResizable(false);
        finestra.sizeToScene();
        return finestra;
    }
    
    /**
     * @brief Crea una finestra di messaggio con la modalità di visualizzazione corrente
     * e l'icona della finestra principale.
     *
     * @param tipo      tipo della finestra
     * @param titolo    titolo e intestazione della finestra
     * @param messaggio testo del messaggio
     * @param pulsanti  pulsanti della finestra
     * @return la finestra creata, non ancora mostrata
     */
    private Alert crea(Alert.AlertType tipo, String titolo, String messaggio, ButtonType... pulsanti) {
        Alert alert = new Alert(tipo, "", pulsanti);
        alert.initOwner(proprietario);
        if (proprietario instanceof Stage) {
            ((Stage) alert.getDialogPane().getScene().getWindow()).getIcons()
                    .setAll(((Stage) proprietario).getIcons());
        }
        alert.setTitle("Aul-In – " + titolo);
        alert.setHeaderText(titolo);
        Label testo = new Label(messaggio);
        testo.setWrapText(true);
        testo.setMaxWidth(560);
        testo.getStyleClass().add("testo-dialogo");
        alert.getDialogPane().setContent(testo);
        alert.getDialogPane().setMinHeight(Region.USE_PREF_SIZE);
        alert.setResizable(false);
        gestoreTema.applicaA(alert.getDialogPane());
        return alert;
    }
    
    
}