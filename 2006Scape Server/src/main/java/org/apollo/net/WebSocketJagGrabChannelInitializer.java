package org.apollo.net;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.socket.SocketChannel;
import io.netty.handler.codec.DelimiterBasedFrameDecoder;
import io.netty.handler.codec.http.HttpObjectAggregator;
import io.netty.handler.codec.http.HttpServerCodec;
import io.netty.handler.codec.http.websocketx.WebSocketServerProtocolHandler;
import io.netty.handler.codec.string.StringDecoder;
import io.netty.handler.timeout.IdleStateHandler;

import java.nio.charset.Charset;

import org.apollo.net.codec.jaggrab.JagGrabRequestDecoder;
import org.apollo.net.codec.jaggrab.JagGrabResponseEncoder;

import com.google.common.base.Charsets;

/**
 * WebSocket-wrapped JAGGRAB {@link ChannelInitializer} for browser clients (port 44595).
 */
public final class WebSocketJagGrabChannelInitializer extends ChannelInitializer<SocketChannel> {

	private static final ByteBuf DOUBLE_LINE_FEED_DELIMITER = Unpooled.buffer(2);
	private static final Charset JAGGRAB_CHARSET = Charsets.US_ASCII;
	private static final int MAX_REQUEST_LENGTH = 8192;

	static {
		DOUBLE_LINE_FEED_DELIMITER.writeByte(10).writeByte(10);
	}

	private final ChannelInboundHandlerAdapter handler;

	public WebSocketJagGrabChannelInitializer(ChannelInboundHandlerAdapter handler) {
		this.handler = handler;
	}

	@Override
	protected void initChannel(SocketChannel ch) throws Exception {
		ChannelPipeline pipeline = ch.pipeline();
		pipeline.addLast("httpCodec", new HttpServerCodec());
		pipeline.addLast("httpAggregator", new HttpObjectAggregator(65536));
		pipeline.addLast("wsProtocol", new WebSocketServerProtocolHandler("/", null, true));
		pipeline.addLast("wsFrameCodec", new WebSocketFrameCodec());
		pipeline.addLast("framer", new DelimiterBasedFrameDecoder(MAX_REQUEST_LENGTH, DOUBLE_LINE_FEED_DELIMITER));
		pipeline.addLast("string-decoder", new StringDecoder(JAGGRAB_CHARSET));
		pipeline.addLast("jaggrab-decoder", new JagGrabRequestDecoder());
		pipeline.addLast("jaggrab-encoder", new JagGrabResponseEncoder());
		pipeline.addLast("timeout", new IdleStateHandler(NetworkConstants.IDLE_TIME, 0, 0));
		pipeline.addLast("handler", handler);
	}

}
