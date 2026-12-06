package it.unisa.diem.softeng.aulin.ui;

import java.util.concurrent.Callable;
import java.util.function.Consumer;

/**
 * @brief Classe di utilità priva di stato per l'esecuzione asincrona delle operazioni applicative.
 *
 * Esegue le operazioni potenzialmente lente (salvataggio su archivio e invio di notifiche SMTP)
 * su un thread in background, consegnando poi il risultato o l'eccezione sul JavaFX Application Thread
 * così da non bloccare mai l'interfaccia utente (NF9).
 *
 * @see PrenotazioniController
 */
public final class EsecutoreInBackground {

    /**
     * @brief Costruttore privato per impedire l'istanziazione della classe di utilità.
     */
    private EsecutoreInBackground() {
    }

    /**
     * @brief Esegue @c operazione in background e invoca il callback di esito sul thread JavaFX.
     *
     * Se @c operazione termina correttamente invoca @c alSuccesso sul JavaFX Application Thread
     * passando il valore restituito; se solleva un'eccezione invoca @c inErrore sul medesimo thread.
     *
     * @tparam T Tipo del risultato prodotto dall'operazione.
     *
     * @param[in] operazione Attività da eseguire fuori dal thread dell'interfaccia.
     * @param[in] alSuccesso Callback eseguito sul thread JavaFX in caso di completamento senza errori.
     * @param[in] inErrore Callback eseguito sul thread JavaFX in caso di eccezione sollevata.
     *
     * @pre operazione != null && alSuccesso != null && inErrore != null
     *
     * @post Il thread dell'interfaccia non viene bloccato; esattamente uno tra @c alSuccesso e @c inErrore viene invocato al termine.
     */
    public static <T> void esegui(Callable<T> operazione,
                                  Consumer<T> alSuccesso,
                                  Consumer<Exception> inErrore) {

    }
}