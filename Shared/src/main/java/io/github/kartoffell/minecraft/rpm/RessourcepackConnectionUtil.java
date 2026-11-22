package io.github.kartoffell.minecraft.rpm;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.channel.socket.SocketChannel;
import io.netty.handler.codec.http.HttpHeaderNames;
import io.netty.handler.codec.http.HttpHeaderValues;
import io.netty.handler.codec.http.HttpResponseEncoder;
import io.netty.util.ReferenceCountUtil;
import io.netty.util.concurrent.DefaultEventExecutorGroup;
import io.netty.util.concurrent.EventExecutorGroup;
import org.checkerframework.checker.nullness.qual.Nullable;

import java.nio.ByteBuffer;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

/**
 * Utilities shared across paper and velocity.
 * This Class is a common implementation of a simple .zip serving host, meant to be injected into the minecraft/velocity channels.
 */
public class RessourcepackConnectionUtil extends ChannelInboundHandlerAdapter {

    public static final String CHANNEL_MESSAGE_ID_REGISTER = "rpm:geyser_register";
    public static final HttpResponseEncoder encoder = new HttpResponseEncoder();
    public static final String HANDLER_NAME = "ressourcepackmanager";
    public static final int RESSOURCEPACK_KEY_SIZE = 16;
    public static double BASE_DOWNLOAD_TIME = 5;
    public static double DOWNLOAD_TIME_PER_KB = 1 / 1200.0;
    public static int MAX_URL_LENGTH = 100;
    public static String RESPONSETEMPLATE = "HTTP/1.1 200 OK\nContent-Length: %s\n" + HttpHeaderNames.CONTENT_TYPE + ": application/zip\n" + HttpHeaderNames.CONNECTION + ": " + HttpHeaderValues.CLOSE + "\n\n";
    public Function<String, @Nullable ByteBuffer> MAP;
    public EventExecutorGroup offloadGroup =
            new DefaultEventExecutorGroup(1); // or CPU count

    public RessourcepackConnectionUtil(Function<String, ByteBuffer> mAP) {
        super();
        MAP = mAP;
    }

        private static final Random random = new Random(System.nanoTime());
    public static byte[] generateKey(UUID uuid, boolean bedrock) {
        var nkey = new byte[RessourcepackConnectionUtil.RESSOURCEPACK_KEY_SIZE];
        random.setSeed(uuid.hashCode());
        if (bedrock) {
            for (int i = 0; i < nkey.length - 7; i++)
                nkey[i] = (byte) ('A' + random.nextInt(25));
            nkey[nkey.length - 7] = '.';
            nkey[nkey.length - 6] = 'm';
            nkey[nkey.length - 5] = 'c';
            nkey[nkey.length - 4] = 'p';
            nkey[nkey.length - 3] = 'a';
            nkey[nkey.length - 2] = 'c';
            nkey[nkey.length - 1] = 'k';
        } else {
            for (int i = 0; i < nkey.length - 4; i++)
                nkey[i] = (byte) ('A' + random.nextInt(25));
            nkey[nkey.length - 4] = '.';
            nkey[nkey.length - 3] = 'z';
            nkey[nkey.length - 2] = 'i';
            nkey[nkey.length - 1] = 'p';
        }
        return nkey;
    }

    @Override
    public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
        if (msg instanceof SocketChannel child) {
            child.pipeline().addFirst(HANDLER_NAME, new ChannelInboundHandlerAdapter() {
                public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
                    a:
                    if (msg instanceof ByteBuf buff) {
                        if (buff.readableBytes() < 5 + RESSOURCEPACK_KEY_SIZE) break a;
                        if (buff.getByte(0) != 'G' || buff.getByte(1) != 'E' || buff.getByte(2) != 'T' || buff.getByte(3) != ' ' || buff.getByte(4) != '/')
                            break a;
                        byte[] keyar = new byte[RESSOURCEPACK_KEY_SIZE];
                        for (int i = 0; i < RESSOURCEPACK_KEY_SIZE; i++)
                            keyar[i] = buff.getByte(5 + i);
                        var key = new String(keyar);
                        //Remove all other handlers
                        child.pipeline().toMap().values().stream().filter((bd) -> bd != this).forEach((da) -> child.pipeline().remove(da)); //Remove all except this!
                        offloadGroup.execute(() -> { //Some other thread to offload!
                            final var dat = MAP.apply(key); //Get the pack data. This may or may not block for a short amount of time.
                            ctx.executor().execute(() -> { //Back to Netty thread
                                if (dat == null) {
                                    ctx.close();
                                    return;
                                }
                                String response = String.format(RESPONSETEMPLATE, dat.capacity());
                                ctx.channel().write(Unpooled.wrappedBuffer(response.getBytes()));
                                var future = ctx.channel().write(Unpooled.wrappedBuffer(dat)).addListener(ChannelFutureListener.CLOSE);
                                ctx.channel().flush();
                                ctx.executor().schedule(() -> {
                                    if (!future.isDone()) {
                                        ctx.close();
                                    }
                                }, (long) (BASE_DOWNLOAD_TIME + (DOWNLOAD_TIME_PER_KB * dat.capacity() / 1000)), TimeUnit.SECONDS);
                            });
                        });
                        ReferenceCountUtil.release(msg);
                        return;
                    }
                    child.pipeline().remove(HANDLER_NAME);
                    super.channelRead(ctx, msg);
                }

                ;
            });
        }
        super.channelRead(ctx, msg);
    }

    /**
     * Creates an unique and non-reversible url-safe key representing the given player.
     * @param p the player
     * @return the key
     */
    //	public static String getUniquePlayerKeyBase64(String name) {
    //		try {
    //			byte[] hash = MessageDigest.getInstance("MD5").digest(name.getBytes());
    //			return new BigInteger(1, hash).toString(16);
    //		} catch (NoSuchAlgorithmException e) {
    //			throw new IllegalStateException(e);
    //		}
    //	}

}
