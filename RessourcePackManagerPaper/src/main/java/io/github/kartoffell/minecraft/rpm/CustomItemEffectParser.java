package Kartoffel.Licht.minecraft.ressourcepackmanager;

import Kartoffel.Licht.minecraft.ressourcepackmanager.CustomItemEffect.EventLocation;
import Kartoffel.Licht.minecraft.ressourcepackmanager.CustomItemEffect.EventType;
import Kartoffel.Licht.minecraft.ressourcepackmanager.PackLoader.ParseError;
import Kartoffel.Licht.ressourcepackmanager.PackAccess.PackAccess;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import it.unimi.dsi.fastutil.booleans.BooleanConsumer;
import it.unimi.dsi.fastutil.floats.FloatConsumer;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.player.PlayerEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.jetbrains.annotations.NotNull;

import java.util.*;
import java.util.function.*;

public class CustomItemEffectParser {

    public static final Map<String, Function<Entity, ?>> ENTITY_GETTERS = Map.of("location", Entity::getLocation);
    @SuppressWarnings("unchecked")
    public static final Map<Class<?>, Map<String, Function<Object, Object>>[]> applicableGetters = Map.of(Entity.class, new Map[]{ENTITY_GETTERS});
    public static final Map<String, BiFunction<Entity, Object, Object>> ENTITY_SETTERS = Map.of("location", (a, b) -> a.teleport((@NotNull Location) b));
    @SuppressWarnings("unchecked")
    public static final Map<Class<?>, Map<String, BiFunction<Object, Object, Object>>[]> applicableSetters = Map.of(Entity.class, new Map[]{ENTITY_SETTERS});

    public static BiConsumer<Event, programState> reject(BiFunction<Event, programState, Object> e) {
        return (a, b) -> e.apply(a, b);
    }

    public static BiConsumer<Event, programState> setMemory(String location, BiFunction<Event, programState, Object> e) {
        return (a, b) -> b.memory.put(location, e.apply(a, b));
    }

    public static BiFunction<Event, programState, Object> getMemory(String location) {
        return (_, b) -> {
            var d = b.memory.get(location);
            if (d == null)
                throw new NoSuchFieldException("No In-memory field '" + location + "'!");
            return d;
        };
    }

    public static BiConsumer<Event, programState> set(DoubleConsumer dest, BiFunction<Event, programState, Object> e) {
        return (a, b) -> dest.accept((double) e.apply(a, b));
    }

    public static BiConsumer<Event, programState> set(IntConsumer dest, BiFunction<Event, programState, Object> e) {
        return (a, b) -> dest.accept((int) ((double) e.apply(a, b)));
    }

    public static BiConsumer<Event, programState> set(FloatConsumer dest, BiFunction<Event, programState, Object> e) {
        return (a, b) -> dest.accept((float) ((double) e.apply(a, b)));
    }

    public static BiConsumer<Event, programState> set(BooleanConsumer dest, BiFunction<Event, programState, Object> e) {
        return (a, b) -> dest.accept((long) ((double) e.apply(a, b)) != 0);
    }

    public static BiConsumer<Event, programState> set(Consumer<Object> dest, BiFunction<Event, programState, Object> e) {
        return (a, b) -> dest.accept(e.apply(a, b));
    }

    public static BiFunction<Event, programState, Object> get(BiFunction<Event, programState, Object> object, String field) throws NoSuchFieldException {
        String[] s = field.split("\\.", 2);
        String thisF = s[0];
        final BiFunction<Event, programState, Object> result = (aaa, bbb) -> {
            Object value = object.apply(aaa, bbb);
            Class<?> clazz = value.getClass();
            var d = applicableGetters.get(clazz);
            Function<Object, Object> res = null;
            for (int i = 0; i < d.length; i++) {
                var h = d[i].get(thisF);
                if (h != null) {
                    res = h;
                    break;
                }
            }
            if (res == null)
                throw new NoSuchFieldException("No Field '" + thisF + "' found in class " + clazz + "!");
            final var rres = res;
            return rres.apply(value);
        };
        if (s.length == 2)
            return (_, _) -> get(result, s[1]);//Continue
        return result;
    }

    public static BiConsumer<Event, programState> set(BiFunction<Event, programState, Object> object, String field, BiFunction<Event, programState, Object> valuev) throws NoSuchFieldException {
        int d = field.lastIndexOf('.');
        var o = object;
        if (d != -1)
            o = get(object, field.substring(0, d));
        String name = field.substring(d + 1);
        final var oo = o;
        return (add, bdd) -> {
            Object value = oo.apply(add, bdd);
            Class<?> clazz = value.getClass();
            var de = applicableSetters.get(clazz);
            BiFunction<Object, Object, Object> res = null;
            for (int i = 0; i < de.length; i++) {
                var h = de[i].get(name);
                if (h != null) {
                    res = h;
                    break;
                }
            }
            res.apply(value, valuev.apply(add, bdd)); //Set Object: )

        };
    }

    public static CustomItemEffect parse(String input, PackAccess acc, CustomItem item) throws ParseError {
        try (Scanner sc = new Scanner(input)) {
            CustomItemEffect e = new CustomItemEffect();
            HashMap<Integer, program> thing = new HashMap<>();
            try {
                int[] d = new int[]{0};
                while (sc.hasNextLine()) {
                    parseEvent(nextLine(sc, 0, d), sc, d, thing);
                }
            } catch (NoSuchElementException | D e1) {
            } //End of file
            thing.forEach((a, b) -> {
                if (!b.consumer.isEmpty())
                    e.registerThis(a, (aa, bb) -> {
                        if (bb == item) { //If it's the item
                            programState ps = new programState();
                            ps.memory.put("event", aa);
                            b.consumer.forEach((d) -> d.accept(aa, ps));
//							System.out.println("After command state: " + ps.memory);
                        }
                    });
            });
            return e;
        } catch (ParseError e) {
            throw e;
        } catch (Exception e) {
            throw new ParseError("Compiler has thrown exception: " + e.getMessage(), acc, e);
        }
    }

    public static res format(String input, Class<? extends Event> e) {
        var d = PLACEHOLDER.valueOf(input);
        if (!d.clazz.isAssignableFrom(e))
            throw new UnapplicableEventException(String.format("The input %s requires event %s, but got %s", input, d.clazz, e.getClass()));
        return new res(d.clazzR, d.mapp);
    }

    @SuppressWarnings("unchecked")
    public static <T extends Event> BiFunction<Event, programState, String> format2String(String input, Class<T> e) {
        StringBuilder sb = new StringBuilder(input.length());
        StringBuilder cb = new StringBuilder(8);
        List<BiFunction<? extends Event, programState, Object>> objects = new ArrayList<>();
        boolean isField = false;
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (c == '%') {
                isField = !isField;
                if (!isField) { //Finished
                    String cmm = cb.toString();
                    if (cmm.length() == 0) {
                        sb.append('%');
                        continue;
                    }
                    cb.setLength(0);
                    sb.append("%s");
                    var res = format(cmm, e);
                    objects.add(res.func);
                }
                continue;
            }
            if (!isField)
                sb.append(c);
            else {
                cb.append(c);
                if (cb.length() > 8)
                    throw new IllegalStateException(String.format("Identifier %s too long!", cb.toString()));
            }
        }
        final String str = sb.toString();
        return (ev, st) -> {
            var arrs = objects.stream().map((a) -> String.valueOf(((BiFunction<Event, programState, Object>) a).apply(ev, st))).toArray();
            return String.format(str, arrs);
        };
    }

    @SuppressWarnings("unchecked")
    public static <T> T get(String[] arr, int index, T def) {
        switch (def) {
            case Integer i:
                return arr.length > index ? (T) (Integer) Integer.parseInt(arr[index]) : (T) i;
            case Long i:
                return arr.length > index ? (T) (Long) Long.parseLong(arr[index]) : (T) i;
            case Short i:
                return arr.length > index ? (T) (Short) Short.parseShort(arr[index]) : (T) i;
            case Character i:
                return arr.length > index ? (T) (Character) arr[index].charAt(0) : (T) i;
            case Byte i:
                return arr.length > index ? (T) (Byte) Byte.parseByte(arr[index]) : (T) i;
            case Boolean i:
                return arr.length > index ? (T) (Boolean) Boolean.parseBoolean(arr[index]) : (T) i;
            case Float i:
                return arr.length > index ? (T) (Float) Float.parseFloat(arr[index]) : (T) i;
            case Double i:
                return arr.length > index ? (T) (Double) Double.parseDouble(arr[index]) : (T) i;
            case String i:
                return arr.length > index ? (T) arr[index] : (T) i;
            case NamespacedKey i: {
                if (arr.length > index) {
                    var k = NamespacedKey.fromString(arr[index]);
                    if (k == null)
                        throw new IllegalArgumentException(String.format("Key %s is invalid!", arr[index]));
                    return (T) k;
                }
                return (T) i;
            }
            default:
                throw new IllegalArgumentException("Unexpected value: " + def);
        }
    }

    public static String[] ensureSize(String[] arr, int min, int max) {
        if (arr.length < min || arr.length > max)
            throw new IllegalStateException(String.format("Array length not %s<=%s<=%s!", min, arr.length, max));
        return arr;
    }

    @SuppressWarnings("unchecked")
    static void parseEvent3(String line, Scanner sc, int[] d, EventType et, EventLocation el, program program) throws Exception, D {
//		System.out.println("Command: " + line + " with " + et + " da " + el);
        String[] s = line.split(":", 2);
        if (s.length == 1)
            throw new Exception("Command @ like " + d[0] + " is invalid! missing ':'");
        String sav = s[0];
        String[] c = s[1].split("\\s+", 2);
        String cmd = c[0].toUpperCase().trim();
        String body = c[1].trim();
        BiFunction<Event, programState, Object> function = null;

        function = (BiFunction<Event, programState, Object>) COMMANDS.valueOf(cmd).func.apply(et.c, el, body);

//		switch (cmd) {
//		case "MSG": {
//			function = command_msg(body);
//			break;
//		}
//		default:
//			throw new IllegalArgumentException("Unexpected command @ line "+d[0]+": " + cmd);
//		}


        //Saving the value
        BiConsumer<Event, programState> Rconsumer = null;
        if (sav.isBlank())
            Rconsumer = reject(function);
        else {
            final var ddd = sav.split("\\.", 2);
            if (ddd.length == 2)
                Rconsumer = set(getMemory(ddd[0]), ddd[1], function);
            else
                Rconsumer = setMemory(sav, function);
        }
        program.consumer.add(Rconsumer);
    }

    static void parseEvent2(String line, Scanner sc, int[] d, EventType et, HashMap<Integer, program> thing) throws Exception, D {
//		System.out.println("Entering 2 " + line);
        final int LEVEL = 2;
        EventLocation el = EventLocation.valueOf(line.trim().toUpperCase());
        int key = CustomItemEffect.getkey(et, el);
        if (thing.containsKey(key))
            throw new Exception("Handler " + et + " " + el + " already defined!");
        var program = new program();
        thing.put(key, program);
        String l = null;
        while (true)
            try {
//			System.out.println("Getting next line.." + LEVEL + " " + d[0]);
                if (l == null)
                    l = nextLine(sc, LEVEL, d); //Throws d
                parseEvent3(l, sc, d, et, el, program);
                l = null;
            } catch (D e) {
//			System.out.println("error 2 " + e.belongsT + " ");
                if (e.belongsT == LEVEL)
                    l = e.line;
                else
                    throw e;
            }
    }

    static void parseEvent(String line, Scanner sc, int[] d, HashMap<Integer, program> thing) throws Exception, D {
//		System.out.println("Entering 1 " + line);
        final int LEVEL = 1;
        var et = EventType.valueOf(line.trim().toUpperCase());
        String l = null;
        while (true)
            try {
//			System.out.println("Getting next line.." + LEVEL + " " + d[0]);
                if (l == null)
                    l = nextLine(sc, LEVEL, d); //Throws D
                parseEvent2(l, sc, d, et, thing);
                l = null;
            } catch (D e) {
//			System.out.println("error 1 " + e.belongsT + " ");
                if (e.belongsT == LEVEL)
                    l = e.line;
                else
                    throw e;
            }
    }

    static int getDepth(String line) {
        int dp = 0;
        for (int i = 0; i < line.length(); i++) {
            if (line.charAt(i) == '.')
                dp++;
            else
                return dp;
        }
        return dp;
    }

    static String nextLine(Scanner sc, int requiredDepth, int[] d) throws Exception {
        String line = sc.nextLine().split("#", 2)[0]; //
        d[0]++;
        if (line.isBlank())
            return nextLine(sc, requiredDepth, d);
        int count = getDepth(line);
        var lim = line.substring(count);
        if (requiredDepth < count)
            throw new Exception("Skipped depth @ line " + d[0] + "!");
        else if (requiredDepth > count)
            throw new D(lim, count);
        return lim;
    }

    @SuppressWarnings("unused")
    public static enum PLACEHOLDER {

        PNAME(PlayerEvent.class, String.class, (event, state) -> event.getPlayer().getName()),
        PLAYER(PlayerEvent.class, Player.class, (event, state) -> event.getPlayer()),
        CLICKED(PlayerInteractAtEntityEvent.class, Entity.class, (event, state) -> event.getRightClicked()),
        ATTACKED(PrePlayerAttackEntityEvent.class, Entity.class, (event, state) -> event.getAttacked());


        BiFunction<? extends Event, programState, Object> mapp;
        Class<?> clazz;
        Class<?> clazzR;

        @SuppressWarnings("unchecked")
        private <T extends Event, R> PLACEHOLDER(Class<T> clazz, Class<R> clazzR, BiFunction<T, programState, R> f) {
            this.mapp = (BiFunction<? extends Event, programState, Object>) f;
            this.clazz = clazz;
            this.clazzR = clazzR;
        }
    }

    @SuppressWarnings("unused")
    public static enum COMMANDS {

        EFFECT((et, el, msg) -> {
            var a = ensureSize(msg.split("\\s+"), 2, 5);
            final var f = format(a[0], et).ensureAssignable(Entity.class);
            final PotionEffectType pet = Registry.POTION_EFFECT_TYPE.get(get(a, 1, Util.EMPTY_KEY));
            final int duration = get(a, 2, 20 * 5);
            final int amplifier = get(a, 3, (byte) 1);
            final boolean ambient = get(a, 4, true);
            final boolean particles = get(a, 4, true);
            final boolean icon = get(a, 4, true);
            return (PlayerEvent event, programState state) -> {
                if (f.apply(event, state) instanceof LivingEntity e) {
                    e.addPotionEffect(new PotionEffect(pet, duration, amplifier, ambient, particles, icon));
                    return true;
                }
                return false;
            };
        }),
        TEST((et, el, msg) -> {
            var f = format2String(msg, et);
            return (PlayerEvent event, programState state) -> {
                var str = f.apply(event, state);
                event.getPlayer().sendMessage(str);
                return str;
            };
        });


        cmd func;

        private <T extends Event> COMMANDS(cmd func) {
            this.func = func;
        }

    }

    static interface FieldSupplier {
        public Object get() throws NoSuchFieldException;
    }

    static interface FieldSetter {
        public void run() throws NoSuchFieldException;
    }

    public static interface cmd {
        public BiFunction<? extends Event, programState, Object> apply(Class<? extends Event> et, EventLocation el, String msg);
    }

    private static class D extends Exception {

        /**
         *
         */
        private static final long serialVersionUID = 4426989811327175713L;

        public String line;
        public int belongsT;

        public D(String l, int d) {
            this.line = l;
            this.belongsT = d;
        }
    }

    ;

    private static class program {

        public List<BiConsumer<Event, programState>> consumer = new ArrayList<>();

    }

    private static class programState {
        public HashMap<String, Object> memory = new HashMap<>();
    }

    static class NoSuchFieldException extends RuntimeException {
        private static final long serialVersionUID = -4080433932017325852L;
        String msg;

        public NoSuchFieldException(String msg) {
            this.msg = msg;
        }

        @Override
        public String getMessage() {
            return msg;
        }

    }

    static class UnapplicableEventException extends RuntimeException {
        private static final long serialVersionUID = -4080433932017325852L;
        String msg;

        public UnapplicableEventException(String msg) {
            this.msg = msg;
        }

        @Override
        public String getMessage() {
            return msg;
        }

    }

    public static record res(Class<?> result, BiFunction<? extends Event, programState, Object> func) {
        @SuppressWarnings("unchecked")
        public <T> BiFunction<Event, programState, T> ensureAssignable(Class<T> a) {
            if (!a.isAssignableFrom(result))
                throw new IllegalStateException(String.format("%s is not castable into %s!", result, a));
            return (BiFunction<Event, programState, T>) func;
        }
    }


}
