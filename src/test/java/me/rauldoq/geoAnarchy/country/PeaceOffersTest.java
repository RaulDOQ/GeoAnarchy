package me.rauldoq.geoAnarchy.country;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** White peace (/paz): the war ends only when both sides want it within the offer's time. */
class PeaceOffersTest {

    private static final long FIVE_MINUTES = 5 * 60_000L;

    @Test
    void oneSideAloneNeverEndsTheWar() {
        PeaceOffers offers = new PeaceOffers(FIVE_MINUTES);
        assertFalse(offers.want("Brasil", "Chile", 0));
        assertFalse(offers.want("Brasil", "Chile", 1_000), "asking again only opens the offer again");
        assertFalse(offers.want("Brasil", "Chile", 2_000));
    }

    @Test
    void theOtherSidesAnswerEndsIt() {
        PeaceOffers offers = new PeaceOffers(FIVE_MINUTES);
        assertFalse(offers.want("Brasil", "Chile", 0));
        assertTrue(offers.want("Chile", "Brasil", FIVE_MINUTES - 1), "answered in time");
        assertFalse(offers.want("Brasil", "Chile", FIVE_MINUTES), "a used offer is gone: a new war needs new offers");
    }

    @Test
    void anAnswerAfterTheOfferRanOutIsANewOffer() {
        PeaceOffers offers = new PeaceOffers(FIVE_MINUTES);
        assertFalse(offers.want("Brasil", "Chile", 0));
        assertFalse(offers.want("Chile", "Brasil", FIVE_MINUTES), "too late: Chile's answer becomes Chile's offer");
        assertTrue(offers.want("Brasil", "Chile", FIVE_MINUTES + 1));
    }

    @Test
    void offersBetweenOtherCountriesDontMix() {
        PeaceOffers offers = new PeaceOffers(FIVE_MINUTES);
        assertFalse(offers.want("Brasil", "Chile", 0));
        assertFalse(offers.want("Peru", "Brasil", 1), "Peru is not the country Brasil offered peace to");
        assertTrue(offers.want("Chile", "Brasil", 2));
    }
}
