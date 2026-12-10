package me.rauldoq.geoAnarchy.game;

import me.rauldoq.geoAnarchy.game.Dishes.Dish;
import me.rauldoq.geoAnarchy.game.Dishes.Effect;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.entity.EntityExhaustionEvent.ExhaustionReason;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.bukkit.Material.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DishesTest {

    private static final YamlConfiguration SHIPPED =
            YamlConfiguration.loadConfiguration(new File("src/main/resources/config.yml"));

    /** The ingredients as counts, so a shapeless recipe reads the same in any order. */
    private static Map<Material, Long> counts(Dish dish) {
        return dish.ingredients.stream().collect(Collectors.groupingBy(Function.identity(), TreeMap::new, Collectors.counting()));
    }

    @Test
    void recipesAreTheOnesTheOwnerAccepted() {
        assertEquals(Map.of(BOWL, 1L, COOKED_PORKCHOP, 1L, COCOA_BEANS, 2L), counts(Dish.FEIJOADA));
        assertEquals(Map.of(BAKED_POTATO, 2L, EGG, 1L, MILK_BUCKET, 1L), counts(Dish.PAO_DE_QUEIJO));
        assertEquals(Map.of(COCOA_BEANS, 2L, SUGAR, 2L, MILK_BUCKET, 1L), counts(Dish.BRIGADEIRO));
        assertEquals(Map.of(COOKED_CHICKEN, 1L, WHEAT, 2L, EGG, 1L), counts(Dish.COXINHA));
        assertEquals(Map.of(POTATO, 2L, SWEET_BERRIES, 1L), counts(Dish.TAPIOCA));
        assertEquals(Map.of(BOWL, 1L, SWEET_BERRIES, 3L, SUGAR, 1L), counts(Dish.ACAI));
        // the skewer: one column, beef on top, porkchop in the middle, the stick at the bottom
        assertTrue(Dish.CHURRASCO.column);
        assertEquals(List.of(COOKED_BEEF, COOKED_PORKCHOP, STICK), Dish.CHURRASCO.ingredients);
        for (Dish dish : Dish.values()) {
            assertEquals(dish == Dish.CHURRASCO, dish.column, dish + " is shapeless");
            assertTrue(dish.ingredients.size() <= 9, dish + " fits the crafting table");
        }
    }

    @Test
    void recipesMakeTheRightItemsAndCounts() {
        Map<Dish, Integer> made = Map.of(Dish.FEIJOADA, 1, Dish.PAO_DE_QUEIJO, 4, Dish.BRIGADEIRO, 4, Dish.COXINHA, 2,
                Dish.TAPIOCA, 1, Dish.CHURRASCO, 2, Dish.ACAI, 1);
        for (Dish dish : Dish.values()) {
            assertEquals(made.get(dish), dish.count, dish + " makes");
            assertEquals(dish == Dish.FEIJOADA || dish == Dish.ACAI ? MUSHROOM_STEW : BREAD, dish.base, dish + " is made of");
        }
        assertEquals("pao_de_queijo", Dish.PAO_DE_QUEIJO.id());
        assertEquals(Dish.ACAI, Dish.of("ACAI"));
        assertNull(Dish.of("pizza"));
        assertNull(Dish.of(null));
    }

    @Test
    void noTwoDishesShareARecipe() {
        Set<Map<Material, Long>> seen = new HashSet<>();
        for (Dish dish : Dish.values()) {
            assertTrue(seen.add(counts(dish)), dish + " has the same ingredients as another dish");
        }
    }

    @Test
    void bowlsStackToSixteenAndTheRestToSixtyFour() {
        for (Dish dish : Dish.values()) {
            assertEquals(dish == Dish.FEIJOADA || dish == Dish.ACAI ? 16 : 64, dish.stack(), dish + " stacks to");
        }
    }

    @Test
    void eatingGivesEachDishItsEffect() {
        assertEquals(new Effect(Dishes.NO_HUNGER, 120, 0), Dishes.effect(SHIPPED, Dish.FEIJOADA, false));
        assertEquals(new Effect("night_vision", 90, 0), Dishes.effect(SHIPPED, Dish.PAO_DE_QUEIJO, false));
        assertEquals(new Effect("jump_boost", 30, 0), Dishes.effect(SHIPPED, Dish.BRIGADEIRO, false));
        assertEquals(new Effect("slow_falling", 30, 0), Dishes.effect(SHIPPED, Dish.COXINHA, false));
        assertEquals(new Effect("dolphins_grace", 45, 0), Dishes.effect(SHIPPED, Dish.TAPIOCA, false));
        assertEquals(new Effect("luck", 120, 0), Dishes.effect(SHIPPED, Dish.CHURRASCO, false));
        assertEquals(new Effect("speed", 30, 0), Dishes.effect(SHIPPED, Dish.ACAI, false));
    }

    @Test
    void noEffectWhileCombatTagged() {
        for (Dish dish : Dish.values()) {
            assertNull(Dishes.effect(SHIPPED, dish, true), dish + " gives nothing in combat");
        }
    }

    @Test
    void feijoadaTakesAwayOnlyTheHungerOfMovingAndMining() {
        Set<ExhaustionReason> zeroed = EnumSet.of(ExhaustionReason.WALK, ExhaustionReason.SPRINT, ExhaustionReason.SWIM,
                ExhaustionReason.JUMP, ExhaustionReason.JUMP_SPRINT, ExhaustionReason.CROUCH, ExhaustionReason.BLOCK_MINED,
                ExhaustionReason.WALK_ON_WATER, ExhaustionReason.WALK_UNDERWATER);
        for (ExhaustionReason reason : ExhaustionReason.values()) {
            assertEquals(zeroed.contains(reason), Dishes.movingOrMining(reason), reason.name());
        }
        // healing, fighting, damage and the Hunger effect always cost hunger
        for (ExhaustionReason reason : List.of(ExhaustionReason.REGEN, ExhaustionReason.ATTACK, ExhaustionReason.DAMAGED,
                ExhaustionReason.HUNGER_EFFECT, ExhaustionReason.UNKNOWN)) {
            assertFalse(Dishes.movingOrMining(reason), reason.name());
        }
    }

    @Test
    void shippedNumbersMatchTheCodeAndBeatBread() {
        for (Dish dish : Dish.values()) {
            assertEquals(dish.hunger, Dishes.hunger(SHIPPED, dish), dish + " hunger in config.yml");
            assertEquals(dish.saturation, Dishes.saturation(SHIPPED, dish), 1e-9, dish + " saturation in config.yml");
            assertEquals(dish.seconds, Dishes.seconds(SHIPPED, dish), dish + " seconds in config.yml");
            assertEquals(1, Dishes.level(SHIPPED, dish), dish + " level in config.yml");
            assertTrue(dish.hunger > 5, dish + " fills more than bread");
            assertTrue(dish.saturation <= 14.4, dish + " stays under a golden carrot");
        }
        assertTrue(SHIPPED.getBoolean("dishes.enabled"));
        assertTrue(SHIPPED.getBoolean("dishes.pictures"), "pictures on: they go live with GeoRoster 2.22.0's pack");
    }

    @Test
    void mistypedNumbersAreKeptInside() throws Exception {
        YamlConfiguration typo = new YamlConfiguration();
        typo.loadFromString("dishes:\n  acai: {hunger: 99, saturation: 50, seconds: 600, level: 7}\n"
                + "  coxinha: {hunger: 0, saturation: -1, seconds: 5, level: 0}\n");
        assertEquals(20, Dishes.hunger(typo, Dish.ACAI));
        assertEquals(14.4, Dishes.saturation(typo, Dish.ACAI));
        assertEquals(120, Dishes.seconds(typo, Dish.ACAI));
        assertEquals(new Effect("speed", 120, 1), Dishes.effect(typo, Dish.ACAI, false));
        assertEquals(1, Dishes.hunger(typo, Dish.COXINHA));
        assertEquals(0, Dishes.saturation(typo, Dish.COXINHA));
        assertEquals(30, Dishes.seconds(typo, Dish.COXINHA));
        assertEquals(1, Dishes.level(typo, Dish.COXINHA));
    }

    @Test
    void aFileWithoutTheDishesSectionUsesTheDefaults() throws Exception {
        YamlConfiguration empty = new YamlConfiguration();
        empty.loadFromString("vip:\n  days-per-month: 30\n");
        assertEquals(10, Dishes.hunger(empty, Dish.FEIJOADA));
        assertEquals(12.8, Dishes.saturation(empty, Dish.CHURRASCO));
        assertEquals(new Effect("luck", 120, 0), Dishes.effect(empty, Dish.CHURRASCO, false));
    }
}
