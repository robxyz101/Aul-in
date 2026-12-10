package it.unisa.diem.softeng.aulin.service;

import static org.junit.Assert.*;

import it.unisa.diem.softeng.aulin.model.Prenotazione;

import java.util.Collections;
import java.util.List;
import org.junit.Before;
import org.junit.Test;

public class NotificaNullServiceTest {

    private static final List<Prenotazione> NESSUNA = Collections.emptyList();

    private NotificaNullService service;

    @Before
    public void setUp(){
        service = new NotificaNullService();
    }

    // ---------------- inviaConferma ----------------

    @Test
    public void testInviaConferma1(){
        //nessun invio effettuato: restituisce sempre NON_ATTIVO
        assertEquals(EsitoInvio.NON_ATTIVO, service.inviaConferma(NESSUNA));
    }

    // ---------------- inviaModifica ----------------

    @Test
    public void testInviaModifica1(){
        assertEquals(EsitoInvio.NON_ATTIVO, service.inviaModifica(NESSUNA));
    }

    // ---------------- inviaCancellazione ----------------

    @Test
    public void testInviaCancellazione1(){
        assertEquals(EsitoInvio.NON_ATTIVO, service.inviaCancellazione(NESSUNA));
    }

    // ---------------- reinviaNotifica ----------------

    @Test
    public void testReinviaNotifica1(){
        assertEquals(EsitoInvio.NON_ATTIVO, service.reinviaNotifica());
    }

    // ---------------- EsitoInvio ----------------

    @Test
    public void testEsitoInvio1(){
        assertEquals(3, EsitoInvio.values().length);
    }
}