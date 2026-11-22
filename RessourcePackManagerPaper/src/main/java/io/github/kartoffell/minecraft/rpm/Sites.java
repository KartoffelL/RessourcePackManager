package io.github.kartoffell.minecraft.rpm;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.sound.Sound.Source;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minecraft.network.chat.ClickEvent;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryInteractEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class Sites {

    private List<Inventory> sites = new ArrayList<>();

    public void generateSites(CustomItemContainer icc, CustomSoundContainer scc, CustomBlockContainer bcc) {
        //Item preparation
        var space = new ItemStack(Material.LIGHT_GRAY_STAINED_GLASS_PANE, 1);
        {
            var meta = space.getItemMeta();
            meta.displayName(Component.text(""));
            var c = meta.getCustomModelDataComponent();
            c.setFloats(List.of(-55f));
            meta.setCustomModelDataComponent(c);
            meta.setMaxStackSize(1);
            space.setItemMeta(meta);
        }
        //
        List<ItemStack> stacks = new ArrayList<>();
        { //Custom Items
            CustomItem[] lst = icc.getParsedItems().values().toArray(CustomItem[]::new);
            Arrays.sort(lst, (a, b) -> {
                return a.getSortAlphabeticalScore() - b.getSortAlphabeticalScore();
            });
            for (var a : lst)
                stacks.add(a.getItem());
        }
        { //Custom Sounds
            CustomSound[] lst = scc.getSounds().toArray(CustomSound[]::new);
            Arrays.sort(lst, (a, b) -> {
                return a.getSortAlphabeticalScore() - b.getSortAlphabeticalScore();
            });
            for (var a : lst) {
                var s = new ItemStack(Material.PINK_STAINED_GLASS_PANE);
                var m = s.getItemMeta();
                var mc = m.getCustomModelDataComponent();
                mc.setFloats(List.of(-58f));
                mc.setStrings(List.of(a.getName().toString()));
                m.setCustomModelDataComponent(mc);
                m.displayName(Component.text(a.getDataName() + " (" + a.getCategory() + ")"));
                s.setItemMeta(m);
                stacks.add(s);
            }
        }
        { //Custom Blocks
            CustomBlock[] lst = bcc.getBlocks().toArray(CustomBlock[]::new);
            Arrays.sort(lst, (a, b) -> {
                return a.getSortAlphabeticalScore() - b.getSortAlphabeticalScore();
            });
//			for(var a : lst) //No custom blocks for now...
//				stacks.add(Bukkit.getItemFactory().createItemStack("note_block[block_state={powered:\"true\",note:\""
//			+CustomBlockContainer.getNote(a.getIndex())
//			+"\",instrument:\""+CustomBlockContainer.getInstrument(a.getIndex())+"\"}]"));
        }

        final int rowsPerS = 5;
        int total = (int) Math.ceil(stacks.size() / 9.0);
        int ss = (int) Math.ceil((double) total / rowsPerS);
        for (int s = 0; s < ss; s++) {
            int requireds = Math.min((total - s * rowsPerS), rowsPerS);
            boolean hasBack = s != 0;
            boolean hasforward = s != ss - 1;
            Inventory inv = Bukkit.createInventory(null, 9 * (requireds + 1), Component.text("Custom Items"));
            for (int i = s * rowsPerS * 9; i < s * rowsPerS * 9 + Math.min(rowsPerS * 9, stacks.size() - s * rowsPerS * 9); i++) {
                var d = stacks.get(i);
                d.setAmount(d.getMaxStackSize());
                inv.addItem(d);
            }
            for (int i = stacks.size() - s * rowsPerS * 9; i < rowsPerS * 9; i++)
                inv.addItem(space);

            if (hasBack) {
                var back = new ItemStack(Material.TRIAL_KEY, 1);
                var meta = back.getItemMeta();
                meta.displayName(Component.text("<-").color(NamedTextColor.AQUA));
                var c = meta.getCustomModelDataComponent();
                c.setFloats(List.of(-53f));
                meta.setCustomModelDataComponent(c);
                back.setItemMeta(meta);
                inv.setItem(requireds * 9, back);
            }
            if (hasforward) {
                var forw = new ItemStack(Material.TRIAL_KEY, 1);
                var meta = forw.getItemMeta();
                meta.displayName(Component.text("->").color(NamedTextColor.AQUA));
                var c = meta.getCustomModelDataComponent();
                c.setFloats(List.of(-54f));
                meta.setCustomModelDataComponent(c);
                forw.setItemMeta(meta);
                inv.setItem(requireds * 9 + 8, forw);
            }
            {
                for (int i = hasBack ? 1 : 0; i < 8 + (hasforward ? 0 : 1); i++)
                    inv.setItem(requireds * 9 + i, space);
            }
            sites.add(inv);
        }
    }

    public void handleClick(InventoryInteractEvent eventA, Main main) {
        if(main == null)
        if (match(eventA.getInventory()) != null) { //Copy item or flip to next page
            eventA.setResult(org.bukkit.event.Event.Result.DENY);
            if(eventA instanceof InventoryClickEvent event) {
                if (event.getCurrentItem() != null) {
                    if (event.getCurrentItem().getItemMeta().hasCustomModelDataComponent()) {
                        var flags = event.getCurrentItem().getItemMeta().getCustomModelDataComponent().getFloats();
                        var strs = event.getCurrentItem().getItemMeta().getCustomModelDataComponent().getStrings();
                        if (flags.size() > 0)
                            if (flags.get(0) == -53) {
                                main.updateInventoryShow((Player) event.getWhoClicked(), event.getCursor(), getSites().get(getSites().indexOf(event.getClickedInventory()) - 1));
                                return;
                            } else if (flags.get(0) == -54) {
                                main.updateInventoryShow((Player) event.getWhoClicked(), event.getCursor(), getSites().get(getSites().indexOf(event.getClickedInventory()) + 1));
                                return;
                            } else if (flags.get(0) == -55) return; //Do nothing
                            else if (flags.get(0) == -58) { //Play sound
                                String sound = strs.get(0);
                                var s = Sound.sound(Key.key(sound), Source.MASTER, 1, 1);
                                if (event.isRightClick())
                                    event.getWhoClicked().stopSound(s);
                                else
                                    event.getWhoClicked().playSound(s);
                            } else
                                event.getWhoClicked().getInventory().addItem(event.getCurrentItem());
                    } else
                        event.getWhoClicked().getInventory().addItem(event.getCurrentItem());
                }
            }
        }
    }

    public Inventory match(Inventory i) {
        for (Inventory iv : sites)
            if (iv == i)
                return iv;
        return null;
    }

    public List<Inventory> getSites() {
        return sites;
    }

}
