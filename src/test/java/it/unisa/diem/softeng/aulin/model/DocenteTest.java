/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package it.unisa.diem.softeng.aulin.model;

import static org.junit.Assert.*;
import org.junit.Test;

public class DocenteTest {

    @Test
    public void testDocente1() {
        Docente d = new Docente("m.rossi@unisa.it", "Mario", "Rossi");
        assertEquals("m.rossi@unisa.it", d.getMail());
        assertEquals("Mario", d.getNome());
        assertEquals("Rossi", d.getCognome());
    }

    @Test
    public void testDocente2() {
        Docente d = new Docente("  M.ROSSI@UNISA.IT  ", "  Mario  ", "  Rossi  ");
        assertEquals("m.rossi@unisa.it", d.getMail());
        assertEquals("Mario", d.getNome());
        assertEquals("Rossi", d.getCognome());
    }

    @Test(expected = ValidazioneException.class)            // Formato mail non valido
    public void testDocente3() {
        new Docente("m.rossi.unisa.it", "Mario", "Rossi");
    }

    @Test(expected = ValidazioneException.class)            // Mail null
    public void testDocente4() {
        new Docente(null, "Mario", "Rossi");
    }

    @Test(expected = ValidazioneException.class)            // Stringa mail vuota
    public void testDocente5() {
        new Docente("   ", "Mario", "Rossi");
    }

    @Test(expected = ValidazioneException.class)            // Nome null
    public void testDocente6() {
        new Docente("m.rossi@unisa.it", null, "Rossi");
    }

    @Test(expected = ValidazioneException.class)            // Stringa nome vuota
    public void testDocente7() {
        new Docente("m.rossi@unisa.it", "   ", "Rossi");
    }

    @Test(expected = ValidazioneException.class)            // Cognome null
    public void testDocente8() {
        new Docente("m.rossi@unisa.it", "Mario", null);
    }

    @Test(expected = ValidazioneException.class)            // Stringa cognome vuota
    public void testDocente9() {
        new Docente("m.rossi@unisa.it", "Mario", "  ");
    }

    @Test
    public void testModifica1() {
        Docente d = new Docente("m.rossi@unisa.it", "Mario", "Rossi");
        d.modifica("  L.BIANCHI@UNISA.IT ", " Luigi ", " Bianchi ");
        assertEquals("l.bianchi@unisa.it", d.getMail());
        assertEquals("Luigi", d.getNome());
        assertEquals("Bianchi", d.getCognome());
    }

    @Test(expected = ValidazioneException.class)            // Modifica con formato mail non valido
    public void testModifica2() {
        Docente d = new Docente("m.rossi@unisa.it", "Mario", "Rossi");
        d.modifica("m.rossi@", "Mario", "Rossi");
    }

    @Test(expected = ValidazioneException.class)            // Modifica con stringa mail vuota
    public void testModifica3() {
        Docente d = new Docente("m.rossi@unisa.it", "Mario", "Rossi");
        d.modifica("", "Mario", "Rossi");
    }

    @Test(expected = ValidazioneException.class)            // Modifica con stringa nome null
    public void testModifica4() {
        Docente d = new Docente("m.rossi@unisa.it", "Mario", "Rossi");
        d.modifica("m.rossi@unisa.it", null, "Rossi");
    }

    @Test(expected = ValidazioneException.class)            // Modifica con stringa nome vuota
    public void testModifica5() {
        Docente d = new Docente("m.rossi@unisa.it", "Mario", "Rossi");
        d.modifica("m.rossi@unisa.it", "   ", "Rossi");
    }

    @Test(expected = ValidazioneException.class)            // Modifica con stringa cognome null
    public void testModifica6() {
        Docente d = new Docente("m.rossi@unisa.it", "Mario", "Rossi");
        d.modifica("m.rossi@unisa.it", "Mario", null);
    }

    @Test(expected = ValidazioneException.class)            // Modifica con stringa cognome vuota
    public void testModifica7() {
        Docente d = new Docente("m.rossi@unisa.it", "Mario", "Rossi");
        d.modifica("m.rossi@unisa.it", "Mario", "");
    }

    @Test
    public void testEquals1() {
        Docente d1 = new Docente("m.rossi@unisa.it", "Mario", "Rossi");
        Docente d2 = new Docente("m.rossi@unisa.it", "Marco", "Verdi");
        assertTrue(d1.equals(d2));
    }

    @Test
    public void testEquals2() {
        Docente d1 = new Docente("m.rossi@unisa.it", "Mario", "Rossi");
        Docente d2 = new Docente(" M.ROSSI@UNISA.IT ", "Mario", "Rossi");
        assertTrue(d1.equals(d2));
    }

    @Test
    public void testEquals3() {
        Docente d1 = new Docente("m.rossi@unisa.it", "Mario", "Rossi");
        Docente d2 = new Docente("l.bianchi@unisa.it", "Mario", "Rossi");
        assertFalse(d1.equals(d2));
    }

    @Test
    public void testEquals4() {
        Docente d1 = new Docente("m.rossi@unisa.it", "Mario", "Rossi");
        assertFalse(d1.equals(null));
    }

    @Test
    public void testHashCode1() {
        Docente d1 = new Docente("m.rossi@unisa.it", "Mario", "Rossi");
        Docente d2 = new Docente("M.ROSSI@UNISA.IT", "Luigi", "Bianchi");
        assertEquals(d1.hashCode(), d2.hashCode());
    }

    @Test
    public void testToString1() {
        Docente d = new Docente("m.rossi@unisa.it", "Mario", "Rossi");
        assertEquals("Rossi Mario", d.toString());
    }

}