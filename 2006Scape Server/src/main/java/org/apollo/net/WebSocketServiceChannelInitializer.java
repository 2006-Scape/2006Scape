package org.apollo.net;

import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.channel.ChannelFutureListener;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.http.*;
import java.nio.charset.StandardCharsets;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.socket.SocketChannel;
import io.netty.handler.codec.http.HttpObjectAggregator;
import io.netty.handler.codec.http.HttpServerCodec;
import io.netty.handler.codec.http.websocketx.WebSocketServerProtocolHandler;
import io.netty.handler.timeout.IdleStateHandler;

import org.apollo.net.codec.handshake.HandshakeDecoder;

/**
 * A {@link ChannelInitializer} for browser WebSocket connections, bridging
 * binary WebSocket frames into the standard Apollo {@link HandshakeDecoder} pipeline.
 */
public final class WebSocketServiceChannelInitializer extends ChannelInitializer<SocketChannel> {

	/**
	 * The network event handler.
	 */
	private final ChannelInboundHandlerAdapter handler;

	/**
	 * Creates the WebSocket service pipeline factory.
	 *
	 * @param handler The networking event handler.
	 */
	public WebSocketServiceChannelInitializer(ChannelInboundHandlerAdapter handler) {
		this.handler = handler;
	}

	@Override
	protected void initChannel(SocketChannel ch) throws Exception {
		ChannelPipeline pipeline = ch.pipeline();
		pipeline.addLast("httpCodec", new HttpServerCodec());
		pipeline.addLast("httpAggregator", new HttpObjectAggregator(65536));
		pipeline.addLast("httpStatus", new SimpleChannelInboundHandler<FullHttpRequest>() {
            @Override protected void channelRead0(ChannelHandlerContext ctx, FullHttpRequest request) {
                if ("websocket".equalsIgnoreCase(request.headers().get("Upgrade"))) {
                    ctx.fireChannelRead(request.retain());
                    return;
                }
                String path = new QueryStringDecoder(request.uri()).path();
                boolean root = path.isEmpty() || "/".equals(path) || "/health".equals(path);
                boolean get = HttpMethod.GET.equals(request.method()) || HttpMethod.HEAD.equals(request.method());
                HttpResponseStatus status = !get ? HttpResponseStatus.METHOD_NOT_ALLOWED : root ? HttpResponseStatus.OK : HttpResponseStatus.NOT_FOUND;
                byte[] body = (root && get ? "Scapegod server online. Connect using the Scapegod game client." : status.toString()).getBytes(StandardCharsets.UTF_8);
                FullHttpResponse response = new DefaultFullHttpResponse(HttpVersion.HTTP_1_1, status, HttpMethod.HEAD.equals(request.method()) ? Unpooled.EMPTY_BUFFER : Unpooled.wrappedBuffer(body));
                response.headers().set("Content-Type", "text/plain; charset=utf-8");
                response.headers().set("Content-Length", body.length);
                response.headers().set("Connection", "close");
                ctx.writeAndFlush(response).addListener(ChannelFutureListener.CLOSE);
            }
        });
		pipeline.addLast("wsProtocol", new WebSocketServerProtocolHandler("/", null, true));
		pipeline.addLast("wsFrameCodec", new WebSocketFrameCodec());
		pipeline.addLast("handshakeDecoder", new HandshakeDecoder());
		pipeline.addLast("timeout", new IdleStateHandler(NetworkConstants.IDLE_TIME, 0, 0));
		pipeline.addLast("handler", handler);
	}

}
