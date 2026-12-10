package me.rauldoq.geoAnarchy.onboarding;

import org.bukkit.Material;

/**
 * The "Primeiros passos": what a new player is asked to do in their first hours, each paid once in Geos.
 * The amounts are in config.yml (newcomers.steps), the texts in messages.yml (game.step-&lt;id&gt;-name and -how).
 */
enum Step {
    // t199: the server's icons for each idea (the guide's book, the call for people, Vender, a country's banner)
    GUIA("guia", Material.KNOWLEDGE_BOOK, 5),
    CAMA("cama", Material.RED_BED, 15),
    NOITE("noite", Material.CLOCK, 15),
    RECRUTANDO("recrutando", Material.GOAT_HORN, 5),
    MERCADO("mercado", Material.EMERALD_BLOCK, 20),
    PAIS("pais", Material.WHITE_BANNER, 40);

    final String id;
    final Material icon;
    /** Used when config.yml has no amount for this step. */
    final int defaultGeos;

    Step(String id, Material icon, int defaultGeos) {
        this.id = id;
        this.icon = icon;
        this.defaultGeos = defaultGeos;
    }
}
