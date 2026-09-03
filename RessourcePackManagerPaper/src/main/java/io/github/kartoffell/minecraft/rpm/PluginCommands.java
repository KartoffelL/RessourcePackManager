package Kartoffel.Licht.minecraft.ressourcepackmanager;

import Kartoffel.Licht.minecraft.ressourcepackmanager.Main.Messages;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import io.papermc.paper.command.brigadier.argument.CustomArgumentType;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.minecraft.server.MinecraftServer;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.NonNull;

import java.io.IOException;
import java.util.Objects;

public class PluginCommands {


    private static ArgumentType<ItemStack> CUSTOM_ITEM_ARGUMENT_TYPE = new CustomArgumentType<ItemStack, ItemStack>() {

        private CustomItemParser itemparser = new CustomItemParser(MinecraftServer.getServer().registryAccess());

        @Override
        public ItemStack parse(StringReader reader) throws CommandSyntaxException {
            return itemparser.parse(reader).createItemStack();
        }

        public <S extends Object> java.util.concurrent.CompletableFuture<com.mojang.brigadier.suggestion.Suggestions> listSuggestions(CommandContext<S> context, SuggestionsBuilder builder) {
            return itemparser.fillSuggestions(builder);
        }

        ;

        @Override
        public ArgumentType<ItemStack> getNativeType() {
            return ArgumentTypes.itemStack();
        }

    };

    public static void register(Main main) {
        final String give_permission = Objects.requireNonNull(Bukkit.getCommandMap().getCommand("give")).getPermission();
        final String reload_permission = Objects.requireNonNull(Bukkit.getCommandMap().getCommand("reload")).getPermission();
        final var command = Commands.literal("rsrc")
                .requires((cs)->{if(cs.getSender() instanceof Player pl) return pl.getGameMode() == GameMode.CREATIVE; return false;})
                .then(Commands.literal("show")
                        .executes((ctx) -> {
                            if (ctx.getSource().getSender() instanceof Player p) {
                                if (Main.that.sites.getSites().isEmpty()) {
                                    p.sendMessage(Component.text(Messages.COMMAND_NO_ITEMS).color(NamedTextColor.RED));
                                    return 0;
                                }
                                Main.that.updateInventoryShow(p, null, Main.that.sites.getSites().get(0));
                                return 0;
                            }
                            ctx.getSource().getSender().sendMessage(Component.text(Messages.COMMAND_PLAYERS_ONLY).color(NamedTextColor.RED));
                            return 0;
                        })
                )
//	    .then(Commands.literal("reload") //Use vanilla command!
//	    	.executes((ctx)->{
//	    		ctx.getSource().getSender().sendMessage(Component.text("Reloading...").color(TextColor.color(0.8f, 0.8f, 0.8f)));
////				Main.that.loadCustomData(true);
//				ctx.getSource().getSender().sendMessage(Component.text("Reloaded!").color(TextColor.color(0.8f, 0.8f, 0.8f)));
//				return 0;
//	    	})
//	    )
                .build();
        final var give = Commands.literal("give")
                .requires((cs)-> cs.getSender().hasPermission(give_permission))
                .then(
                        Commands.argument("targets", ArgumentTypes.players())
                                .then(
                                        Commands.argument("item", CUSTOM_ITEM_ARGUMENT_TYPE)
                                                .executes(ctx -> executeGive(ctx, 1)) // default count = 1
                                                .then(
                                                        Commands.argument("count", IntegerArgumentType.integer(1, 6400))
                                                                .executes(ctx -> executeGive(
                                                                        ctx,
                                                                        IntegerArgumentType.getInteger(ctx, "count")
                                                                ))
                                                )
                                )
                )
                .build();
        final var reload = Commands.literal("reload")
                .requires((cs)-> cs.getSender().hasPermission(reload_permission))
                .executes((a) -> {
                    try {
                        main.reload();
                    } catch (IOException e) {
                        a.getSource().getSender().sendMessage(Component.text(String.format(Messages.COMMAND_FAILED_RELOAD, e.getMessage())));
                        e.printStackTrace();
                    }
                    Bukkit.reloadData();
                    main.loadRecipes();
                    return 0;
                }).build();
        main.getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, commands -> {
            commands.registrar().register(command);
            commands.registrar().register(give);
            commands.registrar().register(reload);
        });

    }


    private static int executeGive(CommandContext<CommandSourceStack> ctx, int count) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        CommandSender sender = source.getSender();

        var targetSelector = ctx.getArgument("targets", PlayerSelectorArgumentResolver.class).resolve(source);
        var itemId = ctx.getArgument("item", ItemStack.class);

        targetSelector.forEach((a) -> {
            for (int i = 0; i < count; i++)
                ((Player) a).getInventory().addItem(itemId);
        });
        sender.sendMessage(Component.text("Gave")
                .appendSpace().append(Component.text(count))
                .appendSpace().append(itemId.displayName())
                .appendSpace().append(Component.text("to"))
                .appendSpace().append(targetSelector.size() == 1 ? targetSelector.get(0).name() : Component.text(targetSelector.size() + " Players")));

        return 1;
    }

}
