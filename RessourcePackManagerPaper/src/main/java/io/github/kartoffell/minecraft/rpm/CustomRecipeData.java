package io.github.kartoffell.minecraft.rpm;

import org.bukkit.Bukkit;
import org.bukkit.EntityEffect;
import org.bukkit.NamespacedKey;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerItemDamageEvent;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.RecipeChoice.ExactChoice;
import org.bukkit.inventory.meta.Damageable;

public record CustomRecipeData(Recipe recipe, NamespacedKey key, CustomRecipeItemProcessor[] processors) {

    public static interface CustomRecipeItemProcessor {

        public static final CustomRecipeItemProcessor EMPTY = (_, a, _, _, _) -> a;

        public static CustomRecipeItemProcessor DAMAGE(int amount, RecipeChoice ci) {
            java.util.Random r = new java.util.Random();
            return (orig, itm, _, p, _) -> {
                if (!ci.test(orig))
                    return itm;
                if (itm == null)
                    itm = orig;
                var meta = itm.getItemMeta();
                if (meta instanceof Damageable dam) {
                    int actualDamage = 0;
                    var unb = dam.getEnchants().getOrDefault(Enchantment.UNBREAKING, 0);
                    double prob = 1.0 / (unb + 1);
                    if (r.nextDouble() < prob)
                        actualDamage = amount;
                    var event = new PlayerItemDamageEvent(p, itm, actualDamage, amount);
                    Bukkit.getServer().getPluginManager().callEvent(event);
                    if (event.isCancelled())
                        return itm;
                    int newDamage = dam.getDamage() + event.getDamage();
                    if (dam.hasMaxDamage())
                        if (newDamage > dam.getMaxDamage()) {
                            p.playEffect(EntityEffect.BREAK_EQUIPMENT_MAIN_HAND);
                            return org.bukkit.inventory.ItemStack.empty();
                        }
                    dam.setDamage(newDamage);
                    itm.setItemMeta(dam);
                }
                return itm;
            };
        }

        public static CustomRecipeItemProcessor KEEP(RecipeChoice ci) {
            return (orig, itm, _, _, _) -> {
                if (!ci.test(orig))
                    return itm;
                if (itm == null)
                    itm = orig;
                return itm;
            };
        }

        public org.bukkit.inventory.ItemStack accept(org.bukkit.inventory.ItemStack prev, org.bukkit.inventory.ItemStack coming, CustomRecipeData data, Player p, CustomItemContainer container);
    }

}
