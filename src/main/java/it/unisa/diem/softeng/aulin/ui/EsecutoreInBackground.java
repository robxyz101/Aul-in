package it.unisa.diem.softeng.aulin.ui;

import java.util.concurrent.Callable;
import java.util.function.Consumer;
import javafx.concurrent.Task;

/**
 * @brief Classe di utilità priva di stato per l'esecuzione asincrona delle operazioni applicative.
 *
 * Esegue le operazioni potenzialmente lente (salvataggio su archivio e invio di notifiche SMTP)
 * su un thread in background, consegnando poi il risultato o l'eccezione sul JavaFX Application Thread
 * così da non bloccare mai l'interfaccia utente.
 *
 * @see PrenotazioniController
 */
public final class EsecutoreInBackground {

    /**
     * @brief Costruttore privato per impedire l'istanziazione della classe di utilità.
     */
    private EsecutoreInBackground() {
        throw new AssertionError("Classe non istanziabile");   //la classe deve esporre solo un metodo statico, quindi crearne istanze non avrebbe senso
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
    public static <T> void esegui(Callable<T> operazione, Consumer<T> alSuccesso, Consumer<Exception> inErrore) {
        
        /*Il Task incapsula il lavoro da svolgere in background. Si usa Callable e non Runnable perchè 
          l'operazione deve poter restituire un risultato e lanciare checked Exception, come la IOException.
          Ogni chiamata crea un nuovo Task.
        */
        Task<T> attivita = new Task<T>(){
            @Override   
            protected T call() throws Exception { 
                return operazione.call();
            }
        };
        
        //JavaFX Application Thread esegue questo gestore quando call() termina senza eccezioni
        attivita.setOnSucceeded(evento -> alSuccesso.accept(attivita.getValue()));
        
        //JavaFX Application Thread esegue questo gestore quando call() lancia un'eccezione        
        attivita.setOnFailed(evento -> {
            Throwable errore = attivita.getException();
            
            /*Se il throwable è un'exception, viene passato così com'è.
              Altrimenti (ad esempio un Error) viene wrappato in una nuova Exception, che conserva l'originale come causa
            */
            Exception eccezione = errore instanceof Exception ? (Exception) errore : new Exception(errore);
            inErrore.accept(eccezione);
        });
        
        //Task implementa Runnable, quindi può essere eseguito da un normale thread.
        Thread thread = new Thread(attivita, "aulin-esecutore");
        
        /*Con il daemon, se l'utente chiude l'applicazione mentre un'operazione è in corso,
          la JVM può terminare senza aspettarla: un invio al server SMTP lento o bloccato
          non tiene aperto il processo dopo la chiusura della finestra.
          Inoltre l'archivio non rischia di corrompersi: ArchivioFile scrive su un file temporaneo
          e lo sostituisce all'originale solo a scrittura completata
        */
        thread.setDaemon(true);
        
        //Avvio del nuovo flusso di esecuzione. Il chiamante (uno dei controller) non resterà bloccato e l'esito arriverà tramite uno dei due callback
        thread.start();
    }
}