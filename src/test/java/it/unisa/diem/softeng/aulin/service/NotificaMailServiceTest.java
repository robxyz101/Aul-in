package it.unisa.diem.softeng.aulin.service;

import static org.junit.Assert.*;

import it.unisa.diem.softeng.aulin.model.Aula;
import it.unisa.diem.softeng.aulin.model.Docente;
import it.unisa.diem.softeng.aulin.model.Edificio;
import it.unisa.diem.softeng.aulin.model.Prenotazione;
import it.unisa.diem.softeng.aulin.model.TipoAttivita;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collections;
import java.util.List;
import org.junit.Before;
import org.junit.Test;

public class NotificaMailServiceTest {

    private static final String MITTENTE = "Aul-In <noreply@aulin.unisa.it>";
    private static final LocalDate DATA = LocalDate.of(2030, 3, 4);
    private static final LocalTime NOVE = LocalTime.of(9, 0);
    private static final LocalTime UNDICI = LocalTime.of(11, 0);

    private ArchivioMemoria archivio;
    private NotificaMailService service;
    private List<Prenotazione> prenotazioni;

    @Before
    public void setUp(){
        Edificio f4 = new Edificio("Edificio F4");
        Aula a1 = new Aula("A1", "Aula Alfa", f4, "1", 60);
        Docente bianchi = new Docente("laura.bianchi@unisa.it", "Laura", "Bianchi");

        archivio = new ArchivioMemoria();
        service = new NotificaMailService(archivio, MITTENTE);
        prenotazioni = Collections.singletonList(
                new Prenotazione(a1, bianchi, TipoAttivita.LEZIONE, "IS", DATA, NOVE, UNDICI));
    }

    // ---------------- inviaConferma ----------------

    @Test
    public void testInviaConferma1(){
        //con notifiche disattivate non viene contattato il server SMTP
        archivio.getImpostazioni().setNotificheAttive(false);
        assertEquals(EsitoInvio.NON_ATTIVO, service.inviaConferma(prenotazioni));
    }

    @Test
    public void testInviaConferma2(){
        //senza prenotazioni da notificare non viene effettuato alcun invio
        assertEquals(EsitoInvio.NON_ATTIVO, service.inviaConferma(Collections.emptyList()));
    }

    // ---------------- inviaModifica ----------------

    @Test
    public void testInviaModifica1(){
        archivio.getImpostazioni().setNotificheAttive(false);
        assertEquals(EsitoInvio.NON_ATTIVO, service.inviaModifica(prenotazioni));
    }

    @Test
    public void testInviaModifica2(){
        assertEquals(EsitoInvio.NON_ATTIVO, service.inviaModifica(Collections.emptyList()));
    }

    // ---------------- inviaCancellazione ----------------

    @Test
    public void testInviaCancellazione1(){
        archivio.getImpostazioni().setNotificheAttive(false);
        assertEquals(EsitoInvio.NON_ATTIVO, service.inviaCancellazione(prenotazioni));
    }

    @Test
    public void testInviaCancellazione2(){
        assertEquals(EsitoInvio.NON_ATTIVO, service.inviaCancellazione(Collections.emptyList()));
    }

    // ---------------- reinviaNotifica ----------------

    @Test
    public void testReinviaNotifica1(){
        //senza notifiche pendenti da reinviare restituisce NON_ATTIVO
        assertEquals(EsitoInvio.NON_ATTIVO, service.reinviaNotifica());
    }
}