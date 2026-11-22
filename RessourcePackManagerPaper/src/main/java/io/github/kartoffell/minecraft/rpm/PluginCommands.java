package io.github.kartoffell.minecraft.rpm;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandExceptionType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.Dynamic2CommandExceptionType;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.netty.util.concurrent.Future;
import io.papermc.paper.command.brigadier.CommandRegistrationFlag;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import io.papermc.paper.command.brigadier.argument.CustomArgumentType;
import io.papermc.paper.command.brigadier.argument.SignedMessageResolver;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;
import io.papermc.paper.plugin.lifecycle.event.handler.LifecycleEventHandler;
import io.papermc.paper.plugin.lifecycle.event.registrar.ReloadableRegistrarEvent;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import io.papermc.paper.registry.RegistryKey;
import io.papermc.paper.registry.set.NamedRegistryKeySetImpl;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.minecraft.server.MinecraftServer;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.io.IOException;
import java.security.Key;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;

public class PluginCommands {


    private static ArgumentType<ItemStack> CUSTOM_ITEM_ARGUMENT_TYPE = new CustomArgumentType<ItemStack, SignedMessageResolver>() {

        static final DynamicCommandExceptionType ERROR_UNKNOWN_ITEM =
                new DynamicCommandExceptionType(
                        item -> net.minecraft.network.chat.Component.translatableEscape(
                                "argument.item.id.invalid", item
                        )
                );
        static final DynamicCommandExceptionType ERROR_MISSING_EXPECTED =
                new DynamicCommandExceptionType(
                        item -> net.minecraft.network.chat.Component.translatableEscape(
                                "argument.item.component.expected", item
                        )
                );

        @Override
        public ItemStack parse(StringReader reader) throws CommandSyntaxException {
            var main = Main.getInstance();
            if(main == null)
                return ItemStack.of(Material.AIR);
            var total = reader.getRemaining();
            var i1 = total.indexOf('[');
            NamespacedKey key;
            String data;
            if(i1 == -1) {
                var a = reader.readUnquotedString();
                if(reader.read() == ':') {
                    a = a+':'+reader.readUnquotedString();
                }else
                    reader.setCursor(reader.getCursor()-1);
                key = NamespacedKey.fromString(a);
                data = "[]";
            } else {
                var i2 = total.lastIndexOf(']');
                if(i2 == -1) {
                    reader.setCursor(i1+reader.getCursor());
                    throw ERROR_MISSING_EXPECTED.createWithContext(reader, null);
                }
                var itm = total.substring(0, i2);
                key = NamespacedKey.fromString(itm.substring(0, i1));
                data = itm.substring(i1);
//                Bukkit.broadcast(Component.text("Itm " + itm + " key " + key));
            }
            var cont = main.item_container
                    .getCustomItemByNameOrNull(key);
            return cont.getItem(data);
        }

//        boolean d = false;
        public <S> java.util.concurrent.CompletableFuture<com.mojang.brigadier.suggestion.Suggestions> listSuggestions(CommandContext<S> context, SuggestionsBuilder builder) {
            final var main = Main.getInstance();
            if(main == null)
                return builder.buildFuture();
//            var key = NamespacedKey.fromString(context.getInput().substring(context.getInput().indexOf(' ')));
//            d = false;
//            if(key != null)
               main.item_container
                        .getParsedItems().keySet().forEach((a)->{
                            var st = a.asMinimalString();
//                            if(a.asMinimalString().startsWith(key.asMinimalString()))
                                builder.suggest(st);
//                            if(a.equals(key))
//                                d = true;

                        });
//            Bukkit.broadcast(Component.text(" " + d));
            return builder.buildFuture();
        }

        ;
        final ArgumentType<ItemStack> n = ArgumentTypes.itemStack();
        @Override
        public ArgumentType<SignedMessageResolver> getNativeType() {
            return ArgumentTypes.signedMessage();
        }

    };

    public static void register(ReloadableRegistrarEvent<Commands> event) {
        final String give_permission = "minecraft.command.give";
//        final String reload_permission = "minecraft.command.reload";
        final var command = Commands.literal("rsrc")
                .requires((cs)->{if(cs.getSender() instanceof Player pl) return pl.getGameMode() == GameMode.CREATIVE; return false;})
                .then(Commands.literal("show")
                        .executes((ctx) -> {
                            final var main = Main.getInstance();
                            if(main != null) {
                                if (ctx.getSource().getSender() instanceof Player p) {
                                    if (main.sites.getSites().isEmpty()) {
                                        p.sendMessage(Component.text(Main.Messages.COMMAND_NO_ITEMS).color(NamedTextColor.RED));
                                        return 0;
                                    }
                                    main.updateInventoryShow(p, null, main.sites.getSites().get(0));
                                    return 0;
                                }
                                ctx.getSource().getSender().sendMessage(Component.text(Main.Messages.COMMAND_PLAYERS_ONLY).color(NamedTextColor.RED));
                            } else {
                                ctx.getSource().getSender().sendMessage(Component.text(Main.Messages.NOT_ENABLED).color(NamedTextColor.RED));
                            }
                            return 0;
                        })
                )
                .then(Commands.literal("configureGeyser") //Use vanilla command!
                                .requires((cs)->{if(cs.getSender() instanceof Player pl) return pl.isOp(); return cs instanceof ConsoleCommandSender;})
                                .executes((ctx)->{
                                    final var main = Main.getInstance();
                                    if(main != null) {
                                        ctx.getSource().getSender().sendMessage(Component.text("Configuring Geyser (if present on proxy)...").color(TextColor.color(0.8f, 0.8f, 0.8f)));
                                        if (ctx.getSource().getSender() instanceof Player player) {
                                            main.sendPluginMessage(player);
                                        } else if (!Bukkit.getOnlinePlayers().isEmpty()) {
                                            main.sendPluginMessage(Bukkit.getOnlinePlayers().stream().toList().getFirst());
                                        } else {
                                            ctx.getSource().getSender().sendMessage(Component.text("At least one online Player is required!").color(NamedTextColor.RED));
                                        }
                                    } else {
                                        ctx.getSource().getSender().sendMessage(Component.text(Main.Messages.NOT_ENABLED).color(NamedTextColor.RED));
                                    }
////				Main.that.loadCustomData(true);
//				ctx.getSource().getSender().sendMessage(Component.text("Reloaded!").color(TextColor.color(0.8f, 0.8f, 0.8f)));
                                    return 0;
                                })
                ).build();
        final var give = Commands.literal("give")
                .requires((cs)-> cs.getSender().hasPermission(give_permission))
                .then(
                        Commands.argument("targets", ArgumentTypes.players())
                                .then(
                                        Commands.argument("item", ArgumentTypes.itemStack())
                                                .executes(ctx -> executeGive(ctx, 1, false)) // default count = 1
                                                .then(
                                                        Commands.argument("count", IntegerArgumentType.integer(1, 6400))
                                                                .executes(ctx -> executeGive(
                                                                        ctx,
                                                                        IntegerArgumentType.getInteger(ctx, "count"), false
                                                                ))
                                                )
                                ).then(
//                                        Commands.literal("extern").then(
                                            Commands.argument("citem", CUSTOM_ITEM_ARGUMENT_TYPE)
                                                    .executes(ctx -> executeGive(ctx, 1, true)) // default count = 1
                                                    .then(
                                                            Commands.argument("count", IntegerArgumentType.integer(1, 6400))
                                                                    .executes(ctx -> executeGive(
                                                                            ctx,
                                                                            IntegerArgumentType.getInteger(ctx, "count"), true
                                                                    ))
                                                    )
//                                        )
                                )
                )
                .build();
//        final var reload = Commands.literal("reload")
//                .requires((cs)-> cs.getSender().hasPermission(reload_permission))
//                .executes((a) -> {
//                    final var main = Main.getInstance();
//                    if(main == null) {
//                        Bukkit.reloadData();
//                    } else {
//                        try {
//                            main.reload();
//                        } catch (IOException e) {
//                            a.getSource().getSender().sendMessage(Component.text(String.format(Main.Messages.COMMAND_FAILED_RELOAD, e.getMessage())));
//                            e.printStackTrace();
//                        }
//                    }
//                    return 0;
//                }).build();
        event.registrar().register(command);
        event.registrar().register(give);
//        event.registrar().register(reload);

    }


    private static int executeGive(CommandContext<CommandSourceStack> ctx, int count, boolean cst) throws CommandSyntaxException {
        CommandSourceStack source = ctx.getSource();
        CommandSender sender = source.getSender();

        var targetSelector = ctx.getArgument("targets", PlayerSelectorArgumentResolver.class).resolve(source);
        var itemId = ctx.getArgument(cst ? "citem":"item", ItemStack.class);

        targetSelector.forEach((a) -> {
            for (int i = 0; i < count; i++)
                a.getInventory().addItem(itemId);
        });
        if(targetSelector.isEmpty())
            sender.sendMessage(Component.translatable("argument.entity.notfound.player"));
        else if(targetSelector.size() == 1)
            sender.sendMessage(Component.translatable("commands.give.success.single")
                    .arguments(Component.text(Integer.toString(count)), itemId.displayName(), targetSelector.getFirst().name()));
        else
            sender.sendMessage(Component.translatable("commands.give.success.multiple")
                    .arguments(Component.text(Integer.toString(count)), itemId.displayName(), Component.text(Integer.toString(targetSelector.size()))));
        return 1;
    }

}
