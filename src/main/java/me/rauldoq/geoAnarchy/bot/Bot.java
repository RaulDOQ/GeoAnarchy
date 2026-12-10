package me.rauldoq.geoAnarchy.bot;

import me.rauldoq.geoAnarchy.GeoAnarchy;
import me.rauldoq.geoAnarchy.alerts.AlertService;
import me.rauldoq.geoAnarchy.config.Settings;
import me.rauldoq.geoAnarchy.storage.Database.Link;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.Permission;
import net.dv8tion.jda.api.entities.Activity;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Role;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.entities.UserSnowflake;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.events.interaction.ModalInteractionEvent;
import net.dv8tion.jda.api.events.interaction.command.CommandAutoCompleteInteractionEvent;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.events.session.ReadyEvent;
import net.dv8tion.jda.api.exceptions.ErrorResponseException;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.interactions.commands.build.CommandData;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import net.dv8tion.jda.api.requests.ErrorResponse;
import net.dv8tion.jda.api.requests.GatewayIntent;
import org.bukkit.Bukkit;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.logging.Level;

/**
 * The Discord bot: logs in, registers the slash commands, hands each command, button and window to the
 * class that deals with it, and delivers private messages.
 * <p>
 * Discord calls everything here on its own threads. Code that needs the game goes through
 * {@link GeoAnarchy#onMain}.
 */
public final class Bot extends ListenerAdapter implements AlertService.Sender {

    public static final int COLOR = 0x49DB8A;

    private final GeoAnarchy plugin;
    private final List<ICommand> commands = new ArrayList<>();
    private final Map<String, Consumer<ButtonInteractionEvent>> buttons = new LinkedHashMap<>();
    private final Map<String, Consumer<ModalInteractionEvent>> modals = new LinkedHashMap<>();
    private final Map<String, Consumer<CommandAutoCompleteInteractionEvent>> suggestions = new LinkedHashMap<>();
    private final List<Object> listeners = new ArrayList<>();
    private volatile JDA jda;
    private volatile boolean stopping;
    /** t143: Discord ids whose supporter role waits for the bot to be ready (a delivery just after the start). */
    private final Set<String> supporterWaiting = ConcurrentHashMap.newKeySet();
    /** The last problem with the supporter role, so it is one warning and not one per purchase. */
    private volatile String supporterProblem;

    public Bot(GeoAnarchy plugin) {
        this.plugin = plugin;
    }

    public void add(ICommand command) {
        commands.add(command);
    }

    /** Buttons whose id starts with this prefix go to this handler. */
    public void onButton(String prefix, Consumer<ButtonInteractionEvent> handler) {
        buttons.put(prefix, handler);
    }

    /** Windows (modals) whose id starts with this prefix go to this handler. */
    public void onModal(String prefix, Consumer<ModalInteractionEvent> handler) {
        modals.put(prefix, handler);
    }

    /** t182: the suggestions Discord shows while someone types an option of this command (one set up with autocomplete). */
    public void onSuggest(String command, Consumer<CommandAutoCompleteInteractionEvent> handler) {
        suggestions.put(command, handler);
    }

    /** For the parts that listen to Discord by themselves, like the update notifications. */
    public void addListener(Object listener) {
        listeners.add(listener);
    }

    /** Logs in. Returns at once; the bot is usable a few seconds later, when Discord says it is ready. */
    public void start(Settings settings) {
        if (!settings.hasToken()) {
            plugin.getLogger().warning("discord.token is empty in config.yml, so the Discord bot is off. "
                    + "Linking, alerts and Discord commands need it.");
            return;
        }
        try {
            List<Object> all = new ArrayList<>(listeners);
            all.add(this);
            // MESSAGE_CONTENT lets the bot see staff posts in the updates channel. It must be switched on
            // for the bot in the Discord Developer Portal (Bot > Privileged Gateway Intents).
            jda = JDABuilder.createLight(settings.token(), GatewayIntent.GUILD_MESSAGES, GatewayIntent.MESSAGE_CONTENT)
                    .setActivity(Activity.playing(settings.activity()))
                    .addEventListeners(all.toArray())
                    .build();
        } catch (RuntimeException error) {
            jda = null;
            plugin.getLogger().log(Level.SEVERE, "The Discord bot could not start. Check discord.token in config.yml, "
                    + "and that Message Content Intent is on for the bot in the Discord Developer Portal.", error);
        }
    }

    public void stop() {
        JDA current;
        synchronized (this) {
            stopping = true;
            current = jda;
            jda = null;
        }
        if (current == null) return;
        current.removeEventListener(this);
        current.removeEventListener(listeners.toArray());
        stopClient(current, plugin.getLogger());
    }

    public static void stopClient(JDA client, java.util.logging.Logger logger) {
        client.shutdown();
        try {
            if (!client.awaitShutdown(3, java.util.concurrent.TimeUnit.SECONDS)) {
                client.shutdownNow();
                if (!client.awaitShutdown(2, java.util.concurrent.TimeUnit.SECONDS)) {
                    logger.warning("Discord shutdown deadline reached after forced cancellation.");
                }
            }
        } catch (InterruptedException interrupted) {
            client.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    boolean accepting() {
        return !stopping;
    }

    private synchronized void deliveryCallback(Runnable action) {
        if (!stopping) action.run();
    }

    public boolean online() {
        JDA current = jda;
        return current != null && current.getStatus() == JDA.Status.CONNECTED;
    }

    public String status() {
        JDA current = jda;
        return current == null ? "desligado" : current.getStatus().name().toLowerCase();
    }

    @Override
    public synchronized void onReady(ReadyEvent event) {
        if (stopping) return;
        List<CommandData> definitions = new ArrayList<>();
        for (ICommand command : commands) {
            var definition = Commands.slash(command.getName(), command.getDescription())
                    .setDefaultPermissions(command.getDefaultPermissions());
            if (command.getOptions() != null) {
                definition.addOptions(command.getOptions());
            }
            definitions.add(definition);
        }
        for (Guild guild : event.getJDA().getGuilds()) {
            // Replaces the whole list, so commands from older versions of the plugin disappear.
            guild.updateCommands().addCommands(definitions).queue(null, error ->
                    plugin.getLogger().log(Level.WARNING, "Could not register the slash commands in " + guild.getName(), error));
        }
        Settings settings = plugin.settings();
        plugin.getLogger().info("Discord bot ready as " + event.getJDA().getSelfUser().getName()
                + " in " + event.getJDA().getGuilds().size() + " server(s).");
        if (settings.onlineChannel() != 0) {
            publishStatus(plugin::onMain, () -> maintenance()
                            ? plugin.messages().text("status.maintenance", "version", Bukkit.getMinecraftVersion())
                            : plugin.messages().text("status.online", "version", Bukkit.getMinecraftVersion(),
                                    "players", String.valueOf(Bukkit.getOnlinePlayers().size())),
                    text -> deliveryCallback(() -> announce(settings.onlineChannel(), text)));
        }
        // t143: the supporter role is checked at every start (a warning now if the bot may not give it), then the roles
        // that waited for the bot are given
        Guild home = guild();
        if (home != null && settings.supporterRole() != 0) {
            supporterRole(home);
        }
        for (String waiting : List.copyOf(supporterWaiting)) {
            supporterWaiting.remove(waiting);
            giveSupporterRole(waiting);
        }
    }

    /** True while the Maintenance plugin (kennytv) has maintenance on. Read by reflection: without it, false. */
    static boolean maintenance() {
        if (!Bukkit.getPluginManager().isPluginEnabled("Maintenance")) return false;
        try {
            Object api = Class.forName("eu.kennytv.maintenance.api.MaintenanceProvider").getMethod("get").invoke(null);
            return api != null && (Boolean) Class.forName("eu.kennytv.maintenance.api.Maintenance")
                    .getMethod("isMaintenance").invoke(api);
        } catch (ReflectiveOperationException | RuntimeException error) {
            return false;
        }
    }

    static void publishStatus(java.util.function.Function<java.util.function.Supplier<String>,
            java.util.concurrent.CompletableFuture<String>> onMain, java.util.function.Supplier<String> snapshot, Consumer<String> publish) {
        onMain.apply(snapshot).thenAccept(publish);
    }

    @Override
    public synchronized void onSlashCommandInteraction(SlashCommandInteractionEvent event) {
        if (stopping) return;
        for (ICommand command : commands) {
            if (command.getName().equals(event.getName())) {
                try {
                    command.execute(event);
                } catch (RuntimeException error) {
                    failed(error);
                    if (!event.isAcknowledged()) {
                        event.reply(plugin.messages().text("error")).setEphemeral(true).queue();
                    }
                }
                return;
            }
        }
    }

    @Override
    public synchronized void onButtonInteraction(ButtonInteractionEvent event) {
        if (stopping) return;
        String id = event.getComponentId();
        for (Map.Entry<String, Consumer<ButtonInteractionEvent>> entry : buttons.entrySet()) {
            if (id.startsWith(entry.getKey())) {
                try {
                    entry.getValue().accept(event);
                } catch (RuntimeException error) {
                    failed(error);
                    if (!event.isAcknowledged()) {
                        event.reply(plugin.messages().text("error")).setEphemeral(true).queue();
                    }
                }
                return;
            }
        }
    }

    @Override
    public synchronized void onModalInteraction(ModalInteractionEvent event) {
        if (stopping) return;
        String id = event.getModalId();
        for (Map.Entry<String, Consumer<ModalInteractionEvent>> entry : modals.entrySet()) {
            if (id.startsWith(entry.getKey())) {
                try {
                    entry.getValue().accept(event);
                } catch (RuntimeException error) {
                    failed(error);
                    if (!event.isAcknowledged()) {
                        event.reply(plugin.messages().text("error")).setEphemeral(true).queue();
                    }
                }
                return;
            }
        }
    }

    /** Without an answer Discord just shows no suggestions, so a failure is only logged. */
    @Override
    public synchronized void onCommandAutoCompleteInteraction(CommandAutoCompleteInteractionEvent event) {
        Consumer<CommandAutoCompleteInteractionEvent> handler = suggestions.get(event.getName());
        if (stopping || handler == null) return;
        try {
            handler.accept(event);
        } catch (RuntimeException error) {
            failed(error);
        }
    }

    void failed(Throwable error) {
        plugin.getLogger().log(Level.WARNING, "A Discord command did not finish.", error);
    }

    // ---- Private messages ----

    /** Sends an alert as a private message. If the player has them closed, that is remembered and they are told in game. */
    @Override
    public void send(Link to, AlertService.Alert alert) {
        JDA current = jda;
        if (current == null) {
            return;
        }
        var embed = new EmbedBuilder().setColor(COLOR).setTitle(alert.title()).setDescription(alert.text())
                .setFooter(plugin.messages().text("alert.footer")).build();
        current.retrieveUserById(to.discord())
                .flatMap(User::openPrivateChannel)
                .flatMap(channel -> channel.sendMessageEmbeds(embed))
                .queue(sent -> deliveryCallback(() -> {
                    if (plugin.prefs().dmClosed(to.minecraft())) {
                        plugin.prefs().setDmClosed(to.minecraft(), false);
                    }
                }), error -> deliveryCallback(() -> {
                    if (error instanceof ErrorResponseException discord
                            && discord.getErrorResponse() == ErrorResponse.CANNOT_SEND_TO_USER) {
                        plugin.prefs().setDmClosed(to.minecraft(), true);
                    } else {
                        plugin.getLogger().log(Level.WARNING, "Could not send a private message to " + to.name(), error);
                    }
                }));
    }

    /**
     * Posts a text in a channel of the server. Does nothing if the channel is gone or the bot is off.
     * @return false when the text was not handed to Discord (bot off, channel 0 or gone, or JDA refused it)
     */
    public boolean announce(long channelId, String text) {
        JDA current = jda;
        if (current == null || channelId == 0) {
            return false;
        }
        TextChannel channel = current.getTextChannelById(channelId);
        if (channel == null) {
            plugin.getLogger().warning("Discord channel " + channelId + " from config.yml was not found.");
            return false;
        }
        return post(channel, text, plugin.getLogger());
    }

    /**
     * Never throws, and never pings anyone (no mentions allowed: @everyone, roles and users only show as text). JDA
     * refuses before sending when the bot may not see or write in the channel (false), and Discord can refuse after:
     * either way one warning line.
     */
    static boolean post(TextChannel channel, String text, java.util.logging.Logger log) {
        Consumer<Throwable> refused = error -> log.warning("Could not post in Discord channel " + channel.getId()
                + " (does the bot have View Channel and Send Messages there?): " + error);
        try {
            channel.sendMessage(text).setAllowedMentions(List.of()).queue(null, refused);
            return true;
        } catch (RuntimeException error) {
            refused.accept(error);
            return false;
        }
    }

    // ---- What linking changes on the Discord server: a role and the nickname ----

    private Guild guild() {
        JDA current = jda;
        if (current == null) {
            return null;
        }
        long wanted = plugin.settings().guildId();
        Guild guild = wanted == 0 ? null : current.getGuildById(wanted);
        if (guild == null && !current.getGuilds().isEmpty()) {
            guild = current.getGuilds().get(0);
        }
        return guild;
    }

    /** Gives the "linked" role and sets the nickname. Both are extras: failing at them never undoes a link. */
    public void markLinked(Link link) {
        Guild guild = guild();
        if (guild == null) {
            return;
        }
        Settings settings = plugin.settings();
        String roleName = settings.linkRole();
        if (!roleName.isEmpty() && guild.getSelfMember().hasPermission(Permission.MANAGE_ROLES)) {
            List<Role> found = guild.getRolesByName(roleName, true);
            if (!found.isEmpty()) {
                giveRole(guild, found.get(0), link);
            } else {
                guild.createRole().setName(roleName).setPermissions(0L).queue(role -> giveRole(guild, role, link), this::quiet);
            }
        }
        // t143: someone who bought in the store gets the supporter role when they link
        if (plugin.supporters().has(link.minecraft())) {
            giveSupporterRole(link.discord());
        }
        if (settings.syncNickname() && guild.getSelfMember().hasPermission(Permission.NICKNAME_MANAGE)) {
            guild.retrieveMemberById(link.discord()).queue(member -> {
                if (guild.getSelfMember().canInteract(member) && !link.name().equals(member.getNickname())) {
                    member.modifyNickname(link.name()).queue(null, this::quiet);
                }
            }, this::quiet);
        }
    }

    private void giveRole(Guild guild, Role role, Link link) {
        if (guild.getSelfMember().canInteract(role)) {
            guild.addRoleToMember(UserSnowflake.fromId(link.discord()), role).queue(null, this::quiet);
        }
    }

    /** Takes the "linked" role away again. The nickname is left as it is. */
    public void markUnlinked(String discordId) {
        Guild guild = guild();
        String roleName = plugin.settings().linkRole();
        if (guild == null || roleName.isEmpty()) {
            return;
        }
        for (Role role : guild.getRolesByName(roleName, true)) {
            if (guild.getSelfMember().canInteract(role)) {
                guild.removeRoleFromMember(UserSnowflake.fromId(discordId), role).queue(null, this::quiet);
            }
        }
    }

    /**
     * t143: gives the supporter role (discord.supporter-role-id, found by its id and never created). Adding it twice
     * changes nothing. Never throws: a role that is missing, or that the bot may not give, is one warning in the console.
     * @return false when it was not handed to Discord (no role set, bot off, or a problem with the role); true also
     * while the bot is still logging in, as it is given once Discord says the bot is ready
     */
    public boolean giveSupporterRole(String discordId) {
        if (plugin.settings().supporterRole() == 0 || jda == null) {
            return false;
        }
        Guild guild = guild();
        if (guild == null) {
            supporterWaiting.add(discordId);
            return true;
        }
        Role role = supporterRole(guild);
        if (role == null) {
            return false;
        }
        try {
            guild.addRoleToMember(UserSnowflake.fromId(discordId), role).queue(null, this::quiet);
            return true;
        } catch (RuntimeException error) {
            quiet(error);
            return false;
        }
    }

    /** The supporter role, or null and a warning when the problem with it is a new one. */
    private Role supporterRole(Guild guild) {
        long id = plugin.settings().supporterRole();
        Role role = guild.getRoleById(id);
        String problem = role == null ? "was not found in the Discord server " + guild.getName()
                : !guild.getSelfMember().hasPermission(Permission.MANAGE_ROLES) ? "can't be given: the bot lacks Manage Roles"
                : !guild.getSelfMember().canInteract(role) ? "is above the bot's own role (in Server Settings > Roles, "
                + "drag the bot's role above it)" : null;
        if (problem != null && !problem.equals(supporterProblem)) {
            plugin.getLogger().warning("The supporter role " + id + " (discord.supporter-role-id) " + problem
                    + ". Buyers get no Discord role until it is fixed; then /geoanarchy apoiador <nick> gives it to them.");
        }
        supporterProblem = problem;
        return problem == null ? role : null;
    }

    private void quiet(Throwable error) {
        plugin.getLogger().log(Level.FINE, "A Discord extra (role or nickname) did not apply.", error);
    }
}
