package it.unisa.diem.softeng.aulin.storage;

import static org.junit.Assert.*;
import org.junit.Test;

import java.io.IOException;

public class ArchivioExceptionTest {

    @Test
    public void testArchivioException1() {
        IOException causaOriginaria = new IOException("Permesso negato in scrittura");
        ArchivioException ex = new ArchivioException("Errore durante il salvataggio dell'archivio.", causaOriginaria);

        assertEquals("Errore durante il salvataggio dell'archivio.", ex.getMessage());
        assertSame(causaOriginaria, ex.getCause());
    }

    @Test
    public void testArchivioException2() {
        ArchivioException ex = new ArchivioException("Versione del file di archivio non supportata.", null);

        assertEquals("Versione del file di archivio non supportata.", ex.getMessage());
        assertNull(ex.getCause());
    }

    @Test(expected = ArchivioException.class)
    public void testArchivioException3() throws ArchivioException {
        ArchivioException ex = new ArchivioException("Archivio danneggiato.", new RuntimeException("JSON malformato"));

        assertTrue(ex instanceof Exception);
        throw ex;
    }

    // Verifica che messaggio e causa restino disponibili a chi cattura l'eccezione
    @Test
    public void testArchivioException4(){
        //messaggio e causa restano disponibili a chi cattura l'eccezione
        try {
            throw new ArchivioException("File dell'archivio illeggibile.", new IOException("Formato non valido"));
        } catch (ArchivioException e) {
            assertEquals("File dell'archivio illeggibile.", e.getMessage());
            assertTrue(e.getCause() instanceof IOException);
            assertEquals("Formato non valido", e.getCause().getMessage());
        }
    }
}