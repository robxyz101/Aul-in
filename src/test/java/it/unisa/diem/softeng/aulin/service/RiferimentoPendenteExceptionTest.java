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

public class RiferimentoPendenteExceptionTest {

    private Aula aula1;
    private Aula aula2;
    private Prenotazione lezione;
    private Prenotazione esame;
    private RiferimentoPendenteException eccezione;

    @Before
    public void setUp(){
        Edificio edificio = new Edificio("Edificio C");
        aula1 = new Aula("FSTEC-03PTE015", "Aula 1", edificio, "0", 140);
        aula2 = new Aula("FSTEC-02PTE039", "Aula 2", edificio, "0", 63);
        Docente docente = new Docente("m.rossi@unisa.it", "Mario", "Rossi");
        lezione = new Prenotazione(aula1, docente, TipoAttivita.LEZIONE, "Analisi Matematica I",
                LocalDate.of(2030, 3, 4), LocalTime.of(9, 0), LocalTime.of(11, 0));
        esame = new Prenotazione(aula2, docente, TipoAttivita.ESAME, "Fisica Generale I",
                LocalDate.of(2030, 3, 5), LocalTime.of(10, 0), LocalTime.of(12, 0));
        eccezione = new RiferimentoPendenteException(Arrays.asList(lezione, esame), Arrays.asList(aula1, aula2));
    }

    // ---------------- Costruttore ----------------

    @Test
    public void testRiferimentoPendenteException1(){
        assertEquals("Impossibile completare l'eliminazione: esistono riferimenti pendenti nell'archivio.",
                eccezione.getMessage());
        assertEquals(Arrays.asList(lezione, esame), eccezione.getPrenotazioniCollegate());
        assertEquals(Arrays.asList(aula1, aula2), eccezione.getAuleCollegate());
    }

    @Test
    public void testRiferimentoPendenteException2(){
        //cancellazione di un docente o di un'aula: solo prenotazioni collegate
        RiferimentoPendenteException soloPrenotazioni = new RiferimentoPendenteException(Arrays.asList(lezione), null);
        assertEquals(Arrays.asList(lezione), soloPrenotazioni.getPrenotazioniCollegate());
        assertTrue(soloPrenotazioni.getAuleCollegate().isEmpty());
    }

    @Test
    public void testRiferimentoPendenteException3(){
        //cancellazione di un edificio: solo aule collegate
        RiferimentoPendenteException soloAule = new RiferimentoPendenteException(null, Arrays.asList(aula1));
        assertTrue(soloAule.getPrenotazioniCollegate().isEmpty());
        assertEquals(Arrays.asList(aula1), soloAule.getAuleCollegate());
    }

    @Test
    public void testRiferimentoPendenteException4(){
        //eccezione controllata: chi chiama deve gestirla o dichiararla
        assertTrue(eccezione instanceof Exception);
        assertFalse(RuntimeException.class.isAssignableFrom(RiferimentoPendenteException.class));
    }

    // ---------------- getPrenotazioniCollegate ----------------

    @Test
    public void testGetPrenotazioniCollegate1(){
        //modificare la lista passata al costruttore non altera l'eccezione
        List<Prenotazione> prenotazioni = new ArrayList<>(Arrays.asList(lezione));
        RiferimentoPendenteException copia = new RiferimentoPendenteException(prenotazioni, null);
        prenotazioni.add(esame);

        assertEquals(Arrays.asList(lezione), copia.getPrenotazioniCollegate());
    }

    @Test(expected = UnsupportedOperationException.class)
    public void testGetPrenotazioniCollegate2(){
        eccezione.getPrenotazioniCollegate().add(lezione);
    }

    // ---------------- getAuleCollegate ----------------

    @Test
    public void testGetAuleCollegate1(){
        //modificare la lista passata al costruttore non altera l'eccezione
        List<Aula> aule = new ArrayList<>(Arrays.asList(aula1));
        RiferimentoPendenteException copia = new RiferimentoPendenteException(null, aule);
        aule.add(aula2);

        assertEquals(Arrays.asList(aula1), copia.getAuleCollegate());
    }

    @Test(expected = UnsupportedOperationException.class)
    public void testGetAuleCollegate2(){
        eccezione.getAuleCollegate().remove(aula1);
    }
}
