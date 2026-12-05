package it.unisa.diem.softeng.aulin.ui;

import it.unisa.diem.softeng.aulin.service.AulaService;
import it.unisa.diem.softeng.aulin.service.DocenteService;
import it.unisa.diem.softeng.aulin.service.EdificioService;
import it.unisa.diem.softeng.aulin.service.ImpostazioniService;
import it.unisa.diem.softeng.aulin.service.PrenotazioneService;
import it.unisa.diem.softeng.aulin.service.RicercaService;

/**
 * @brief Contenitore immutabile dei servizi applicativi creati all'avvio.
 *
 * Raggruppa i servizi istanziati da @c Main e li trasporta verso @ref AulinApp
 * affinché la controller factory JavaFX possa iniettarli nei singoli controller.
 *
 * @invariant aulaService != null && edificioService != null && docenteService != null
 * @invariant prenotazioneService != null && ricercaService != null && impostazioniService != null
 *
 * @see AulinApp
 */
public class Servizi {
    private final AulaService aulaService;
    private final EdificioService edificioService;
    private final DocenteService docenteService;
    private final PrenotazioneService prenotazioneService;
    private final RicercaService ricercaService;
    private final ImpostazioniService impostazioniService;

    /**
     * @brief Costruisce il contenitore con tutti i servizi applicativi del sistema.
     *
     * @param[in] aulaService Servizio per le operazioni CRUD sulle aule.
     * @param[in] edificioService Servizio per le operazioni CRUD sugli edifici.
     * @param[in] docenteService Servizio per le operazioni CRUD sui docenti.
     * @param[in] prenotazioneService Servizio per le operazioni sulle prenotazioni.
     * @param[in] ricercaService Servizio per ricerche e filtraggi in sola lettura.
     * @param[in] impostazioniService Servizio per impostazioni, backup e importazione archivio.
     *
     * @pre Tutti i parametri sono diversi da @c null.
     *
     * @post Ogni getter restituisce esattamente l'istanza del servizio corrispondente.
     */
    public Servizi(AulaService aulaService,
                   EdificioService edificioService,
                   DocenteService docenteService,
                   PrenotazioneService prenotazioneService,
                   RicercaService ricercaService,
                   ImpostazioniService impostazioniService) {
        this.aulaService = aulaService;
        this.edificioService = edificioService;
        this.docenteService = docenteService;
        this.prenotazioneService = prenotazioneService;
        this.ricercaService = ricercaService;
        this.impostazioniService = impostazioniService;
    }

    /** @brief Restituisce il servizio di gestione delle aule. @return Istanza di @ref AulaService. */
    public AulaService getAulaService() {
        return aulaService;
    }

    /** @brief Restituisce il servizio di gestione degli edifici. @return Istanza di @ref EdificioService. */
    public EdificioService getEdificioService() {
        return edificioService;
    }

    /** @brief Restituisce il servizio di gestione dei docenti. @return Istanza di @ref DocenteService. */
    public DocenteService getDocenteService() {
        return docenteService;
    }

    /** @brief Restituisce il servizio di gestione delle prenotazioni. @return Istanza di @ref PrenotazioneService. */
    public PrenotazioneService getPrenotazioneService() {
        return prenotazioneService;
    }

    /** @brief Restituisce il servizio di ricerca e consultazione. @return Istanza di @ref RicercaService. */
    public RicercaService getRicercaService() {
        return ricercaService;
    }

    /** @brief Restituisce il servizio di gestione delle impostazioni e dell'archivio. @return Istanza di @ref ImpostazioniService. */
    public ImpostazioniService getImpostazioniService() {
        return impostazioniService;
    }
}