//package io.github.kartoffell.minecraft.rpm;
//
//import org.geysermc.geyser.api.pack.PackCodec;
//import org.geysermc.geyser.api.pack.ResourcePack;
//import org.geysermc.geyser.api.pack.ResourcePackManifest;
//import org.jspecify.annotations.NonNull;
//
//import java.io.IOException;
//import java.nio.ByteBuffer;
//import java.nio.channels.SeekableByteChannel;
//import java.security.MessageDigest;
//import java.security.NoSuchAlgorithmException;
//
//public class ByteBufferPathCodec extends PackCodec {
//
//    public static ByteBufferPathCodec byteBuffer(ByteBuffer byteBuffer) {
//        return new ByteBufferPathCodec(byteBuffer);
//    }
//    private final ByteBuffer bb;
//    private final byte[] sha256;
//    private ByteBufferPathCodec(ByteBuffer bb) {
//        this.bb = bb;
//        try {
//            final var digest = MessageDigest.getInstance("SHA256");
//            bb.position(0).limit(bb.capacity());
//            sha256 = digest.digest(bb.array());
//        } catch (NoSuchAlgorithmException e) {
//            throw new RuntimeException(e);
//        }
//    }
//
//    @Override
//    public byte @NonNull [] sha256() {
//        return sha256;
//    }
//
//    @Override
//    public long size() {
//        return bb.capacity();
//    }
//
//    @Override
//    public @NonNull SeekableByteChannel serialize() throws IOException {
//        return new SeekableByteChannel() {
//            long position;
//            @Override
//            public boolean isOpen() {
//                return true; //Always open
//            }
//
//            @Override
//            public void close() throws IOException {
//                //Nothing
//            }
//
//            @Override
//            public int read(ByteBuffer dst) throws IOException {
//                if(position == bb.capacity())
//                    return -1;
//                int readBytes = Math.toIntExact(Math.min(dst.remaining(), bb.capacity() - position));
//                dst.put(dst.position(), bb, Math.toIntExact(position), readBytes);
//                return readBytes;
//            }
//
//            @Override
//            public int write(ByteBuffer src) throws IOException {
//                throw new UnsupportedOperationException();
//            }
//
//            @Override
//            public long position() throws IOException {
//                return position;
//            }
//
//            @Override
//            public SeekableByteChannel position(long newPosition) throws IOException {
//                position = newPosition;
//                return this;
//            }
//
//            @Override
//            public long size() throws IOException {
//                return bb.capacity();
//            }
//
//            @Override
//            public SeekableByteChannel truncate(long size) throws IOException {
//                throw new UnsupportedOperationException();
//            }
//        };
//    }
//
//    @Override
//    protected ResourcePack create() {
//        return createBuilder().build();
//    }
//
//    @Override
//    protected ResourcePack.Builder createBuilder() {
//        PackCodec.path()
//        ResourcePackLoader.
//    }
//}
