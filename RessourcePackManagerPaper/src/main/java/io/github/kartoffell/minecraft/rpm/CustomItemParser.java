package Kartoffel.Licht.minecraft.ressourcepackmanager;


import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.Dynamic2CommandExceptionType;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import it.unimi.dsi.fastutil.objects.ReferenceArraySet;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.PatchedDataComponentMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.apache.commons.lang3.mutable.MutableObject;
import org.bukkit.NamespacedKey;
import org.bukkit.craftbukkit.inventory.CraftItemStack;
import org.bukkit.craftbukkit.inventory.CraftItemType;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.stream.Stream;


public class CustomItemParser {


    /* ===================== Errors ===================== */

    public static final char SYNTAX_START_COMPONENTS = '[';
    public static final char SYNTAX_END_COMPONENTS = ']';
    public static final char SYNTAX_COMPONENT_SEPARATOR = ',';
    public static final char SYNTAX_COMPONENT_ASSIGNMENT = '=';
    public static final char SYNTAX_REMOVED_COMPONENT = '!';
    static final DynamicCommandExceptionType ERROR_UNKNOWN_ITEM =
            new DynamicCommandExceptionType(
                    item -> Component.translatableEscape(
                            "argument.item.id.invalid", item
                    )
            );

    /* ===================== Syntax ===================== */
    static final DynamicCommandExceptionType ERROR_UNKNOWN_COMPONENT =
            new DynamicCommandExceptionType(
                    component -> Component.translatableEscape(
                            "arguments.item.component.unknown", component
                    )
            );
    static final Dynamic2CommandExceptionType ERROR_MALFORMED_COMPONENT =
            new Dynamic2CommandExceptionType(
                    (component, value) -> Component.translatableEscape(
                            "arguments.item.component.malformed", component, value
                    )
            );
    static final SimpleCommandExceptionType ERROR_EXPECTED_COMPONENT =
            new SimpleCommandExceptionType(
                    Component.translatable("arguments.item.component.expected")
            );
    static final DynamicCommandExceptionType ERROR_REPEATED_COMPONENT =
            new DynamicCommandExceptionType(
                    component -> Component.translatableEscape(
                            "arguments.item.component.repeated", component
                    )
            );
    static final Function<SuggestionsBuilder, CompletableFuture<Suggestions>> SUGGEST_NOTHING =
            SuggestionsBuilder::buildFuture;

    /* ===================== Suggestions ===================== */
    private static final DynamicCommandExceptionType ERROR_MALFORMED_ITEM =
            new DynamicCommandExceptionType(
                    item -> Component.translatableEscape(
                            "arguments.item.malformed", item
                    )
            );

    /* ===================== Fields ===================== */
    final HolderLookup.RegistryLookup<Item> items;
    final RegistryOps<Tag> registryOps;
    final TagParser<Tag> tagParser;

    /* ===================== Constructor ===================== */

    public CustomItemParser(HolderLookup.Provider registries) {
        this.items = registries.lookupOrThrow(net.minecraft.core.registries.Registries.ITEM);
        this.registryOps = registries.createSerializationContext(NbtOps.INSTANCE);
        this.tagParser = TagParser.create(this.registryOps);
    }

    /* ===================== Public API ===================== */

    @SuppressWarnings("unchecked")
    public static Holder<Item> getBase(Object o) { //Holder<Item> or CustomItem
        if (o instanceof Holder h) {
            return ((Holder<Item>) h);
        } else if (o instanceof CustomItem ci) {
            return ((CraftItemType<?>) ci.getMat().asItemType()).getHolder();
        }
        throw new IllegalArgumentException("Object " + o + " Illegal here!");
    }

//    private static void validateComponents(
//            StringReader reader,
//            Object item,
//            DataComponentPatch components
//    ) throws CommandSyntaxException {
//
//        DataComponentMap base =
//                getBase(item).value().components();
//
//        DataComponentMap patched =
//                PatchedDataComponentMap.fromPatch(base, components);
//        
//	
//        //TODO seems to cause IllegalAccessError due to private method
//        ItemStack.validateComponents(patched)
//                .getOrThrow(error -> CustomItemParser.ERROR_MALFORMED_ITEM.createWithContext(reader, error));
//    }

    public ItemResult parse(StringReader reader) throws CommandSyntaxException {
        MutableObject<Object> itemHolder = new MutableObject<>(); //Holder<Item> OR CustomItem
        DataComponentPatch.Builder patchBuilder = DataComponentPatch.builder();

        this.parse(reader, new Visitor() {

            @Override
            public void visitItem(Object item) {//Holder<Item> OR CustomItem
                itemHolder.setValue(item);
            }

            @Override
            public <T> void visitComponent(DataComponentType<T> component, T value) {
                patchBuilder.set(component, value);
            }

            @Override
            public <T> void visitRemovedComponent(DataComponentType<T> component) {
                patchBuilder.remove(component);
            }

            @Override
            public void visitSuggestions(Function<SuggestionsBuilder, CompletableFuture<Suggestions>> suggestions) {
//				throw new RuntimeException(); //TODO CUSTOM SEE
            }
        });

        Object holder = Objects.requireNonNull(//Holder<Item> OR CustomItem
                itemHolder.get(),
                "Parser gave no item"
        );

        DataComponentPatch patch = patchBuilder.build();
      //TODO seems to cause IllegalAccessError due to private method
//        validateComponents(reader, holder, patch); //Holder<Item> OR CustomItem

        return new ItemResult(holder, patch); //Holder<Item> OR CustomItem
    }

    public void parse(StringReader reader, Visitor visitor)
            throws CommandSyntaxException {

        int startCursor = reader.getCursor();
        try {
            new State(this, reader, visitor).parse();
        } catch (CommandSyntaxException ex) {
            reader.setCursor(startCursor);
            throw ex;
        }
    }

    /* ===================== Validation ===================== */

    public CompletableFuture<Suggestions> fillSuggestions(SuggestionsBuilder builder) {
        StringReader reader = new StringReader(builder.getInput());
        reader.setCursor(builder.getStart());

        SuggestionsVisitor visitor = new SuggestionsVisitor();
        State state = new State(this, reader, visitor);

        try {
            state.parse();
        } catch (CommandSyntaxException ignored) {
//        	System.out.println("ASD " + ignored);
        }

        return visitor.resolveSuggestions(builder, reader);
    }

    /* ===================== Inner Types ===================== */

    public interface Visitor {
        void visitItem(Object item);

        <T> void visitComponent(DataComponentType<T> component, T value);

        <T> void visitRemovedComponent(DataComponentType<T> component);

        void visitSuggestions(
                Function<SuggestionsBuilder, CompletableFuture<Suggestions>> suggestions
        );
    }

    public static class SuggestionsVisitor implements Visitor {

        private Function<SuggestionsBuilder, CompletableFuture<Suggestions>> suggestions;

        SuggestionsVisitor() {
            this.suggestions = CustomItemParser.SUGGEST_NOTHING;
        }

        @Override
        public void visitSuggestions(
                Function<SuggestionsBuilder, CompletableFuture<Suggestions>> suggestions
        ) {
            this.suggestions = suggestions;
        }

        public CompletableFuture<Suggestions> resolveSuggestions(
                SuggestionsBuilder builder,
                StringReader reader
        ) {
            return this.suggestions.apply(
                    builder.createOffset(reader.getCursor())
            );
        }

        @Override
        public void visitItem(Object item) {
            //DO nothing
        }

        @Override
        public <T> void visitComponent(DataComponentType<T> component, T value) {
            //DO nothing
        }

        @Override
        public <T> void visitRemovedComponent(DataComponentType<T> component) {
            //DO nothing
        }

    }

    public static class State {

        final CustomItemParser this$0;
        private final StringReader reader;
        private final CustomItemParser.Visitor visitor;

        State(CustomItemParser parser, StringReader reader, CustomItemParser.Visitor visitor) {
            this.this$0 = parser;
            this.reader = reader;
            this.visitor = visitor;
        }

        public static DataComponentType<?> readComponentType(StringReader reader)
                throws CommandSyntaxException {

            if (!reader.canRead()) {
                throw CustomItemParser.ERROR_EXPECTED_COMPONENT.createWithContext(reader);
            }

            int cursor = reader.getCursor();
            Identifier id = Identifier.read(reader);

            DataComponentType<?> type =
                    BuiltInRegistries.DATA_COMPONENT_TYPE.getValue(id);

            if (type != null && !type.isTransient()) {
                return type;
            }

            reader.setCursor(cursor);
            throw CustomItemParser.ERROR_UNKNOWN_COMPONENT
                    .createWithContext(reader, id);
        }

        public void parse() throws CommandSyntaxException {
            visitor.visitSuggestions(this::suggestItem);
            readItem();
            visitor.visitSuggestions(this::suggestStartComponents);

            if (reader.canRead() && reader.peek() == '[') {
                visitor.visitSuggestions(CustomItemParser.SUGGEST_NOTHING);
                readComponents();
            }
        }

        private void readItem() throws CommandSyntaxException {
            int cursor = reader.getCursor();
            Identifier id = Identifier.read(reader);

            Optional<Holder.Reference<Item>> holder =
                    this$0.items.get(ResourceKey.create(Registries.ITEM, id));

            Object itm = null;
            if (holder.isPresent())
                itm = holder.get();
            else if (Main.that.item_container != null)
                itm = Main.that.item_container.getCustomItemByNameOrNull(new NamespacedKey(id.getNamespace(), id.getPath()));
            if (itm == null) {
                reader.setCursor(cursor);
                throw CustomItemParser.ERROR_UNKNOWN_ITEM
                        .createWithContext(reader, id);
            }

            visitor.visitItem(
                    itm
            );
        }

        private void readComponents() throws CommandSyntaxException {
            reader.expect('[');
            visitor.visitSuggestions(this::suggestComponentAssignmentOrRemoval);

            Set<DataComponentType<?>> seen = new ReferenceArraySet<>();

            while (reader.canRead() && reader.peek() != ']') {
                reader.skipWhitespace();

                if (reader.canRead() && reader.peek() == '!') {
                    reader.skip();
                    visitor.visitSuggestions(this::suggestComponent);

                    DataComponentType<?> type = readComponentType(reader);
                    if (!seen.add(type)) {
                        throw CustomItemParser.ERROR_REPEATED_COMPONENT.create(type);
                    }

                    visitor.visitRemovedComponent(type);
                    visitor.visitSuggestions(CustomItemParser.SUGGEST_NOTHING);
                    reader.skipWhitespace();
                } else {
                    DataComponentType<?> type = readComponentType(reader);
                    if (!seen.add(type)) {
                        throw CustomItemParser.ERROR_REPEATED_COMPONENT.create(type);
                    }

                    visitor.visitSuggestions(this::suggestAssignment);
                    reader.skipWhitespace();
                    reader.expect('=');
                    visitor.visitSuggestions(CustomItemParser.SUGGEST_NOTHING);
                    reader.skipWhitespace();

                    readComponent(this$0.tagParser, this$0.registryOps, type);
                    reader.skipWhitespace();
                }

                visitor.visitSuggestions(this::suggestNextOrEndComponents);

                if (!reader.canRead() || reader.peek() != ',') {
                    break;
                }

                reader.skip();
                reader.skipWhitespace();
                visitor.visitSuggestions(this::suggestComponentAssignmentOrRemoval);

                if (!reader.canRead()) {
                    throw CustomItemParser.ERROR_EXPECTED_COMPONENT.createWithContext(reader);
                }
            }

            reader.expect(']');
            visitor.visitSuggestions(CustomItemParser.SUGGEST_NOTHING);
        }

        private <T, O> void readComponent(
                TagParser<O> tagParser,
                RegistryOps<O> ops,
                DataComponentType<T> component
        ) throws CommandSyntaxException {
            int cursor = reader.getCursor();
            O parsed = tagParser.parseAsArgument(reader);
            var d = component.codecOrThrow()
                    .parse(ops, parsed);
            var f = d.result();
            if (f.isEmpty()) {
                reader.setCursor(cursor);
                throw CustomItemParser.ERROR_MALFORMED_COMPONENT
                        .createWithContext(
                                reader,
                                component.toString(),
                                f
                        );
            }
            visitor.visitComponent(
                    component,
                    f.get()
            );
        }

        /* ============================
           Suggestions
           ============================ */

        private CompletableFuture<Suggestions> suggestStartComponents(SuggestionsBuilder builder) {
            if (builder.getRemaining().isEmpty()) {
                builder.suggest("[");
            }
            return builder.buildFuture();
        }

        private CompletableFuture<Suggestions> suggestNextOrEndComponents(SuggestionsBuilder builder) {
            if (builder.getRemaining().isEmpty()) {
                builder.suggest(",");
                builder.suggest("]");
            }
            return builder.buildFuture();
        }

        private CompletableFuture<Suggestions> suggestAssignment(SuggestionsBuilder builder) {
            if (builder.getRemaining().isEmpty()) {
                builder.suggest("=");
            }
            return builder.buildFuture();
        }

        private CompletableFuture<Suggestions> suggestItem(SuggestionsBuilder builder) {
            Stream<Identifier> str = this$0.items.listElementIds().map(ResourceKey::identifier);
            if (Main.that.item_container != null)
                str = Stream.concat(str, Main.that.identifierStream.stream());
            return SharedSuggestionProvider.suggestResource(
                    str,
                    builder
            );
        }

        private CompletableFuture<Suggestions> suggestComponentAssignmentOrRemoval(
                SuggestionsBuilder builder
        ) {
            builder.suggest("!");
            return suggestComponent(builder, "=");
        }

        private CompletableFuture<Suggestions> suggestComponent(SuggestionsBuilder builder) {
            return suggestComponent(builder, "");
        }

        private CompletableFuture<Suggestions> suggestComponent(
                SuggestionsBuilder builder,
                String suffix
        ) {
            String remaining = builder.getRemaining().toLowerCase(Locale.ROOT);

            SharedSuggestionProvider.filterResources(
                    BuiltInRegistries.DATA_COMPONENT_TYPE.entrySet(),
                    remaining,
                    entry -> entry.getKey().identifier(),
                    entry -> {
                        DataComponentType<?> type = entry.getValue();
                        if (type.codec() != null) {
                            builder.suggest(entry.getKey().identifier() + suffix);
                        }
                    }
            );

            return builder.buildFuture();
        }
    }

    public static final class ItemResult {
        private final Object item; //Holder<Item> OR CustomItem
        private final DataComponentPatch components;

        public ItemResult(Object item, DataComponentPatch components) {
            this.item = item;//Holder<Item> OR CustomItem
            this.components = components;
        }

        public Object item() {//Holder<Item> OR CustomItem
            return item;
        }

        public DataComponentPatch components() {
            return components;
        }

        @SuppressWarnings("unchecked")
        public org.bukkit.inventory.ItemStack createItemStack() {
            org.bukkit.inventory.ItemStack is = null;
            if (item instanceof Holder h) {
                is = new ItemStack(h).asBukkitMirror();
            } else if (item instanceof CustomItem ci) {
                is = ci.getItem();
            }
            if (is == null)
                throw new IllegalStateException("Invalid object " + item);
            ((CraftItemStack) is).handle.applyComponents(components);
            return is;
        }
    }

}
