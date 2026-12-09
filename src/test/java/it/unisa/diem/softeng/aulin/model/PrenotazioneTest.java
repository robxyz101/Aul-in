package it.unisa.diem.softeng.aulin.model;

import static org.junit.Assert.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;
import org.junit.Before;
import org.junit.Test;

public class PrenotazioneTest {

    private static final LocalDate DATA = LocalDate.of(2027, 3, 1);
    private static final LocalTime NOVE = LocalTime.of(9, 0);
    private static final LocalTime UNDICI = LocalTime.of(11, 0);

    private Aula a1;
    private Aula b2;
    private Docente rossi;
    private Docente bianchi;

    @Before
    public void setUp(){
        Edificio f4 = new Edificio("Edificio F4");
        a1 = new Aula("A1", "Aula Alfa", f4, "1", 60);
        b2 = new Aula("B2", "Aula Beta", f4, "1", 90);
        rossi = new Docente("mario.rossi@unisa.it", "Mario", "Rossi");
        bianchi = new Docente("laura.bianchi@unisa.it", "Laura", "Bianchi");
    }

    /** Prenotazione singola valida, A1 / Rossi, 9-11: punto di partenza dei test. */
    private Prenotazione singola(){
        return new Prenotazione(a1, rossi, TipoAttivita.LEZIONE, "Ingegneria del Software", DATA, NOVE, UNDICI);
    }

    /** Prenotazione con stessa data e orari dati, usata nei test di siSovrapponeA. */
    private Prenotazione inFascia(LocalDate data, LocalTime inizio, LocalTime fine){
        return new Prenotazione(b2, bianchi, TipoAttivita.ESAME, "Basi di Dati", data, inizio, fine);
    }

    // ---------------- Costruttori ----------------

    @Test
    public void testPrenotazione1(){
        Prenotazione p = singola();
        assertSame(a1, p.getAula());
        assertSame(rossi, p.getDocente());
        assertEquals(TipoAttivita.LEZIONE, p.getTipologia());
        assertEquals("Ingegneria del Software", p.getDenominazione());
        assertEquals(DATA, p.getData());
        assertEquals(NOVE, p.getOrarioInizio());
        assertEquals(UNDICI, p.getOrarioFine());
        assertNull(p.getIdSerie());
        assertFalse(p.isRicorrente());
    }

    @Test
    public void testPrenotazione2(){
        Prenotazione p = singola();
        assertNotNull(p.getId());
        UUID.fromString(p.getId());     //lancia IllegalArgumentException se l'id non è un UUID
    }

    @Test
    public void testPrenotazione3(){
        Prenotazione p1 = singola();
        Prenotazione p2 = singola();
        assertNotEquals(p1.getId(), p2.getId());
    }

    @Test
    public void testPrenotazione4(){
        Prenotazione p = new Prenotazione(a1, rossi, TipoAttivita.LEZIONE, "  Ingegneria del Software ",
                DATA, NOVE, UNDICI);
        assertEquals("Ingegneria del Software", p.getDenominazione());
    }

    @Test
    public void testPrenotazione5(){
        Prenotazione p = new Prenotazione(a1, rossi, TipoAttivita.LEZIONE, "IS", DATA, NOVE, UNDICI, "serie-1");
        assertEquals("serie-1", p.getIdSerie());
        assertTrue(p.isRicorrente());
        assertNotNull(p.getId());
    }

    @Test
    public void testPrenotazione6(){
        Prenotazione p = new Prenotazione("id-1", a1, rossi, TipoAttivita.LEZIONE, "IS", DATA, NOVE, UNDICI);
        assertEquals("id-1", p.getId());
        assertNull(p.getIdSerie());
        assertFalse(p.isRicorrente());
    }

    @Test
    public void testPrenotazione7(){
        Prenotazione p = new Prenotazione("id-1", a1, rossi, TipoAttivita.LEZIONE, "IS", DATA, NOVE, UNDICI, "serie-1");
        assertEquals("id-1", p.getId());
        assertEquals("serie-1", p.getIdSerie());
        assertTrue(p.isRicorrente());
    }

    @Test
    public void testPrenotazione8(){
        Prenotazione p = new Prenotazione("id-1", a1, rossi, TipoAttivita.LEZIONE, "IS", DATA, NOVE, UNDICI, "   ");
        assertNull(p.getIdSerie());
        assertFalse(p.isRicorrente());
    }

    @Test(expected = ValidazioneException.class)
    public void testPrenotazione9(){
        new Prenotazione(null, a1, rossi, TipoAttivita.LEZIONE, "IS", DATA, NOVE, UNDICI);
    }

    @Test(expected = ValidazioneException.class)
    public void testPrenotazione10(){
        new Prenotazione("  ", a1, rossi, TipoAttivita.LEZIONE, "IS", DATA, NOVE, UNDICI);
    }

    @Test(expected = ValidazioneException.class)
    public void testPrenotazione11(){
        new Prenotazione(null, rossi, TipoAttivita.LEZIONE, "IS", DATA, NOVE, UNDICI);
    }

    @Test(expected = ValidazioneException.class)
    public void testPrenotazione12(){
        new Prenotazione(a1, null, TipoAttivita.LEZIONE, "IS", DATA, NOVE, UNDICI);
    }

    @Test(expected = ValidazioneException.class)
    public void testPrenotazione13(){
        new Prenotazione(a1, rossi, null, "IS", DATA, NOVE, UNDICI);
    }

    @Test(expected = ValidazioneException.class)
    public void testPrenotazione14(){
        new Prenotazione(a1, rossi, TipoAttivita.LEZIONE, "   ", DATA, NOVE, UNDICI);
    }

    @Test(expected = ValidazioneException.class)
    public void testPrenotazione15(){
        new Prenotazione(a1, rossi, TipoAttivita.LEZIONE, null, DATA, NOVE, UNDICI);
    }

    @Test(expected = ValidazioneException.class)
    public void testPrenotazione16(){
        new Prenotazione(a1, rossi, TipoAttivita.LEZIONE, "IS", null, NOVE, UNDICI);
    }

    @Test(expected = ValidazioneException.class)
    public void testPrenotazione17(){
        new Prenotazione(a1, rossi, TipoAttivita.LEZIONE, "IS", DATA, null, UNDICI);
    }

    @Test(expected = ValidazioneException.class)
    public void testPrenotazione18(){
        new Prenotazione(a1, rossi, TipoAttivita.LEZIONE, "IS", DATA, NOVE, null);
    }

    @Test(expected = ValidazioneException.class)
    public void testPrenotazione19(){
        new Prenotazione(a1, rossi, TipoAttivita.LEZIONE, "IS", DATA, UNDICI, NOVE);
    }

    @Test(expected = ValidazioneException.class)
    public void testPrenotazione20(){
        new Prenotazione(a1, rossi, TipoAttivita.LEZIONE, "IS", DATA, NOVE, NOVE);     //durata zero
    }

    @Test
    public void testPrenotazione21(){
        //il campo segnalato permette all'interfaccia di evidenziare il controllo giusto
        try {
            new Prenotazione(a1, rossi, TipoAttivita.LEZIONE, "IS", DATA, UNDICI, NOVE);
            fail();
        } catch (ValidazioneException e) {
            assertEquals("orarioFine", e.getCampo());
        }
        try {
            new Prenotazione(a1, null, TipoAttivita.LEZIONE, "IS", DATA, NOVE, UNDICI);
            fail();
        } catch (ValidazioneException e) {
            assertEquals("docente", e.getCampo());
        }
    }

    // ---------------- modifica ----------------

    @Test
    public void testModifica1(){
        Prenotazione p = singola();
        LocalDate nuovaData = DATA.plusDays(2);
        p.modifica(b2, bianchi, TipoAttivita.SEMINARIO, "Seminario", nuovaData, LocalTime.of(14, 0), LocalTime.of(16, 0));
        assertSame(b2, p.getAula());
        assertSame(bianchi, p.getDocente());
        assertEquals(TipoAttivita.SEMINARIO, p.getTipologia());
        assertEquals("Seminario", p.getDenominazione());
        assertEquals(nuovaData, p.getData());
        assertEquals(LocalTime.of(14, 0), p.getOrarioInizio());
        assertEquals(LocalTime.of(16, 0), p.getOrarioFine());
    }

    @Test
    public void testModifica2(){
        Prenotazione p = new Prenotazione("id-1", a1, rossi, TipoAttivita.LEZIONE, "IS", DATA, NOVE, UNDICI, "serie-1");
        p.modifica(b2, bianchi, TipoAttivita.ESAME, "BD", DATA, NOVE, UNDICI);
        assertEquals("id-1", p.getId());
        assertEquals("serie-1", p.getIdSerie());
    }

    @Test
    public void testModifica3(){
        Prenotazione p = singola();
        p.modifica(a1, rossi, TipoAttivita.LEZIONE, " Fisica ", DATA, NOVE, UNDICI);
        assertEquals("Fisica", p.getDenominazione());
    }

    @Test(expected = ValidazioneException.class)
    public void testModifica4(){
        Prenotazione p = singola();
        p.modifica(a1, rossi, TipoAttivita.LEZIONE, "IS", DATA, UNDICI, NOVE);
    }

    @Test
    public void testModifica5(){
        //dati non validi: l'oggetto deve restare invariato, anche nei campi validi passati insieme
        Prenotazione p = singola();
        try {
            p.modifica(b2, bianchi, TipoAttivita.ESAME, "", DATA.plusDays(1), LocalTime.of(14, 0), LocalTime.of(16, 0));
            fail();
        } catch (ValidazioneException e) {
            assertEquals("denominazione", e.getCampo());
        }
        assertSame(a1, p.getAula());
        assertSame(rossi, p.getDocente());
        assertEquals(TipoAttivita.LEZIONE, p.getTipologia());
        assertEquals("Ingegneria del Software", p.getDenominazione());
        assertEquals(DATA, p.getData());
        assertEquals(NOVE, p.getOrarioInizio());
        assertEquals(UNDICI, p.getOrarioFine());
    }

    // ---------------- isRicorrente ----------------

    @Test
    public void testIsRicorrente1(){
        assertFalse(singola().isRicorrente());
    }

    @Test
    public void testIsRicorrente2(){
        Prenotazione p = new Prenotazione(a1, rossi, TipoAttivita.LEZIONE, "IS", DATA, NOVE, UNDICI, "serie-1");
        assertTrue(p.isRicorrente());
    }

    // ---------------- siSovrapponeA ----------------

    @Test
    public void testSiSovrapponeA1(){
        //intersezione parziale (10-12 con 9-11)
        Prenotazione p = singola();
        Prenotazione q = inFascia(DATA, LocalTime.of(10, 0), LocalTime.of(12, 0));
        assertTrue(p.siSovrapponeA(q));
        assertTrue(q.siSovrapponeA(p));     //la relazione è simmetrica
    }

    @Test
    public void testSiSovrapponeA2(){
        //una fascia contenuta nell'altra
        Prenotazione p = singola();
        Prenotazione q = inFascia(DATA, LocalTime.of(9, 30), LocalTime.of(10, 0));
        assertTrue(p.siSovrapponeA(q));
        assertTrue(q.siSovrapponeA(p));
    }

    @Test
    public void testSiSovrapponeA3(){
        //stessi orari
        assertTrue(singola().siSovrapponeA(inFascia(DATA, NOVE, UNDICI)));
    }

    @Test
    public void testSiSovrapponeA4(){
        //fasce contigue: la fine dell'una coincide con l'inizio dell'altra (SRS 1.4)
        Prenotazione p = singola();
        Prenotazione q = inFascia(DATA, UNDICI, LocalTime.of(13, 0));
        assertFalse(p.siSovrapponeA(q));
        assertFalse(q.siSovrapponeA(p));
    }

    @Test
    public void testSiSovrapponeA5(){
        //fasce disgiunte nello stesso giorno
        assertFalse(singola().siSovrapponeA(inFascia(DATA, LocalTime.of(14, 0), LocalTime.of(16, 0))));
    }

    @Test
    public void testSiSovrapponeA6(){
        //stessi orari in un giorno diverso
        assertFalse(singola().siSovrapponeA(inFascia(DATA.plusDays(1), NOVE, UNDICI)));
    }

    @Test
    public void testSiSovrapponeA7(){
        //siSovrapponeA confronta solo data e orari: aula e docente sono controllati da PrenotazioneService
        Prenotazione p = singola();
        Prenotazione q = new Prenotazione(b2, bianchi, TipoAttivita.ESAME, "BD", DATA, NOVE, UNDICI);
        assertTrue(p.siSovrapponeA(q));
    }

    // ---------------- equals e hashCode ----------------

    @Test
    public void testEquals1(){
        Prenotazione p = singola();
        assertTrue(p.equals(p));
    }

    @Test
    public void testEquals2(){
        //stesso id, dati diversi: è la stessa prenotazione (es. prima e dopo una modifica)
        Prenotazione p1 = new Prenotazione("id-1", a1, rossi, TipoAttivita.LEZIONE, "IS", DATA, NOVE, UNDICI);
        Prenotazione p2 = new Prenotazione("id-1", b2, bianchi, TipoAttivita.ESAME, "BD", DATA.plusDays(1), NOVE, UNDICI);
        assertTrue(p1.equals(p2));
        assertTrue(p2.equals(p1));
    }

    @Test
    public void testEquals3(){
        //stessi dati, id diversi: sono due prenotazioni distinte
        assertFalse(singola().equals(singola()));
    }

    @Test
    public void testEquals4(){
        assertFalse(singola().equals(null));
    }

    @Test
    public void testEquals5(){
        assertFalse(singola().equals("Ingegneria del Software"));
    }

    @Test
    public void testHashCode1(){
        Prenotazione p1 = new Prenotazione("id-1", a1, rossi, TipoAttivita.LEZIONE, "IS", DATA, NOVE, UNDICI);
        Prenotazione p2 = new Prenotazione("id-1", b2, bianchi, TipoAttivita.ESAME, "BD", DATA, NOVE, UNDICI);
        assertEquals(p1.hashCode(), p2.hashCode());
    }

    @Test
    public void testHashCode2(){
        //l'hashCode non cambia dopo una modifica, così la prenotazione resta trovabile in un HashSet
        Prenotazione p = singola();
        int prima = p.hashCode();
        p.modifica(b2, bianchi, TipoAttivita.ESAME, "BD", DATA.plusDays(3), LocalTime.of(14, 0), LocalTime.of(15, 0));
        assertEquals(prima, p.hashCode());
    }
}
