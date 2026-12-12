package it.unisa.diem.softeng.aulin.service;

import it.unisa.diem.softeng.aulin.model.Aula;
import it.unisa.diem.softeng.aulin.model.Docente;
import it.unisa.diem.softeng.aulin.model.Edificio;
import it.unisa.diem.softeng.aulin.model.Prenotazione;
import it.unisa.diem.softeng.aulin.model.TipoAttivita;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.*;

import org.junit.Before;
import org.junit.Test;

public class SovrapposizioneExceptionTest {

    private Prenotazione lezione;
    private Prenotazione esame;
    private SovrapposizioneException eccezione;

    @Before
    public void setUp(){
        Aula aula = new Aula("FSTEC-03PTE015", "Aula 1", new Edificio("Edificio C"), "0", 140);
        Docente docente = new Docente("m.rossi@unisa.it", "Mario", "Rossi");
        lezione = new Prenotazione(aula, docente, TipoAttivita.LEZIONE, "Analisi Matematica I",
                LocalDate.of(2030, 3, 4), LocalTime.of(9, 0), LocalTime.of(11, 0));
        esame = new Prenotazione(aula, docente, TipoAttivita.ESAME, "Fisica Generale I",
                LocalDate.of(2030, 3, 4), LocalTime.of(10, 0), LocalTime.of(12, 0));
        eccezione = new SovrapposizioneException(Arrays.asList(lezione, esame));
    }

    // ---------------- Costruttore ----------------

    @Test
    public void testSovrapposizioneException1(){
        assertEquals("Rilevata sovrapposizione con una o più prenotazioni esistenti.", eccezione.getMessage());
    }

    @Test
    public void testSovrapposizioneException2(){
        //i conflitti sono restituiti nell'ordine in cui sono stati forniti
        assertEquals(Arrays.asList(lezione, esame), eccezione.getConflitti());
    }

    @Test
    public void testSovrapposizioneException3(){
        //eccezione controllata: chi chiama deve gestirla o dichiararla
        assertTrue(eccezione instanceof Exception);
        assertFalse(RuntimeException.class.isAssignableFrom(SovrapposizioneException.class));
    }

    // ---------------- getConflitti ----------------

    @Test
    public void testGetConflitti1(){
        //modificare la lista passata al costruttore non altera l'eccezione
        List<Prenotazione> conflitti = new ArrayList<>(Arrays.asList(lezione));
        SovrapposizioneException copia = new SovrapposizioneException(conflitti);
        conflitti.add(esame);
        conflitti.remove(lezione);

        assertEquals(1, copia.getConflitti().size());
        assertSame(lezione, copia.getConflitti().get(0));
    }

    @Test(expected = UnsupportedOperationException.class)
    public void testGetConflitti2(){
        eccezione.getConflitti().add(lezione);
    }

    @Test(expected = UnsupportedOperationException.class)
    public void testGetConflitti3(){
        eccezione.getConflitti().clear();
    }
}
