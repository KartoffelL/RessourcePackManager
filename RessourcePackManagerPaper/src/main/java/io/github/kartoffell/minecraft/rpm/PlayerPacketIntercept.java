//package io.github.kartoffell.minecraft.rpm;
//
//import net.minecraft.network.protocol.game.ClientboundLevelChunkPacketData;
//import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
//import net.minecraft.world.level.block.state.BlockState;
//import org.bukkit.Material;
//import org.bukkit.craftbukkit.block.data.CraftBlockData;
//import org.bukkit.craftbukkit.entity.CraftPlayer;
//import org.bukkit.entity.Player;
//
//import java.lang.reflect.Field;
//import java.util.UUID;
//
//public class PlayerPacketIntercept {
//
//    public static final String PACKET_HANDLER_NAME = "packet_handler_resourcemanager";
//    public static BlockFilter filter = new BlockFilter() {
//
//        @Override
//        public BlockState filter(BlockState state) {
//            final var mat = state.getBukkitMaterial();
//            switch (mat) {
//                case NOTE_BLOCK:
//                    return state.setValue(net.minecraft.world.level.block.NoteBlock.POWERED, false);
//                case TRIPWIRE:
//                    return state.setValue(net.minecraft.world.level.block.TripWireBlock.POWERED, false);
//                case Material.OAK_LEAVES: {
//                    return state.setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, false);
//                }
//                case Material.BARRIER:
//                    return ((CraftBlockData) Main.that.block_container.getBlocks().get(0).getData()).getState();
//                default:
//                    break;
//            }
//            return state;
//        }
//    };
//    private static Field FIELD_ClientboundSectionBlocksUpdatePacket_POSITIONS;
//    private static Field FIELD_ClientboundSectionBlocksUpdatePacket_STATES;
//    private static Field FIELD_ClientboundSectionBlocksUpdatePacket_SECTIONPOS;
//    private static Field FIELD_ClientboundLevelChunkPacketData_BUFFER;
//
//    static {
//        Class<?> c = ClientboundSectionBlocksUpdatePacket.class;
//        Class<?> c2 = ClientboundLevelChunkPacketData.class;
//        try {
//            FIELD_ClientboundSectionBlocksUpdatePacket_POSITIONS = c.getDeclaredField("positions");
//            FIELD_ClientboundSectionBlocksUpdatePacket_STATES = c.getDeclaredField("states");
//            FIELD_ClientboundSectionBlocksUpdatePacket_SECTIONPOS = c.getDeclaredField("sectionPos");
//            FIELD_ClientboundLevelChunkPacketData_BUFFER = c2.getDeclaredField("buffer");
//        } catch (NoSuchFieldException | SecurityException e) {
//            e.printStackTrace();
//        }
//        FIELD_ClientboundSectionBlocksUpdatePacket_POSITIONS.setAccessible(true);
//        FIELD_ClientboundSectionBlocksUpdatePacket_STATES.setAccessible(true);
//        FIELD_ClientboundSectionBlocksUpdatePacket_SECTIONPOS.setAccessible(true);
//        FIELD_ClientboundLevelChunkPacketData_BUFFER.setAccessible(true);
//    }
//
//    @Deprecated
//    public static void addHandler(final Player p) {
////	    final var cp = ((CraftPlayer)p);
////	    final var sp = cp.getHandle();
////	    final var con = sp.connection;
////	    final var concon = con.connection;
////	    final var channel = concon.channel;
////	    if(channel == null) //Is fake player
////	    	return;
////	    final var pipeline = channel.pipeline();
////
////	    pipeline.addBefore("packet_handler", PACKET_HANDLER_NAME, new ChannelDuplexHandler() {
////	        @Override
////	        public void write(ChannelHandlerContext ctx, Object msg, ChannelPromise promise) throws Exception {
////	        	if(msg instanceof ClientboundBlockUpdatePacket packet) {
////	        		var nw = filter.filter(packet.blockState);
////	        		if(nw == packet.blockState)
////	        			ctx.write(packet);
////	        		else
////		        		ctx.write(new ClientboundBlockUpdatePacket(packet.getPos(), nw));
////	        	 }
////	        	 else if (msg instanceof ClientboundSectionBlocksUpdatePacket packet) {
////	        		 short[] positions = (short[]) FIELD_ClientboundSectionBlocksUpdatePacket_POSITIONS.get(packet);
////		        		net.minecraft.world.level.block.state.BlockState[] states = (net.minecraft.world.level.block.state.BlockState[]) FIELD_ClientboundSectionBlocksUpdatePacket_STATES.get(packet);
////		        		SectionPos sectionpos = (SectionPos) FIELD_ClientboundSectionBlocksUpdatePacket_SECTIONPOS.get(packet);
////		        		for(int i = 0; i < states.length; i++) {
////		        			states[i] = filter.filter(states[i]);
////		        		}
////		        		var a = new ClientboundSectionBlocksUpdatePacket(sectionpos, new Short2ObjectArrayMap<>(positions, states));
////				        ctx.write(a);
////	        	 } else if (msg instanceof ClientboundLevelChunkWithLightPacket packet){
////
////			    	 ClientboundLevelChunkPacketData d = packet.getChunkData();
////
////			    	 var buff = d.getReadBuffer();
////			    	 var chunk = new EmptyLevelChunk(sp.level(), new ChunkPos(packet.getX(), packet.getZ()), null);
////			    	 try {
////						ChunkDataTools.filterBlockStatePalletedContainer(buff, chunk, p.getWorld().getMaxHeight()-p.getWorld().getMinHeight(), (a)->{
////							 var r = Block.BLOCK_STATE_REGISTRY.getId(filter.filter(Block.BLOCK_STATE_REGISTRY.byId(a)));
////							 return r;
////						 });
////					} catch (Throwable e) {
////						e.printStackTrace();
////					}
//////			    	 var ndata = new ClientboundLevelChunkPacketData((RegistryFriendlyByteBuf) res, packet.getX(), packet.getZ());
////			    	 var nw = new ClientboundLevelChunkWithLightPacket(chunk, sp.level().getLightEngine(),
////			    			 packet.getLightData().getSkyYMask(), packet.getLightData().getBlockYMask(), false);
////			         ctx.write(nw);
////			     } else {
////		        	 super.write(ctx, msg, promise); //Just write packet normal
////		         }
////	        }
////	    });
//
//    }
//
//    public static UUID scramble(UUID a, int b) {
//        long c = a.getLeastSignificantBits() ^ b;
//        long d = a.getMostSignificantBits() ^ b;
//        return new UUID(d, c);
//    }
//
//    public static int scramble(int a, int b) {
//        return 55 ^ a ^ (b * b) ^ a ^ 14635148 + 15 * b;
//    }
//
//    public static int scramble(int a, int b, int c) {
//        return scramble(a, (b << 16 | c));
//    }
//
//    public static void removeHandler(Player p) {
//        var cp = ((CraftPlayer) p);
//        var sp = cp.getHandle();
//        var con = sp.connection;
//        var concon = con.connection;
//        var channel = concon.channel;
//        if (channel == null) //Is fake player
//            return;
//        var pipeline = channel.pipeline();
//        if (pipeline.get(PACKET_HANDLER_NAME) != null)
//            pipeline.remove(PACKET_HANDLER_NAME);
//    }
//
//    public static interface BlockFilter {
//        public BlockState filter(BlockState state);
//    }
//
//}
