package Kartoffel.Licht.minecraft.ressourcepackmanager;

import com.google.gson.JsonObject;
import org.bukkit.*;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.Leaves;
import org.bukkit.block.data.type.NoteBlock;
import org.bukkit.block.data.type.Tripwire;

public class CustomBlock {

    public static CustomBlockMother NOTE_BLOCK = new CustomBlockMother() {
        private static String[] instruments = new String[]{"banjo", "basedrum", "bass", "bell", "bit", "chime", "cow_bell", "creeper", "custom_head", "didgeridoo", "dragon", "flute", "guitar", "harp", "hat", "iron_xylophone", "piglin", "pling", "skeleton", "snare", "wither_skeleton", "xylophone", "zombie"};

        {
            this.max = 23 * 24;
        }

        public static String getInstrument(int index) {
            return instruments[index / 25];
        }

        public static int getNote(int index) {
            return index % 25;
        }

        @Override
        public String getPredicate(int index) {
            return "powered=true,note=" + getNote(index) + ",instrument=" + getInstrument(index);
        }

        @Override
        protected String getBlockName() {
            return "note_block";
        }

        @Override
        protected BlockData getBlockData(int index) {
            NoteBlock blockData = (NoteBlock) Bukkit.createBlockData(Material.NOTE_BLOCK);
            blockData.setNote(new Note(getNote(index)));
            blockData.setPowered(true);
            blockData.setInstrument(Instrument.valueOf(getInstrument(index).toUpperCase()));
            return blockData;
        }
    };
    public static CustomBlockMother TRIPWIRE = new CustomBlockMother() {

        {
            this.max = 64;
        }

        @Override
        public String getPredicate(int index) {
            return "powered=true,east=" + ((index & 1) != 0) + ",west=" + ((index & 2) != 0) + ",north=" + ((index & 4) != 0) + ",south=" + ((index & 8) != 0) + ",attached=" + ((index & 16) != 0) + ",disarmed=" + ((index & 32) != 0);
        }

        @Override
        protected String getBlockName() {
            return "tripwire";
        }

        @Override
        protected BlockData getBlockData(int index) {
            Tripwire blockData = (Tripwire) Bukkit.createBlockData(Material.TRIPWIRE);
            blockData.setFace(BlockFace.EAST, (index & 1) != 0);
            blockData.setFace(BlockFace.WEST, (index & 2) != 0);
            blockData.setFace(BlockFace.NORTH, (index & 4) != 0);
            blockData.setFace(BlockFace.SOUTH, (index & 8) != 0);
            blockData.setAttached((index & 16) != 0);
            blockData.setDisarmed((index & 32) != 0);
            blockData.setPowered(true);
            return blockData;
        }
    };
    public static CustomBlockMother OAK_LEAVES = new CustomBlockMother() {

        {
            this.max = 7 * 2;
        }

        public static int getDistance(int index) {
            return (index % 7) + 1;
        }

        public static boolean getWaterLogg(int index) {
            return (index / 7) % 2 == 1;
        }

        @Override
        public String getPredicate(int index) {
            return "distance=" + getDistance(index) + ",persistent=" + true + ",waterlogged=" + getWaterLogg(index);
        }

        @Override
        protected String getBlockName() {
            return "oak_leaves";
        }

        @Override
        protected BlockData getBlockData(int index) {
            Leaves blockData = (Leaves) Bukkit.createBlockData(Material.OAK_LEAVES);
            blockData.setDistance(getDistance(index));
            blockData.setPersistent(true);
            blockData.setWaterlogged(getWaterLogg(index));
            return blockData;
        }
    };
//	private static Material[] variants = new Material[] {Material.OAK_LEAVES, Material.SPRUCE_LEAVES, Material.BIRCH_LEAVES, Material.JUNGLE_LEAVES, Material.ACACIA_LEAVES, Material.DARK_OAK_LEAVES, Material.MANGROVE_LEAVES, Material.CHERRY_LEAVES, Material.PALE_OAK_LEAVES, Material.AZALEA_LEAVES, Material.FLOWERING_AZALEA_LEAVES};
    public CustomBlockMother cbm;
    private NamespacedKey name;
    private byte[] png;
    private String model = null;
    private BlockData data;
    private int index = 0;
    public CustomBlock(NamespacedKey key, byte[] png, String model, CustomBlockMother mothr) {
        this.model = model;
        this.png = png;
        this.name = key;
        this.cbm = mothr;
    }

    public String getModel() {
        return model;
    }

    public byte[] getPng() {
        return png;
    }

    public NamespacedKey getName() {
        return name;
    }

    public String getDataName() {
        return name.asString().replace(':', '/');
    }

    public int getSortAlphabeticalScore() {
        String dn = name.getKey();
        return dn.isEmpty() ? 0 : Character.toLowerCase(dn.charAt(0)) * 2 + (Character.isUpperCase(dn.charAt(0)) ? 1 : 0) + name.namespace().charAt(0) * 256 * 2;
    }

    public int getIndex() {
        return index;
    }

    public BlockData getData() {
        return data;
    }

    public CustomBlockMother getCbm() {
        return cbm;
    }

    public void applyModel(int index) {
        this.index = index;
        this.data = cbm.getBlockData(index);
    }

    static abstract class CustomBlockMother {
        protected int max = 0;
        ;
        protected int used = 0;
        ;
        JsonObject customNoteBlockState = new JsonObject();
        JsonObject noteblockVariants = new JsonObject();

        public CustomBlockMother() {
            noteblockVariants = new JsonObject();
            customNoteBlockState.add("variants", noteblockVariants);
        }

        public abstract String getPredicate(int index);

        public int nextIndex() {
            if (used + 1 > max)
                throw new RuntimeException("Max amount of states for " + getBlockName() + " (" + used + ") used!");
            return (used++);
        }

        protected abstract String getBlockName();

        protected abstract BlockData getBlockData(int index);
    }

}
