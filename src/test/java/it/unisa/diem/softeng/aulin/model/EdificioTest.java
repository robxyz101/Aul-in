package it.unisa.diem.softeng.aulin.model;

import static org.junit.Assert.*;
import org.junit.Test;

public class EdificioTest {

    @Test
    public void testEdificio1(){                        
        Edificio e = new Edificio("E2");
        assertEquals("E2", e.getNome());
    }

    @Test 
    public void testEdificio2(){
        Edificio e = new Edificio(" Edificio F4 ");
        assertEquals("Edificio F4", e.getNome());
    }

    @Test(expected = ValidazioneException.class)
    public void testEdificio3(){
        new Edificio("   ");
    }

    @Test(expected = ValidazioneException.class)
    public void testEdificio4(){
        new Edificio(null);
    }

    @Test
    public void testSetNome1(){
        Edificio e = new Edificio("B2");
        e.setNome("B4");
        assertEquals("B4", e.getNome());
    }

    @Test
    public void testSetNome2(){
        Edificio e = new Edificio("B2");
        e.setNome(" Edificio B4 ");
        assertEquals("Edificio B4", e.getNome());
    }

    @Test(expected = ValidazioneException.class)
    public void testSetNome3(){
        Edificio e = new Edificio("B2");
        e.setNome(" ");
    }

    @Test(expected = ValidazioneException.class)
    public void testSetNome4(){
        Edificio e = new Edificio("B2");
        e.setNome(null);
    }

    @Test
    public void testEquals1(){
        Edificio e1 = new Edificio("E1");
        Edificio e2 = new Edificio("E1");
        assertTrue(e1.equals(e2));
    }

    @Test
    public void testEquals2(){
        Edificio e1 = new Edificio("D");
        Edificio e2 = new Edificio(" d");
        assertTrue(e1.equals(e2));
    }

    @Test 
    public void testEquals3(){
        Edificio e1 = new Edificio("F2");
        Edificio e2 = new Edificio("F3");
        assertFalse(e1.equals(e2));
    }

    @Test 
    public void testEquals4(){
        Edificio e1 = new Edificio("F4");
        assertFalse(e1.equals(null));
    }

    @Test 
    public void testHashCode1(){
        Edificio e1 = new Edificio("C");
        Edificio e2 = new Edificio("c");
        assertEquals(e1.hashCode(), e2.hashCode());
    }

    @Test 
    public void testToString1(){
        Edificio e = new Edificio("Edificio F1");
        assertEquals(e.toString(), "Edificio F1");
    }
}