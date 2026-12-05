package me.rauldoq.geoAnarchy.game;

import me.syncwrld.centralcart.platform.bukkit.event.CommandPreExecuteEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import java.io.IOException;
import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * The CentralCart store. Just before CentralCart runs a delivery command, the ID of that delivery line goes on the
 * end of our store commands: "darvip Ana ultra 1" runs as "darvip Ana ultra 1 cc1813415". If CentralCart's "done"
 * message is lost, it sends the same line again after a restart, with the same ID, and /darvip and GeoUltra give
 * nothing the second time. Every delivery also makes its buyer a supporter (t143, see Supporters). Only switched on
 * when CentralCart is on the server.
 */
public final class StoreDelivery implements Listener {

    /** The event this listens to; a CentralCart update that renames it switches the IDs off. */
    public static final String EVENT = "me.syncwrld.centralcart.platform.bukkit.event.CommandPreExecuteEvent";

    private final Logger log;
    private final Supporters supporters;

    public StoreDelivery(Logger log, Supporters supporters) {
        this.log = log;
        this.supporters = supporters;
    }

    @EventHandler(ignoreCancelled = true)
    public void onDelivery(CommandPreExecuteEvent event) {
        String id = "cc" + event.getQueued().getId();
        event.setCommand(withId(event.getCommand(), id));
        log.info("Loja: entrega " + id + ": " + event.getCommand());
        supporter(event.getPlayerName());
    }

    /**
     * Any purchase makes its buyer a supporter, with the Discord role if linked. The lines of one order each come here,
     * which is harmless. Never stops the delivery: a problem is a line in the console.
     */
    private void supporter(String nick) {
        try {
            Supporters.Marked marked = supporters.mark(nick);
            if (marked == null) {
                log.warning("Loja: " + nick + " has never joined, so they are not a supporter yet. Once they have joined: "
                        + "/geoanarchy apoiador " + nick);
            } else if (marked.added()) {
                log.info("Loja: " + marked.name() + " is a supporter now; " + (!marked.linked()
                        ? "the Discord role comes when they link." : marked.roleGiven()
                        ? "Discord role given." : "the Discord role was not given (bot off or a problem with the role)."));
            }
        } catch (IOException | RuntimeException error) {
            log.log(Level.WARNING, "Loja: could not mark " + nick + " as a supporter; the delivery goes on.", error);
        }
    }

    /**
     * Adds the ID as the last word of "darvip (nick) (plan) (months)", "geoultra skin dar (nick) (pack) (items)" and
     * "geoultra tag dar (nick) (tag)" when they have no ID yet. Every other command stays as it is.
     */
    static String withId(String command, String id) {
        String[] words = command.strip().split("\\s+");
        String name = words[0].toLowerCase(Locale.ROOT).replaceFirst("^/", "");
        boolean give = words.length > 2 && (words[2].equalsIgnoreCase("dar") || words[2].equalsIgnoreCase("give"));
        boolean ours = switch (name) {
            case "darvip" -> words.length == 4;
            case "geoultra" -> give && (words[1].equalsIgnoreCase("tag") && words.length == 5
                    || words[1].equalsIgnoreCase("skin") && words.length == 6);
            default -> false;
        };
        return ours ? command.strip() + " " + id : command;
    }
}
