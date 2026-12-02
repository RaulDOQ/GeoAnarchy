package me.rauldoq.geoAnarchy.game;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StoreDeliveryTest {

    @Test
    void ourStoreCommandsGetTheDeliveryIdOnce() {
        assertEquals("darvip Ana ultra 1 cc7", StoreDelivery.withId("darvip Ana ultra 1", "cc7"));
        assertEquals("darvip Ana ultra 1 cc7", StoreDelivery.withId(" darvip Ana ultra 1 ", "cc7"));
        assertEquals("geoultra skin dar Ana silvestre tudo cc7",
                StoreDelivery.withId("geoultra skin dar Ana silvestre tudo", "cc7"));
        assertEquals("geoultra tag dar Ana Rei cc7", StoreDelivery.withId("geoultra tag dar Ana Rei", "cc7"));
        assertEquals("/darvip Ana ultra 1 cc7", StoreDelivery.withId("/darvip Ana ultra 1", "cc7"));

        // already with an ID: left alone, so a delivery sent again keeps its first ID
        assertEquals("darvip Ana ultra 1 cc7", StoreDelivery.withId("darvip Ana ultra 1 cc7", "cc8"));
        assertEquals("geoultra tag dar Ana Rei cc7", StoreDelivery.withId("geoultra tag dar Ana Rei cc7", "cc8"));
        assertEquals("geoultra skin dar Ana silvestre tudo x",
                StoreDelivery.withId("geoultra skin dar Ana silvestre tudo x", "cc8"));
    }

    @Test
    void otherCommandsStayAsTheyAre() {
        for (String command : new String[]{"lp user Ana parent add ultra", "geoultra skin tirar Ana silvestre espada",
                "geoultra tag lista Ana", "geoultra skin dar Ana silvestre", "darvip Ana ultra", "say obrigado Ana", ""}) {
            assertEquals(command, StoreDelivery.withId(command, "cc7"));
        }
    }
}
