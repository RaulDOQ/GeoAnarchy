package me.rauldoq.geoAnarchy.game;

import me.rauldoq.geoAnarchy.GeoAnarchy;
import me.rauldoq.geoAnarchy.config.Messages;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityExhaustionEvent;
import org.bukkit.event.entity.EntityExhaustionEvent.ExhaustionReason;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.CraftingRecipe;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.ShapelessRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.components.FoodComponent;
import org.bukkit.inventory.recipe.CraftingBookCategory;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.bukkit.Material.*;

/**
 * t168: seven Brazilian dishes, made on the crafting table from vanilla food. Each one is bread or a mushroom stew
 * underneath, so eating, the bowl coming back and Bedrock work as in vanilla; on top it has its own name, hunger,
 * saturation, a hidden mark and, once GeoRoster's pack has it, its own picture (dishes.pictures in config.yml).
 * <p>
 * Eating one gives one small effect, never while the player is combat-tagged (the food still fills). The game itself
 * never shortens a stronger or longer effect the player already has. Feijoada's effect is our own: for a while,
 * walking, sprinting, swimming, jumping, crouching and mining use no hunger. Healing, fighting, taking damage and the
 * Hunger effect still do, or a full saturation bar would mean fast healing in a fight.
 */
public final class Dishes implements Listener {

    /** Feijoada's own effect: no hunger from moving or mining. */
    static final String NO_HUNGER = "sem_fome";

    /** The recipes and default numbers. The numbers can be changed in config.yml, the recipes only in a new version. */
    public enum Dish {
        FEIJOADA(MUSHROOM_STEW, 1, 10, 12.0, NO_HUNGER, 120, false, BOWL, COOKED_PORKCHOP, COCOA_BEANS, COCOA_BEANS),
        PAO_DE_QUEIJO(BREAD, 4, 6, 7.2, "night_vision", 90, false, BAKED_POTATO, BAKED_POTATO, EGG, MILK_BUCKET),
        BRIGADEIRO(BREAD, 4, 6, 7.2, "jump_boost", 30, false, COCOA_BEANS, COCOA_BEANS, SUGAR, SUGAR, MILK_BUCKET),
        COXINHA(BREAD, 2, 7, 8.4, "slow_falling", 30, false, COOKED_CHICKEN, WHEAT, WHEAT, EGG),
        TAPIOCA(BREAD, 1, 7, 8.4, "dolphins_grace", 45, false, POTATO, POTATO, SWEET_BERRIES),
        // one column, like a skewer: beef on top, porkchop in the middle, the stick at the bottom
        CHURRASCO(BREAD, 2, 9, 12.8, "luck", 120, true, COOKED_BEEF, COOKED_PORKCHOP, STICK),
        ACAI(MUSHROOM_STEW, 1, 7, 8.4, "speed", 30, false, BOWL, SWEET_BERRIES, SWEET_BERRIES, SWEET_BERRIES, SUGAR);

        final Material base;
        final int count;
        final int hunger;
        final double saturation;
        /** A vanilla effect's name, or NO_HUNGER. */
        final String effect;
        final int seconds;
        /** True: the ingredients go in one column, top to bottom. False: anywhere on the table. */
        final boolean column;
        final List<Material> ingredients;

        Dish(Material base, int count, int hunger, double saturation, String effect, int seconds, boolean column,
             Material... ingredients) {
            this.base = base;
            this.count = count;
            this.hunger = hunger;
            this.saturation = saturation;
            this.effect = effect;
            this.seconds = seconds;
            this.column = column;
            this.ingredients = List.of(ingredients);
        }

        /** "pao_de_queijo": the hidden mark, the name in config.yml and messages.yml, and the picture's name. */
        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }

        /** The bowls stack to 16 (vanilla soups to 1), the rest to 64. */
        int stack() {
            return base == MUSHROOM_STEW ? 16 : 64;
        }

        static Dish of(String id) {
            return Arrays.stream(values()).filter(dish -> dish.id().equalsIgnoreCase(id)).findFirst().orElse(null);
        }
    }

    /** What eating a dish gives: an effect for so many seconds, at amplifier 0 (level I) or 1 (level II). */
    record Effect(String type, int seconds, int amplifier) {
    }

    private final GeoAnarchy plugin;
    private final NamespacedKey dishKey;
    private final NamespacedKey fullUntil;
    private final List<NamespacedKey> recipes = new ArrayList<>();

    public Dishes(GeoAnarchy plugin) {
        this.plugin = plugin;
        this.dishKey = new NamespacedKey(plugin, "dish");
        this.fullUntil = new NamespacedKey(plugin, "dish_full_until");
    }

    // The numbers in config.yml (dishes.<id>.hunger and so on), kept inside safe limits: never above a golden carrot's
    // saturation, and short effects only.
    static int hunger(ConfigurationSection c, Dish dish) {
        return Math.max(1, Math.min(20, c.getInt(key(dish, "hunger"), dish.hunger)));
    }

    static double saturation(ConfigurationSection c, Dish dish) {
        return Math.max(0, Math.min(14.4, c.getDouble(key(dish, "saturation"), dish.saturation)));
    }

    static int seconds(ConfigurationSection c, Dish dish) {
        return Math.max(30, Math.min(120, c.getInt(key(dish, "seconds"), dish.seconds)));
    }

    static int level(ConfigurationSection c, Dish dish) {
        return Math.max(1, Math.min(2, c.getInt(key(dish, "level"), 1)));
    }

    private static String key(Dish dish, String what) {
        return "dishes." + dish.id() + "." + what;
    }

    /** What eating this dish gives now, or null while combat-tagged: then the food only fills. */
    static Effect effect(ConfigurationSection c, Dish dish, boolean inCombat) {
        return inCombat ? null : new Effect(dish.effect, seconds(c, dish), level(c, dish) - 1);
    }

    /**
     * Hunger lost to moving or mining: what feijoada takes away and coffee slows. Never healing (REGEN), fighting
     * (ATTACK), taking damage (DAMAGED) or the Hunger effect, so neither ever makes healing in a fight cheaper.
     */
    static boolean movingOrMining(ExhaustionReason reason) {
        return switch (reason) {
            case WALK, SPRINT, SWIM, JUMP, JUMP_SPRINT, CROUCH, BLOCK_MINED, WALK_ON_WATER, WALK_UNDERWATER -> true;
            default -> false;
        };
    }

    /** A new dish with the numbers config.yml has now. One already made keeps the numbers it was made with. */
    public ItemStack item(Dish dish) {
        ConfigurationSection c = plugin.getConfig();
        Messages texts = plugin.messages();
        String text = "dish." + dish.id() + ".";
        ItemStack item = new ItemStack(dish.base);
        ItemMeta meta = item.getItemMeta();
        // the item's own name, not a custom one: an anvil rename goes over it
        meta.itemName(texts.game("dish." + dish.id() + ".name"));
        meta.lore(Stream.of("origin", "effect", "note")
                .map(line -> texts.game(text + line).decoration(TextDecoration.ITALIC, false)).toList());
        FoodComponent food = meta.getFood();
        food.setNutrition(hunger(c, dish));
        food.setSaturation((float) saturation(c, dish));
        meta.setFood(food);
        meta.setMaxStackSize(dish.stack());
        // Its own picture from GeoRoster's pack. Off until the pack has it: a model the game doesn't know shows as the
        // purple and black square, while without one the dish looks like its bread or stew.
        if (c.getBoolean("dishes.pictures", true)) {
            meta.setItemModel(new NamespacedKey("geoanarchy", "dish_" + dish.id()));
        }
        meta.getPersistentDataContainer().set(dishKey, PersistentDataType.STRING, dish.id());
        item.setItemMeta(meta);
        return item;
    }

    /** Puts the recipes into the game, after taking out the ones from before. Nothing while dishes.enabled is false. */
    public void register() {
        unregister();
        if (!plugin.getConfig().getBoolean("dishes.enabled", true)) {
            return;
        }
        for (Dish dish : Dish.values()) {
            NamespacedKey key = new NamespacedKey(plugin, "dish_" + dish.id());
            ItemStack result = item(dish);
            result.setAmount(dish.count);
            CraftingRecipe recipe;
            if (dish.column) {
                ShapedRecipe shaped = new ShapedRecipe(key, result).shape("A", "B", "C");
                for (int row = 0; row < 3; row++) {
                    shaped.setIngredient("ABC".charAt(row), choice(dish.ingredients.get(row)));
                }
                recipe = shaped;
            } else {
                ShapelessRecipe shapeless = new ShapelessRecipe(key, result);
                dish.ingredients.forEach(ingredient -> shapeless.addIngredient(choice(ingredient)));
                recipe = shapeless;
            }
            recipe.setCategory(CraftingBookCategory.MISC);
            Bukkit.addRecipe(recipe);
            recipes.add(key);
        }
        // A reload with players online: their games are told about the recipes again.
        if (!Bukkit.getOnlinePlayers().isEmpty()) {
            Bukkit.getOnlinePlayers().forEach(player -> player.discoverRecipes(recipes));
            Bukkit.updateRecipes();
        }
    }

    /** Any of the three eggs of 1.21.5 and later. */
    private static RecipeChoice choice(Material material) {
        return material == EGG ? new RecipeChoice.MaterialChoice(EGG, BROWN_EGG, BLUE_EGG)
                : new RecipeChoice.MaterialChoice(material);
    }

    public void unregister() {
        recipes.forEach(Bukkit::removeRecipe);
        recipes.clear();
    }

    /** /geoanarchy prato <jogador> <id> [quantidade]: dishes for tests or an event prize. */
    public void command(CommandSender sender, String[] args) {
        Player player = args.length == 3 || args.length == 4 ? Bukkit.getPlayerExact(args[1]) : null;
        Dish dish = player == null ? null : Dish.of(args[2]);
        int amount;
        try {
            amount = args.length == 4 ? Integer.parseInt(args[3].trim()) : 1;
        } catch (NumberFormatException notANumber) {
            amount = 0;
        }
        if (dish == null || amount < 1 || amount > 64) {
            plugin.messages().send(sender, "dish-usage", "dishes", ids());
            return;
        }
        ItemStack one = item(dish);
        for (int i = 0; i < amount; i++) {
            player.getInventory().addItem(one.clone()).values()
                    .forEach(left -> player.getWorld().dropItem(player.getLocation(), left));
        }
        plugin.messages().send(sender, "dish-given", "amount", String.valueOf(amount), "dish", dish.id(),
                "player", player.getName());
    }

    /** The ids for the command's usage and tab list. */
    public static String ids() {
        return Arrays.stream(Dish.values()).map(Dish::id).collect(Collectors.joining(", "));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEat(PlayerItemConsumeEvent event) {
        Dish dish = Dish.of(event.getItem().getPersistentDataContainer().get(dishKey, PersistentDataType.STRING));
        if (dish == null || !plugin.getConfig().getBoolean("dishes.enabled", true)) {
            return;
        }
        Player player = event.getPlayer();
        Effect effect = effect(plugin.getConfig(), dish, Drunk.inCombat(player));
        if (effect == null) {
            plugin.messages().send(player, "dish-in-combat");
        } else if (effect.type().equals(NO_HUNGER)) {
            PersistentDataContainer data = player.getPersistentDataContainer();
            long end = System.currentTimeMillis() + effect.seconds() * 1000L;
            Long current = data.get(fullUntil, PersistentDataType.LONG);
            if (current == null || current < end) {
                data.set(fullUntil, PersistentDataType.LONG, end);
            }
        } else {
            PotionEffectType type = Registry.MOB_EFFECT.get(NamespacedKey.minecraft(effect.type()));
            if (type != null) {
                // not "ambient" (a beacon's faint particles and framed icon): looks like any other potion effect
                player.addPotionEffect(new PotionEffect(type, effect.seconds() * 20, effect.amplifier(), false, true, true));
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onExhaustion(EntityExhaustionEvent event) {
        if (event.getEntity() instanceof Player player && movingOrMining(event.getExhaustionReason())) {
            Long end = player.getPersistentDataContainer().get(fullUntil, PersistentDataType.LONG);
            if (end != null && end > System.currentTimeMillis()) {
                event.setExhaustion(0);
            }
        }
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        event.getPlayer().getPersistentDataContainer().remove(fullUntil);
    }

    /** So the recipes show in the recipe book without the player having to find them. */
    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        event.getPlayer().discoverRecipes(recipes);
    }
}
