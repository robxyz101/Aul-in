package it.unisa.diem.softeng.aulin.model;

import static org.junit.Assert.*;
import org.junit.Test;

public class ValidazioneExceptionTest {

    @Test
    public void testValidazioneException1() {
        ValidazioneException ex = new ValidazioneException("codice", "Il codice dell'aula non è valido.");

        assertEquals("codice", ex.getCampo());
        assertEquals("Il codice dell'aula non è valido.", ex.getMessage());
        assertNull(ex.getCause());
    }

    // Verifica la natura di RuntimeException (non controllata) e la corretta propagazione
    @Test(expected = ValidazioneException.class)
    public void testValidazioneException2() {
        ValidazioneException ex = new ValidazioneException("capienza", "La capienza deve essere maggiore di zero.");

        assertTrue(ex instanceof RuntimeException);
        throw ex;
    }

    @Test
    public void testGetCampo1() {
        ValidazioneException ex = new ValidazioneException("email", "Formato e-mail non valido.");

        assertEquals("email", ex.getCampo());
    }

    // Verifica che campo e messaggio restino disponibili a chi cattura l'eccezione
    @Test
    public void testGetCampo2(){
        try {
            throw new ValidazioneException("orarioFine", "L'ora di fine deve essere successiva all'ora di inizio.");
        } catch (ValidazioneException e) {
            assertEquals("orarioFine", e.getCampo());
            assertEquals("L'ora di fine deve essere successiva all'ora di inizio.", e.getMessage());
        }
    }
}