//package io.github.kartoffell.minecraft.rpm;
//
//import net.minecraft.core.Holder;
//import net.minecraft.core.IdMap;
//import net.minecraft.core.registries.Registries;
//import net.minecraft.server.MinecraftServer;
//import net.minecraft.world.level.biome.Biome;
//import org.bukkit.Bukkit;
//import org.bukkit.craftbukkit.CraftServer;
//
//import java.io.DataInputStream;
//import java.io.DataOutputStream;
//import java.io.IOException;
//import java.util.Iterator;
//import java.util.function.Function;
//
//public class ChunkDataTools {
//
//
//    public static final IdMap<Holder<Biome>> biomeMap;
//    //Implementation from https://minecraft.wiki/w/Minecraft_Wiki:Projects/wiki.vg_merge/Data_types#VarInt_and_VarLong
//    private static final int SEGMENT_BITS = 0x7F;
//
////	public static void filterBlockStatePalletedContainer(FriendlyByteBuf data, LevelChunk output, final int CHUNK_HEIGHT, Function<Integer, Integer> mapper) { //obsulete
//////		var a = packet.dat.read(0);
//////        int chunkX = data.readInt();
//////        int chunkZ = data.readInt();
//////        event.getPlayer().sendMessage(chunkX + " " + chunkZ);
//////        byte[] buffer = a.getBuffer();
//////        CountingInputStream cis = new CountingInputStream(new ByteArrayInputStream(data.array()));
//////        DataInputStream dis = new DataInputStream(cis);
//////        ByteArrayOutputStream baos = new ByteArrayOutputStream();
//////        DataOutputStream dos = new DataOutputStream(baos);
//////        Chunk chunk = w.getChunkAt(chunkX, chunkZ);
//////		MinecraftServer SERVER = ((CraftServer) Bukkit.getServer()).getServer();
//////		MappedRegistry<net.minecraft.world.level.biome.Biome> biomeReg = (MappedRegistry<net.minecraft.world.level.biome.Biome>) SERVER.registryAccess().lookup(Registries.BIOME).orElseThrow();
////        final int CHUNK_SIZE = 16;
//////        final int CHUNK_HEIGHT = w.getMaxHeight()-w.getMinHeight(); // Typically 256 or 384
////        final int NUM_SECTIONS = CHUNK_HEIGHT / CHUNK_SIZE;
////
//////        System.out.println("Sections: " + NUM_SECTIONS + " ####################################################");
////        @SuppressWarnings("unchecked")
////        PalettedContainer<BlockState>[] d = new PalettedContainer[NUM_SECTIONS];
////        @SuppressWarnings("unchecked")
////		PalettedContainer<Holder<Biome>>[] db = new PalettedContainer[NUM_SECTIONS];
////        int[] novbs = new int[NUM_SECTIONS];
//////        int totalSize = 0;
////        for(int ddd = 0; ddd < NUM_SECTIONS; ddd++) {
////			short novb = data.readShort(); //Number of visible blocks
//////			dos.writeShort(novb);
//////			System.out.println("Visible blocks: " + novb + " -----------");
////			{//Block states
//////				ChunkDataTools.filterPalletedContainer(dis, dos, true, mapper);
////				var ccca = PalettedContainerFactory.
//////				var ccca = new PalettedContainer<BlockState>(new IdMap<BlockState>() {
//////					private IdMap<BlockState> reg = Block.BLOCK_STATE_REGISTRY;
//////					@Override
//////					public Iterator<BlockState> iterator() {
//////						return reg.iterator();
//////                    }
//////
//////					@Override
//////					public BlockState byId(int arg0) {
//////						return reg.byId(arg0);
//////                    }
//////
//////					@Override
//////					public int getId(BlockState arg0) {
//////						return mapper.apply(reg.getId(arg0));
//////                    }
//////
//////					@Override
//////					public int size() {
//////						return reg.size();
//////                    }
//////
//////                }, null, net.minecraft.world.level.chunk.Strategy.createForBlockStates(Block.BLOCK_STATE_REGISTRY), null);
////		 		ccca.read(data);
////		 		PalettedContainer<Holder<Biome>> cccab = new PalettedContainer<Holder<Biome>>(biomeMap, null, Strategy.SECTION_BIOMES, null);
////		 		cccab.read(data);
////		 		//modify
////
////		 		//---
////		 		d[ddd] = ccca;
////		 		db[ddd] = cccab;
////		 		novbs[ddd] = novb;
////			}
////        }
////        for(int ddd = 0; ddd < NUM_SECTIONS; ddd++) {
//////        	res.writeShort(novbs[ddd]);
//////        	d[ddd].write(res, null, ddd);
//////        	var s = output.getSections()[ddd];
////        	output.getSections()[ddd] = new LevelChunkSection(d[ddd], db[ddd]);
////
////        }
//////		a.setBuffer(baos.toByteArray());
//////        data.setBytes(0, baos.toByteArray());
////	}
//    private static final int CONTINUE_BIT = 0x80;
//
//    //ChatGPT implementation (AI).
//
//    static {
//        final MinecraftServer SERVER = ((CraftServer) Bukkit.getServer()).getServer();
//        final var reg = SERVER.registryAccess().lookup(Registries.BIOME).orElseThrow();
//        biomeMap = new IdMap<Holder<Biome>>() {
//
//            @Override
//            public Iterator<Holder<Biome>> iterator() {
//                return new Iterator<Holder<Biome>>() {
//                    final Iterator<Biome> itr = reg.iterator();
//
//                    @Override
//                    public Holder<Biome> next() {
//                        return Holder.direct(itr.next());
//                    }
//
//                    @Override
//                    public boolean hasNext() {
//                        return itr.hasNext();
//                    }
//                };
//            }
//
//            @Override
//            public int size() {
//                return reg.size();
//            }
//
//            @Override
//            public int getId(Holder<Biome> arg0) {
//                return reg.getId(arg0.value());
//            }
//
//            @Override
//            public Holder<Biome> byId(int arg0) {
//                return Holder.direct(reg.byId(arg0));
//            }
//        };
//    }
//
//    /**
//     * Reads a serialized palleted container and outputs a filtered version.
//     *
//     * @param dis            the input
//     * @param dos            the output
//     * @param blocksNotBiome if the data is about blocks, not biomes
//     * @param mapper         mapping function
//     * @throws IOException if anything happens
//     */
//    public static void filterPalletedContainer(DataInputStream dis, DataOutputStream dos, boolean blocksNotBiome, Function<Integer, Integer> mapper) throws IOException {
//        if (dos == null) {
//            byte bitsPerEntry = dis.readByte();
//            if (bitsPerEntry == 0) {
//                ChunkDataTools.readVarInt(dis);
//            } else if (blocksNotBiome ? (bitsPerEntry > 3 && bitsPerEntry < 9) : (bitsPerEntry > 0 && bitsPerEntry < 4)) {
//                int numOfPaletteEntries = ChunkDataTools.readVarInt(dis);
//                for (int i = 0; i < numOfPaletteEntries; i++)
//                    ChunkDataTools.readVarInt(dis);
//            }
//            int numOfLongs = ChunkDataTools.readVarInt(dis);
//            for (int i = 0; i < numOfLongs; i++)
//                dis.readLong();
//        } else {
//            byte bitsPerEntry = dis.readByte();
////			System.out.println("Bits per Entry: " + bitsPerEntry);
//            dos.writeByte(bitsPerEntry);
//            boolean s = false;
//            if (bitsPerEntry == 0) {
//                int con = ChunkDataTools.readVarInt(dis);
//                ChunkDataTools.writeVarInt(dos, mapper.apply(con));
//                s = true;
//            } else if (blocksNotBiome ? (bitsPerEntry > 3 && bitsPerEntry < 9) : (bitsPerEntry > 0 && bitsPerEntry < 4)) {
//                System.out.println("aaa");
//                int numOfPaletteEntries = ChunkDataTools.readVarInt(dis);
//                ChunkDataTools.writeVarInt(dos, numOfPaletteEntries);
//                for (int i = 0; i < numOfPaletteEntries; i++) { //Pallete
//                    int d = ChunkDataTools.readVarInt(dis);
//                    ChunkDataTools.writeVarInt(dos, mapper.apply(d));
//                }
//                s = true;
//            } else {
//                System.out.println("bbb");
//                //Direct storing, so no pallete here.
//                s = false;
//            }
//            int numOfLongs = ChunkDataTools.readVarInt(dis);
//            ChunkDataTools.writeVarInt(dos, numOfLongs);
//            if (s) {
//                for (int i = 0; i < numOfLongs; i++) { //Data
//                    long l = dis.readLong();
//                    dos.writeLong(l);
//                }
//            } else {
//                var bytes = dis.readNBytes(numOfLongs * 8);
//                int count = numOfLongs / bitsPerEntry;//Rounded down
//                for (int i = 0; i < count; i++) {
//                    set(null, i, bitsPerEntry, mapper.apply((int) extract(bytes, i, bitsPerEntry)));
//                }
//            }
//        }
//    }
//
//    /**
//     * Extract an N-bit value at logical index `idx` from a packed byte[].
//     *
//     * @param data         the byte array containing bit-packed entries
//     * @param idx          which entry to read (0-based)
//     * @param bitsPerEntry how many bits each entry occupies
//     * @return the extracted value (as a long, since it may be up to 64 bits)
//     */
//    public static long extract(byte[] data, int idx, int bitsPerEntry) {
//        // bit index of the low bit of entry #idx
//        int bitIndex = idx * bitsPerEntry;
//        int byteIndex = bitIndex >>> 3;    // divide by 8
//        int bitOffset = bitIndex & 7;      // mod 8
//
//        // how many bits fit in this first byte
//        int firstPart = Math.min(8 - bitOffset, bitsPerEntry);
//        // mask & shift out the low part
//        long low = (data[byteIndex] >>> bitOffset) & ((1L << firstPart) - 1);
//
//        if (firstPart == bitsPerEntry) {
//            return low;
//        } else {
//            // we spill into the next byte
//            int secondPart = bitsPerEntry - firstPart;
//            long high = data[byteIndex + 1] & ((1L << secondPart) - 1);
//            return (high << firstPart) | low;
//        }
//    }
//
//    /**
//     * Write an N-bit value {@code v} at logical index {@code idx} into a packed byte[].
//     *
//     * @param data         the byte array containing bit-packed entries
//     * @param idx          which entry to write (0-based)
//     * @param bitsPerEntry how many bits each entry occupies
//     * @param v            the new value (must fit in bitsPerEntry bits)
//     */
//    public static void set(byte[] data, int idx, int bitsPerEntry, long v) {
//        int bitIndex = idx * bitsPerEntry;
//        int byteIndex = bitIndex >>> 3;
//        int bitOffset = bitIndex & 7;
//
//        // first chunk in this byte
//        int firstPart = Math.min(8 - bitOffset, bitsPerEntry);
//        int maskLow = ((1 << firstPart) - 1) << bitOffset;
//
//        // clear & or in the low bits
//        data[byteIndex] = (byte) (
//                (data[byteIndex] & ~maskLow) |
//                        ((v << bitOffset) & maskLow)
//        );
//
//        if (firstPart < bitsPerEntry) {
//            // the remaining bits go into the next byte
//            int secondPart = bitsPerEntry - firstPart;
//            int maskHigh = (1 << secondPart) - 1;
//            data[byteIndex + 1] = (byte) (
//                    (data[byteIndex + 1] & ~maskHigh) |
//                            ((v >>> firstPart) & maskHigh)
//            );
//        }
//    }
//
//    public static void writeVarInt(DataOutputStream os, int value) throws IOException {
//        while (true) {
//            if ((value & ~SEGMENT_BITS) == 0) {
//                os.writeByte(value);
//                return;
//            }
//
//            os.writeByte((value & SEGMENT_BITS) | CONTINUE_BIT);
//
//            // Note: >>> means that the sign bit is shifted with the rest of the number rather than being left alone
//            value >>>= 7;
//        }
//    }
//
//    public static int readVarInt(DataInputStream dis) throws IOException {
//        int value = 0;
//        int position = 0;
//        byte currentByte;
//
//        while (true) {
//            currentByte = dis.readByte();
//            value |= (currentByte & SEGMENT_BITS) << position;
//
//            if ((currentByte & CONTINUE_BIT) == 0) break;
//
//            position += 7;
//
//            if (position >= 32) throw new RuntimeException("VarInt is too big");
//        }
//
//        return value;
//    }
//}
