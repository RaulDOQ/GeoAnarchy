package me.rauldoq.geoAnarchy.bot;

import me.rauldoq.geoAnarchy.GeoAnarchy;
import me.rauldoq.geoAnarchy.config.Messages;
import me.rauldoq.geoAnarchy.country.Countries;
import me.rauldoq.geoAnarchy.country.Country;
import me.rauldoq.geoAnarchy.economy.Economy;
import me.rauldoq.geoAnarchy.storage.Database.Link;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.events.interaction.command.CommandAutoCompleteInteractionEvent;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import net.dv8tion.jda.api.interactions.commands.Command;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Discord commands that only look: /saldo, /pais, /guerra and /preco. They work whether the player is in
 * the game or not. Every answer is private (only the person who asked sees it). /pais and /preco suggest names
 * while the option is typed (t182).
 */
public final class InfoCommands {

    private final GeoAnarchy plugin;
    private final Bot bot;

    public InfoCommands(GeoAnarchy plugin, Bot bot) {
        this.plugin = plugin;
        this.bot = bot;
    }

    public void register() {
        bot.add(new Slash("saldo", "Mostra quantos Geos você tem no servidor.", null, this::saldo));
        bot.add(new Slash("pais", "Mostra o cartão de um país; sem nome, o do seu país, com o banco e quem está online.",
                List.of(new OptionData(OptionType.STRING, "nome", "O nome do país; comece a digitar e escolha na lista", false)
                        .setMaxLength(60).setAutoComplete(true)),
                this::pais));
        bot.add(new Slash("guerra", "Mostra as guerras do seu país: contra quem, quando começa e quando acaba.", null, this::guerra));
        bot.add(new Slash("preco", "Mostra quanto o mercado paga por um item e quanto ele custa no /shop.",
                List.of(new OptionData(OptionType.STRING, "item", "Comece a digitar e escolha na lista; sem item, as plantações", false)
                        .setMaxLength(60).setAutoComplete(true)),
                this::preco));
        bot.onSuggest("pais", event -> suggest(event, () -> {
            Map<String, String> names = new LinkedHashMap<>();
            plugin.countries().all().forEach(country -> names.put(country.name(), country.name()));
            return names;
        }));
        bot.onSuggest("preco", event -> suggest(event, () -> {
            Map<String, String> labels = new LinkedHashMap<>();
            if (plugin.economy().available()) {
                plugin.economy().items().forEach((id, name) -> labels.put(id, name + " (" + id + ")"));
            }
            return labels;
        }));
    }

    /** t182: up to 25 of the values (value to what Discord shows) whose label holds what was typed; those starting with it first. */
    static List<Command.Choice> choices(Map<String, String> labels, String typed) {
        String wanted = fold(typed);
        return labels.entrySet().stream().filter(entry -> fold(entry.getValue()).contains(wanted))
                .sorted(Comparator.comparing((Map.Entry<String, String> entry) -> !fold(entry.getValue()).startsWith(wanted))
                        .thenComparing(entry -> fold(entry.getValue())))
                .limit(25).map(entry -> new Command.Choice(cut(entry.getValue()), cut(entry.getKey()))).toList();
    }

    private static String cut(String text) {
        return text.length() <= 100 ? text : text.substring(0, 100);
    }

    /** "Lingote_de_Ferro" and "lingote de ferro" read the same; accents are ignored. */
    static String fold(String text) {
        return Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}", "").replace('_', ' ')
                .toLowerCase(Locale.ROOT).trim();
    }

    /** The list is read on the server thread; Discord waits 3 seconds for it. */
    private void suggest(CommandAutoCompleteInteractionEvent event, Supplier<Map<String, String>> labels) {
        String typed = event.getFocusedOption().getValue();
        plugin.onMain(labels).thenAccept(found -> {
            if (bot.accepting()) {
                event.replyChoices(choices(found, typed)).queue(null, ignored -> { });
            }
        });
    }

    /** The linked account of whoever used the command. If there is none, they are told how to link. */
    static Optional<Link> linked(GeoAnarchy plugin, IReplyCallback event) {
        Optional<Link> link = plugin.links().byDiscord(event.getUser().getId());
        if (link.isEmpty()) {
            event.reply(plugin.messages().text("link.needed")).setEphemeral(true).queue();
        }
        return link;
    }

    /** Runs the work on the server thread and shows what it built, privately. */
    private void answer(SlashCommandInteractionEvent event, Supplier<List<MessageEmbed>> work) {
        event.deferReply(true).queue(hook -> plugin.onMain(work).whenComplete((embeds, error) -> {
            if (!bot.accepting()) return;
            if (error != null || embeds == null) {
                if (error != null) {
                    bot.failed(error);
                }
                hook.editOriginal(plugin.messages().text("error")).queue();
            } else {
                hook.editOriginalEmbeds(embeds).queue();
            }
        }));
    }

    private static MessageEmbed card(String title, String text) {
        return new EmbedBuilder().setColor(Bot.COLOR).setTitle(title).setDescription(text).build();
    }

    private void saldo(SlashCommandInteractionEvent event) {
        Optional<Link> link = linked(plugin, event);
        if (link.isEmpty()) {
            return;
        }
        answer(event, () -> {
            Messages texts = plugin.messages();
            Economy economy = plugin.economy();
            if (!economy.available()) {
                return List.of(card(texts.text("saldo.title", "player", link.get().name()), texts.text("economy-off")));
            }
            return List.of(card(texts.text("saldo.title", "player", link.get().name()),
                    economy.geos(economy.geoBalance(link.get().minecraft()))));
        });
    }

    /**
     * t182: with a name, any country's card as the game shows it to anyone (no bank, no names of who is online), and no
     * link needed; without one, the linked player's own country, with its bank, upkeep and who is online.
     */
    private void pais(SlashCommandInteractionEvent event) {
        String name = event.getOption("nome", "", OptionMapping::getAsString).trim();
        Optional<Link> link = name.isEmpty() ? linked(plugin, event) : plugin.links().byDiscord(event.getUser().getId());
        if (name.isEmpty() && link.isEmpty()) {
            return;
        }
        answer(event, () -> {
            Messages texts = plugin.messages();
            if (!plugin.countries().available()) {
                return List.of(card(texts.text("pais.title"), texts.text("countries-off")));
            }
            if (!name.isEmpty()) {
                return plugin.countries().card(name).map(found -> List.of(card(found, link.map(Link::minecraft).orElse(null))))
                        .orElseGet(() -> List.of(card(texts.text("pais.title"), texts.text("pais.not-found", "name", name))));
            }
            List<MessageEmbed> cards = new ArrayList<>();
            for (Country country : plugin.countries().of(link.get().minecraft())) {
                plugin.countries().card(country.id()).filter(found -> cards.size() < 5)
                        .ifPresent(found -> cards.add(card(found, link.get().minecraft())));
            }
            return cards.isEmpty() ? List.of(card(texts.text("pais.title"), texts.text("pais.none"))) : cards;
        });
    }

    /** A country's card; its own members (asker) also see the bank, the upkeep and who is online. */
    private MessageEmbed card(Countries.Card found, java.util.UUID asker) {
        Messages texts = plugin.messages();
        Economy economy = plugin.economy();
        Countries.Status status = found.status();
        Country country = status.country();
        boolean own = asker != null && country.members().contains(asker);
        EmbedBuilder card = new EmbedBuilder().setColor(Bot.COLOR)
                .setTitle(status.level().isEmpty() ? country.name() : country.name() + " · " + status.level())
                .addField(texts.text("pais.leader"), found.leaderTitle() + " " + found.leader(), true)
                .addField(texts.text("pais.government"), found.government(), true)
                .addField(texts.text("pais.founded"), "<t:" + found.foundedAt() / 1000 + ":D>", true);
        if (own) {
            long bank = status.bankCents();
            long upkeep = status.upkeepCents();
            card.addField(texts.text("pais.bank"), economy.geos(bank), true)
                    .addField(texts.text("pais.upkeep"), economy.geos(upkeep) + "\n"
                            + texts.text(bank >= upkeep ? "pais.upkeep-ok" : "pais.upkeep-short",
                            "missing", economy.geos(Math.max(0, upkeep - bank))), true)
                    .addField(texts.text("pais.land"), texts.text("pais.chunks", "amount", String.valueOf(status.chunks())), true)
                    .addField(texts.text("pais.citizens", "amount", String.valueOf(status.citizens())),
                            status.online().isEmpty() ? texts.text("pais.nobody-online")
                                    : texts.text("pais.online", "players", String.join(", ", status.online())), false);
        } else {
            card.addField(texts.text("pais.land"), texts.text("pais.chunks", "amount", String.valueOf(status.chunks())), true)
                    .addField(texts.text("pais.members"), texts.text("pais.members-count",
                            "online", String.valueOf(status.online().size()), "amount", String.valueOf(status.citizens())), true);
        }
        if (!status.wars().isEmpty()) {
            card.addField(texts.text("pais.war"), describe(status.wars(), texts), false);
        }
        if (own && country.founder() != null && country.founder().equals(asker)) {
            card.setFooter(texts.text("pais.founder"));
        }
        return card.build();
    }

    private void guerra(SlashCommandInteractionEvent event) {
        Optional<Link> link = linked(plugin, event);
        if (link.isEmpty()) {
            return;
        }
        answer(event, () -> {
            Messages texts = plugin.messages();
            StringBuilder lines = new StringBuilder();
            for (Country country : plugin.countries().of(link.get().minecraft())) {
                plugin.countries().status(country.id()).map(Countries.Status::wars).filter(wars -> !wars.isEmpty()).ifPresent(wars ->
                        lines.append("**").append(country.name()).append("**\n").append(describe(wars, texts)).append("\n\n"));
            }
            if (lines.length() == 0) {
                lines.append(texts.text(plugin.countries().available() ? "guerra.none" : "countries-off"));
            }
            return List.of(card(texts.text("guerra.title"), lines.toString()));
        });
    }

    /** One line per war: declared (when it starts) or running (the latest it ends by itself). */
    private static String describe(List<Countries.WarInfo> wars, Messages texts) {
        List<String> lines = new ArrayList<>();
        for (Countries.WarInfo war : wars) {
            String key = war.started() ? "guerra.running" : war.attacking() ? "guerra.declared-by-us" : "guerra.declared-on-us";
            long seconds = (war.started() ? war.endsAt() : war.startsAt()) / 1000;
            lines.add(texts.text(key, "enemy", war.enemy(), "when", "<t:" + seconds + ":R> (<t:" + seconds + ":t>)"));
        }
        return String.join("\n", lines);
    }

    /** t182: the main crops, for /preco with no item. */
    private static final List<String> CROPS = List.of("wheat", "carrot", "potato", "beetroot", "sugar_cane", "pumpkin",
            "melon_slice", "cocoa_beans", "cactus");

    /**
     * t182: the market's price and the /shop price. The item may be typed by its Minecraft name or its pt-BR name
     * ("trigo"); with none, the main crops.
     */
    private void preco(SlashCommandInteractionEvent event) {
        String item = event.getOption("item", "", OptionMapping::getAsString).trim();
        answer(event, () -> {
            Messages texts = plugin.messages();
            Economy economy = plugin.economy();
            if (!economy.available()) {
                return List.of(card(texts.text(item.isEmpty() ? "preco.crops-title" : "preco.title", "item", item), texts.text("economy-off")));
            }
            if (item.isEmpty()) {
                List<String> lines = new ArrayList<>();
                for (String crop : CROPS) {
                    economy.quote(crop).filter(quote -> !Double.isNaN(quote.sell())).ifPresent(quote -> lines.add(texts.text(
                            quote.sell() < 0 ? "preco.crop-full" : "preco.crop-line", "item", quote.name(), "price", number(quote.sell()))));
                }
                lines.add("\n" + texts.text("preco.crops-hint"));
                return List.of(card(texts.text("preco.crops-title"), String.join("\n", lines)));
            }
            Optional<Economy.Quote> quote = economy.quote(item);
            if (quote.isEmpty()) {
                String wanted = fold(item);
                quote = economy.items().entrySet().stream().filter(entry -> fold(entry.getValue()).equals(wanted)).findFirst()
                        .flatMap(entry -> economy.quote(entry.getKey()));
            }
            if (quote.isEmpty()) {
                return List.of(card(texts.text("preco.title", "item", item), texts.text("preco.none", "item", item)));
            }
            Economy.Quote found = quote.get();
            String title = texts.text("preco.title", "item", found.name() + " (" + found.id() + ")");
            if (Double.isNaN(found.sell())) {
                return List.of(card(title, texts.text("preco.shop", "price", number(found.buy()))));
            }
            String text = texts.text(found.sell() < 0 ? "preco.full" : "preco.sell", "price", number(found.sell()));
            if (!Double.isNaN(found.buy())) {
                text += "\n\n" + texts.text("preco.also-shop", "price", number(found.buy()));
            }
            return List.of(card(title, text));
        });
    }

    private static String number(double value) {
        return String.format(Locale.forLanguageTag("pt-BR"), Math.abs(value) >= 1 ? "%,.2f" : "%,.4f", value);
    }
}
