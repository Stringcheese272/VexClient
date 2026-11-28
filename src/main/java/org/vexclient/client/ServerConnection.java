package org.vexclient.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/**
 * Minimal JSON request/response connection to the VexClient server over a WebSocket.
 * Messages:
 *   {"type":"request","id":1,"method":"...","data":...}
 *   {"type":"response","id":1,"result":...}
 *   {"type":"errorresponse","id":1,"error":"..."}
 *   {"type":"notification","method":"...","data":...}
 */
public final class ServerConnection implements WebSocket.Listener {
   private static final ObjectMapper MAPPER = new ObjectMapper();
   private final Map<Integer, CompletableFuture<JsonNode>> pending = new ConcurrentHashMap<>();
   private final Map<String, Consumer<JsonNode>> notificationHandlers = new ConcurrentHashMap<>();
   private final AtomicInteger nextId = new AtomicInteger(1);
   private final StringBuilder partial = new StringBuilder();
   private volatile Runnable onClose = () -> {};
   private volatile boolean closed = false;
   private WebSocket socket;

   /** Thrown (as the cause of a failed future) when the server answers a request with an error. */
   public static final class ServerErrorException extends RuntimeException {
      public ServerErrorException(String message) {
         super(message);
      }
   }

   private ServerConnection() {
   }

   public static ServerConnection connect(HttpClient http, String uri, long timeout, TimeUnit unit) throws Exception {
      ServerConnection connection = new ServerConnection();
      connection.socket = http.newWebSocketBuilder()
         .connectTimeout(Duration.ofMillis(unit.toMillis(timeout)))
         .buildAsync(URI.create(uri), connection)
         .get(timeout, unit);
      return connection;
   }

   public CompletableFuture<JsonNode> request(String method, Object data, Duration timeout) {
      if (this.closed) {
         return CompletableFuture.failedFuture(new IllegalStateException("Connection closed"));
      }

      int id = this.nextId.getAndIncrement();
      CompletableFuture<JsonNode> future = new CompletableFuture<>();
      this.pending.put(id, future);
      ObjectNode message = MAPPER.createObjectNode();
      message.put("type", "request");
      message.put("id", id);
      message.put("method", method);
      message.set("data", MAPPER.valueToTree(data));
      synchronized (this) {
         this.socket.sendText(message.toString(), true);
      }

      return future.orTimeout(timeout.toMillis(), TimeUnit.MILLISECONDS).whenComplete((result, error) -> this.pending.remove(id));
   }

   public void onNotification(String method, Consumer<JsonNode> handler) {
      this.notificationHandlers.put(method, handler);
   }

   public void onClose(Runnable handler) {
      this.onClose = handler;
      if (this.closed) {
         handler.run();
      }
   }

   public void close() {
      if (!this.closed) {
         try {
            this.socket.sendClose(WebSocket.NORMAL_CLOSURE, "bye");
         } catch (Exception ignored) {
         }
         this.socket.abort();
         this.markClosed();
      }
   }

   private void markClosed() {
      if (!this.closed) {
         this.closed = true;
         IllegalStateException error = new IllegalStateException("Connection closed");
         this.pending.values().forEach(future -> future.completeExceptionally(error));
         this.pending.clear();
         this.onClose.run();
      }
   }

   private void handle(String text) {
      JsonNode message;
      try {
         message = MAPPER.readTree(text);
      } catch (Exception e) {
         return;
      }

      String type = message.path("type").asText();
      switch (type) {
         case "response" -> {
            CompletableFuture<JsonNode> future = this.pending.remove(message.path("id").asInt());
            if (future != null) {
               future.complete(message.get("result"));
            }
         }
         case "errorresponse" -> {
            CompletableFuture<JsonNode> future = this.pending.remove(message.path("id").asInt());
            if (future != null) {
               JsonNode error = message.get("error");
               future.completeExceptionally(new ServerErrorException(error == null ? "Server error" : error.asText(error.toString())));
            }
         }
         case "notification" -> {
            Consumer<JsonNode> handler = this.notificationHandlers.get(message.path("method").asText());
            if (handler != null) {
               handler.accept(message.get("data"));
            }
         }
         default -> {
         }
      }
   }

   @Override
   public void onOpen(WebSocket webSocket) {
      webSocket.request(1);
   }

   @Override
   public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
      this.partial.append(data);
      if (last) {
         String text = this.partial.toString();
         this.partial.setLength(0);
         this.handle(text);
      }

      webSocket.request(1);
      return null;
   }

   @Override
   public CompletionStage<?> onClose(WebSocket webSocket, int statusCode, String reason) {
      this.markClosed();
      return null;
   }

   @Override
   public void onError(WebSocket webSocket, Throwable error) {
      this.markClosed();
   }
}
