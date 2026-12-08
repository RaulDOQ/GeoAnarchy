package me.rauldoq.geoAnarchy.config;

import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** Everything in config.yml, read once. A reload builds a new one. */
public record Settings(
        String token, long guildId, String activity, long warChannel, long statusChannel, long onlineChannel, long rankingsChannel,
        long reportsChannel, long feedbackChannel, long supporterRole,
        String invite, String map, String site,
        int codeMinutes, int maxAttempts, int lockMinutes, String linkRole, boolean syncNickname,
        int warPreparationMinutes, int flagCooldownMinutes, int upkeepCooldownHours,
        int warDeclareMinOnline, boolean pvpOnlyInWar, int warDrawMargin, boolean warAllies, int warMinChunksKept,
        int warOfflineCapPercent, int warAdvantageGraceMinutes,
        boolean actionsEnabled, double payDailyLimit, int confirmSeconds,
        int ranksRefreshMinutes, List<VipPlan> vipPlans, int vipDaysPerMonth, Coffee coffee, Drunk drunk) {

    /**
     * Coffee from BreweryX: Haste, and hunger going down slower, for longer the better it was made.
     * @param worstSeconds     how long the worst coffee (quality 1) lasts
     * @param bestSeconds      how long a perfect coffee (quality 10) lasts
     * @param hungerMultiplier how fast hunger drains while it lasts: 0.5 is half as fast
     */
    public record Coffee(int worstSeconds, int bestSeconds, double hungerMultiplier) {
    }

    /**
     * The drunk look of BreweryX drinks: a warped screen, falls and hiccups, following how drunk the player is.
     * @param nausea           false takes away the Nausea BreweryX gives by itself to anyone past 30
     * @param startLevel       BreweryX's drunkenness (0 to 100) up to which there are no falls or hiccups
     * @param fullLevel        the drunkenness from which falls and hiccups come as often as they can
     * @param warpLevel        the drunkenness from which the screen warps (0 or less = never)
     * @param fallsPerMinute   falls and sits a minute, on average, at the full level
     * @param hiccupMinSeconds seconds between hiccups at the full level
     * @param hiccupMaxSeconds seconds between hiccups when barely drunk (0 = no hiccups)
     * @param hop              the upward push of a hiccup (0 = none)
     */
    public record Drunk(boolean enabled, boolean nausea, int startLevel, int fullLevel, int warpLevel,
                        double fallsPerMinute, int fallMinSeconds, int fallMaxSeconds,
                        int hiccupMinSeconds, int hiccupMaxSeconds, double hop) {
    }

    public static Settings load(ConfigurationSection c) {
        return new Settings(
                c.getString("discord.token", "").trim(),
                c.getLong("discord.guild-id", 0),
                c.getString("discord.activity", "GeoAnarchy.net"),
                c.getLong("discord.channels.war", 0),
                c.getLong("discord.channels.status", 0),
                // the "server on" message (green, or yellow under maintenance): its own channel, built in, as the live
                // config.yml has no such key; 0 = off. The status channel stays the seasonal events' fallback.
                channel(c.get("discord.channels.online", 1579363347764088832L)),
                channel(c.get("discord.channels.rankings")),
                channel(c.get("discord.channels.reports")),
                // t136 /feedback: the staff's channel built in, as the live config.yml has no such key; 0 = off
                channel(c.get("discord.channels.feedback", 1578608100422717500L)),
                // t143: the Discord role of everyone who bought in the store, built in the same way; "" or 0 = off
                channel(c.get("discord.supporter-role-id", 1578671005126107206L)),
                c.getString("links.invite", ""),
                c.getString("links.map", "https://mapa.geoanarchy.net/"),
                c.getString("links.site", "https://geoanarchy.net"),
                Math.max(1, c.getInt("linking.code-minutes", 10)),
                Math.max(1, c.getInt("linking.max-attempts", 5)),
                Math.max(1, c.getInt("linking.lock-minutes", 5)),
                c.getString("linking.role", "Vinculado").trim(),
                c.getBoolean("linking.sync-nickname", true),
                Math.max(0, c.getInt("alerts.war-preparation-minutes", 60)),
                Math.max(0, c.getInt("alerts.flag-cooldown-minutes", 5)),
                Math.max(0, c.getInt("alerts.upkeep-cooldown-hours", 12)),
                Math.max(0, c.getInt("wars.declare-min-online", 2)),
                c.getBoolean("wars.pvp-only-in-war", true),
                Math.max(0, c.getInt("wars.draw-margin", 10)),
                c.getBoolean("wars.allies-fight", true),
                Math.max(0, c.getInt("wars.min-chunks-kept", 9)),
                // t139: captures in a country with nobody online, per war day (0 = no limit), and how long a defender who
                // left still counts as online for the defence advantage (0 = only who is online now)
                Math.max(0, Math.min(100, c.getInt("wars.offline-capture-cap-percent", 10))),
                Math.max(0, c.getInt("wars.advantage-offline-grace-minutes", 10)),
                c.getBoolean("actions.enabled", true),
                Math.max(0, c.getDouble("actions.pay-daily-limit", 10_000)),
                Math.max(10, c.getInt("actions.confirm-seconds", 60)),
                Math.max(1, c.getInt("ranks.refresh-minutes", 5)),
                vipPlans(c.getConfigurationSection("vip.plans")),
                Math.max(1, c.getInt("vip.days-per-month", 30)),
                coffee(c),
                drunk(c));
    }

    /**
     * A Discord channel (or role) id, written as a number or in quotes; 0 or "" = none. It is read with c.get(path) and no
     * fallback of its own, so a server whose config.yml lacks the key gets the one in the plugin's own config.yml.
     */
    private static long channel(Object value) {
        try {
            return value == null ? 0 : Math.max(0, Long.parseLong(value.toString().trim()));
        } catch (NumberFormatException notANumber) {
            return 0;
        }
    }

    private static Coffee coffee(ConfigurationSection c) {
        int worst = Math.max(1, c.getInt("coffee.worst-seconds", 15));
        int best = Math.max(worst, Math.min(1638, c.getInt("coffee.best-seconds", 1200)));
        double multiplier = Math.max(0, Math.min(1, c.getDouble("coffee.hunger-multiplier", 0.5)));
        return new Coffee(worst, best, multiplier);
    }

    private static Drunk drunk(ConfigurationSection c) {
        int start = Math.max(0, c.getInt("drunk.start-level", 3));
        int fallMin = Math.max(1, c.getInt("drunk.falls.min-seconds", 3));
        int hiccupMin = Math.max(1, c.getInt("drunk.hiccups.min-seconds", 10));
        int hiccupMax = c.getInt("drunk.hiccups.max-seconds", 40);
        return new Drunk(
                c.getBoolean("drunk.enabled", true),
                c.getBoolean("drunk.nausea", false),
                start,
                Math.max(start + 1, c.getInt("drunk.full-level", 40)),
                c.getInt("drunk.warp-level", 10),
                Math.max(0, Math.min(20, c.getDouble("drunk.falls.per-minute", 3))),
                fallMin,
                Math.max(fallMin, c.getInt("drunk.falls.max-seconds", 6)),
                hiccupMin,
                hiccupMax <= 0 ? 0 : Math.max(hiccupMin, hiccupMax),
                Math.max(0, Math.min(0.42, c.getDouble("drunk.hiccups.hop", 0.12))));
    }

    /** The plans of config.yml, or GeoUltra's three when the file has none. Groups with odd names are left out. */
    private static List<VipPlan> vipPlans(ConfigurationSection section) {
        List<VipPlan> plans = new ArrayList<>();
        if (section != null) {
            for (String id : section.getKeys(false)) {
                String group = section.getString(id + ".group", id).trim().toLowerCase(Locale.ROOT);
                if (VipPlan.validGroup(group)) {
                    plans.add(new VipPlan(id.toLowerCase(Locale.ROOT), section.getString(id + ".name", id), group));
                }
            }
        }
        if (plans.isEmpty()) {
            plans.add(new VipPlan("geoplus", "Geo+", "geoplus"));
            plans.add(new VipPlan("ultra", "Geo Ultra", "ultra"));
            plans.add(new VipPlan("ultraplus", "Geo Ultra+", "ultraplus"));
        }
        return List.copyOf(plans);
    }

    /** A plan by what is typed in /darvip, ignoring case. */
    public Optional<VipPlan> vipPlan(String id) {
        return vipPlans.stream().filter(plan -> plan.id().equalsIgnoreCase(id)).findFirst();
    }

    public boolean hasToken() {
        return !token.isEmpty();
    }
}
