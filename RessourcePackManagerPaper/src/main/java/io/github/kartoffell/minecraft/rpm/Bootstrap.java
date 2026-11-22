package io.github.kartoffell.minecraft.rpm;

import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.bootstrap.BootstrapContext;
import io.papermc.paper.plugin.bootstrap.PluginBootstrap;
import io.papermc.paper.plugin.lifecycle.event.handler.LifecycleEventHandler;
import io.papermc.paper.plugin.lifecycle.event.registrar.ReloadableRegistrarEvent;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import net.kyori.adventure.text.Component;

import java.io.IOException;

public class Bootstrap implements PluginBootstrap {

	@Override
	public void bootstrap(BootstrapContext context) {
		context.getLifecycleManager().registerEventHandler(LifecycleEvents.DATAPACK_DISCOVERY.newHandler(
				event -> {
//					Main.that
//					event.
					if(Main.GENERATED_DATAPACK_PATH == null) //Generally this is constant during the server runtime.
						return;
					try {
						event.registrar().discoverPack(Main.GENERATED_DATAPACK_PATH, Main.GENERATED_DATAPACK_ID, c->{
							c.title(Component.text("RPM"));
							c.autoEnableOnServerStart(false); //Produces warnings
						});
					} catch (IOException e) {
						//Do nothing:..
					}
				}
		));
		context.getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, new LifecycleEventHandler<ReloadableRegistrarEvent<Commands>>() {
			@Override
			public void run(ReloadableRegistrarEvent<Commands> event) {
				PluginCommands.register(event);
			}
		});
	}
}
