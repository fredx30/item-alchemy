package net.pitan76.itemalchemy.emc.generator;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.world.item.Item;
import net.pitan76.itemalchemy.EMCManager;
import net.pitan76.itemalchemy.ItemAlchemy;
import net.pitan76.mcpitanlib.api.util.CompatIdentifier;
import net.pitan76.mcpitanlib.api.util.item.ItemUtil;
import net.pitan76.mcpitanlib.midohra.recipe.entry.RecipeEntry;
import net.pitan76.mcpitanlib.midohra.resource.Resource;
import net.pitan76.mcpitanlib.midohra.resource.ResourceManager;
import net.pitan76.mcpitanlib.midohra.world.ServerWorld;

import java.util.*;

/**
 * Derives EMC from every recipe whose JSON names item inputs and one item result, whatever
 * its type, so machine recipes from other mods (alloy furnaces, presses, energizers) count
 * too. Runs after the crafting, stonecutting and smelting generators. It gives EMC to items
 * that have none and lowers a value an earlier generator derived when another recipe makes
 * the item for less, so the cheapest recipe sets the value. Values from the config file and
 * the defaults are never changed. It repeats until a pass changes nothing, so long chains
 * resolve.
 *
 * Ingredients are read as "item", "#tag", a list of those, or an object with "ingredient",
 * "item" or "tag", with an optional "count". A result with "percentages" counts as its
 * expected yield.
 */
public class RecipeJsonEMCGenerator implements IEMCGenerator {

    private static final int MAX_PASSES = 64;

    /** Recipe types whose JSON does not describe a plain inputs-to-output conversion. */
    private static final Set<String> SKIPPED_TYPES = new HashSet<>(Arrays.asList(
            "minecraft:brewing",
            "minecraft:smithing_trim",
            "minecraft:crafting_imbue",
            "minecraft:crafting_dye",
            "minecraft:crafting_decorated_pot"
    ));

    private static final Map<String, JsonObject> recipeJsons = new HashMap<>();
    private static final Gson GSON = new Gson();

    /** Reads every recipe JSON in the data packs; called on each data reload. */
    public static void load(ResourceManager resourceManager) {
        recipeJsons.clear();
        Map<CompatIdentifier, Resource> resources = resourceManager.findResources("recipe", ".json");
        if (resources == null) return;

        resources.forEach((resourceId, resource) -> {
            String path = resourceId.getPath();
            if (!path.startsWith("recipe/") || !path.endsWith(".json")) return;
            String id = resourceId.getNamespace() + ":" + path.substring("recipe/".length(), path.length() - ".json".length());
            try {
                JsonObject json = GSON.fromJson(resource.getContent(), JsonObject.class);
                if (json != null) recipeJsons.put(id, json);
            } catch (Exception e) {
                ItemAlchemy.INSTANCE.warn("Skipping recipe " + id + " for EMC: " + e.getMessage());
            }
        });
    }

    private static final class Input {
        final List<Item> options;
        final long count;

        Input(List<Item> options, long count) {
            this.options = options;
            this.count = count;
        }
    }

    private static final class Conversion {
        final Item output;
        final double outputCount;
        final List<Input> inputs;

        Conversion(Item output, double outputCount, List<Input> inputs) {
            this.output = output;
            this.outputCount = outputCount;
            this.inputs = inputs;
        }
    }

    @Override
    public void generate(ServerWorld world) {
        // Only recipes the server actually loaded, so ones disabled by a condition are left out.
        Set<String> loaded = new HashSet<>();
        for (RecipeEntry entry : world.getRecipeManager().getRecipeEntries()) {
            try {
                loaded.add(entry.getId().toString());
            } catch (Exception ignore) {}
        }

        List<Conversion> conversions = new ArrayList<>();
        for (Map.Entry<String, JsonObject> entry : recipeJsons.entrySet()) {
            if (!loaded.isEmpty() && !loaded.contains(entry.getKey())) continue;
            try {
                Conversion conversion = parse(entry.getValue());
                if (conversion != null) conversions.add(conversion);
            } catch (Exception ignore) {}
        }

        int added = 0, lowered = 0, pass = 0;
        for (; pass < MAX_PASSES; pass++) {
            Map<Item, Long> found = new LinkedHashMap<>();
            for (Conversion conversion : conversions) {
                if (EMCManager.isFixed(conversion.output)) continue;

                long sum = 0;
                boolean complete = true;
                for (Input input : conversion.inputs) {
                    long cheapest = Long.MAX_VALUE;
                    for (Item option : input.options) {
                        // A recipe that accepts its own output (a crystal grown from a crystal, a
                        // bundle dyed from any bundle) must not price the output by itself.
                        if (option == conversion.output) continue;
                        long emc = EMCManager.get(option);
                        if (emc > 0 && emc < cheapest) cheapest = emc;
                    }
                    if (cheapest == Long.MAX_VALUE) {
                        complete = false;
                        break;
                    }
                    sum += cheapest * input.count;
                }
                if (!complete || sum <= 0) continue;

                long value = Math.max(1, (long) Math.floor(sum / conversion.outputCount));
                found.merge(conversion.output, value, Math::min);
            }

            boolean changed = false;
            for (Map.Entry<Item, Long> e : found.entrySet()) {
                if (!EMCManager.contains(e.getKey())) {
                    EMCManager.add(e.getKey(), e.getValue());
                    added++;
                    changed = true;
                } else if (e.getValue() < EMCManager.get(e.getKey())) {
                    EMCManager.set(e.getKey(), e.getValue());
                    lowered++;
                    changed = true;
                }
            }
            if (!changed) break;
        }

        ItemAlchemy.INSTANCE.info("EMC from recipe files: " + added + " items added, " + lowered + " lowered, from "
                + conversions.size() + " recipes in " + pass + " passes" + (pass == MAX_PASSES ? " (stopped at the limit)" : ""));
    }

    private static Conversion parse(JsonObject json) {
        String type = json.has("type") ? json.get("type").getAsString() : "";
        if (SKIPPED_TYPES.contains(type) || type.startsWith("minecraft:crafting_special_")) return null;

        // Result: {"id", "count"} or, for chance-based machines, {"percentages": [...], "result": {"id", "count"}}.
        if (!json.has("result") || !json.get("result").isJsonObject()) return null;
        JsonObject result = json.getAsJsonObject("result");
        double chance = 1;
        if (result.has("result") && result.get("result").isJsonObject()) {
            if (result.has("percentages")) {
                chance = 0;
                for (JsonElement p : result.getAsJsonArray("percentages")) chance += p.getAsDouble();
            }
            result = result.getAsJsonObject("result");
        }
        if (!result.has("id")) return null;
        String outputId = result.get("id").getAsString();
        if (!ItemUtil.isExist(CompatIdentifier.of(outputId))) return null;
        double outputCount = (result.has("count") ? result.get("count").getAsInt() : 1) * chance;
        if (outputCount <= 0) return null;

        List<Input> inputs = new ArrayList<>();
        if (json.has("pattern") && json.has("key")) {
            Map<Character, Integer> counts = new HashMap<>();
            for (JsonElement row : json.getAsJsonArray("pattern"))
                for (char c : row.getAsString().toCharArray())
                    if (c != ' ') counts.merge(c, 1, Integer::sum);
            JsonObject key = json.getAsJsonObject("key");
            for (Map.Entry<Character, Integer> e : counts.entrySet()) {
                JsonElement ingredient = key.get(String.valueOf(e.getKey()));
                if (ingredient == null) return null;
                inputs.add(new Input(options(ingredient), e.getValue()));
            }
        } else if (json.has("ingredients") && json.get("ingredients").isJsonArray()) {
            for (JsonElement ingredient : json.getAsJsonArray("ingredients"))
                inputs.add(new Input(options(ingredient), count(ingredient)));
        } else if (type.equals("energizedpower:press_mold_maker") && json.has("clayCount")) {
            inputs.add(new Input(Collections.singletonList(ItemUtil.fromId("minecraft:clay_ball")), json.get("clayCount").getAsInt()));
        } else {
            for (String k : new String[]{"ingredient", "input", "material", "base", "addition", "template"}) {
                if (json.has(k)) inputs.add(new Input(options(json.get(k)), count(json.get(k))));
            }
        }

        if (inputs.isEmpty()) return null;
        for (Input input : inputs) {
            if (input.options.isEmpty()) return null;
        }
        return new Conversion(ItemUtil.fromId(CompatIdentifier.of(outputId)), outputCount, inputs);
    }

    private static long count(JsonElement ingredient) {
        if (ingredient.isJsonObject() && ingredient.getAsJsonObject().has("count"))
            return ingredient.getAsJsonObject().get("count").getAsLong();
        return 1;
    }

    private static List<Item> options(JsonElement ingredient) {
        List<Item> items = new ArrayList<>();
        if (ingredient == null || ingredient.isJsonNull()) return items;

        if (ingredient.isJsonArray()) {
            for (JsonElement e : (JsonArray) ingredient) items.addAll(options(e));
            return items;
        }
        if (ingredient.isJsonObject()) {
            JsonObject o = ingredient.getAsJsonObject();
            if (o.has("ingredient")) return options(o.get("ingredient"));
            if (o.has("item")) return options(o.get("item"));
            if (o.has("tag")) return tag(o.get("tag").getAsString());
            return items; // fluids and custom ingredient types
        }

        String s = ingredient.getAsString();
        if (s.startsWith("#")) return tag(s.substring(1));
        if (ItemUtil.isExist(CompatIdentifier.of(s))) items.add(ItemUtil.fromId(CompatIdentifier.of(s)));
        return items;
    }

    private static List<Item> tag(String id) {
        try {
            return new ArrayList<>(ItemUtil.getInTag(CompatIdentifier.of(id)));
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    @Override
    public CompatIdentifier getId() {
        return CompatIdentifier.of("recipe_json");
    }
}
