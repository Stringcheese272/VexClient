package org.vexclient.impl.features;

import com.google.gson.JsonObject;
import java.io.DataInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.net.StandardProtocolFamily;
import java.net.UnixDomainSocketAddress;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.Channels;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.minecraft.client.Minecraft;
import org.vexclient.config.Config;
import org.vexclient.core.VexClient;

/**
 * Discord Rich Presence: "Playing VexClient" with the Vex logo, whether you're in singleplayer, multiplayer
 * or the menus, and the Minecraft version. The server address is never shown. Talks to the Discord app on this computer over its local IPC pipe; nothing is
 * sent to Vex's servers. All pipe work happens on its own thread, so a slow or missing Discord never
 * stalls the game.
 */
public final class DiscordPresence {
   /**
    * The "VexClient" Discord application: its name shows after "Playing", and its Rich Presence art
    * asset called "logo" is the picture.
    */
   public static final String APPLICATION_ID = "1580931600412184579";
   /** The button under the presence (other people see it; Discord hides your own buttons from you). */
   private static final String BUTTON_LABEL = "Get VexClient";
   private static final String WEBSITE = "https://vexclient.dev";
   private static final String LOGO_ASSET = "logo";
   private static final ExecutorService THREAD = Executors.newSingleThreadExecutor(r -> {
      Thread t = new Thread(r, "VexClient Discord presence");
      t.setDaemon(true);
      return t;
   });
   private static final long STARTED = System.currentTimeMillis() / 1000L;
   private static final String MC_VERSION = version("minecraft");
   private static final String VEX_VERSION = version("vexclient");
   private static String shown;
   private static long nextTry;
   private static int checkTicks;
   private static boolean busy;
   private static boolean warnedNoApp;
   // Only touched on the presence thread.
   private static Pipe pipe;

   private DiscordPresence() {
   }

   /** Every tick (from VexClient): once a second, works out what to show and sends it if it changed. */
   public static void update() {
      if (checkTicks-- > 0 || busy) {
         return;
      }
      checkTicks = 20;
      if (APPLICATION_ID.startsWith("0000")) {
         if (!warnedNoApp && Config.discordPresence.value) {
            warnedNoApp = true;
            VexClient.LOGGER.info("Discord presence: no Discord application ID set yet");
         }
         return;
      }
      String want = Config.discordPresence.value ? activity() : null;
      long now = System.currentTimeMillis();
      if (Objects.equals(want, shown) && (want == null || pipe != null || now < nextTry)) {
         return;
      }
      busy = true;
      THREAD.execute(() -> {
         try {
            send(want);
            shown = want;
         } catch (IOException e) {
            close();
            shown = null;
            // Discord isn't running (or went away): try again in a little while.
            nextTry = System.currentTimeMillis() + 15_000L;
         } finally {
            busy = false;
         }
      });
   }

   /** What we're doing: "Singleplayer · 1.21.11", "Multiplayer · 1.21.11" or "In the menus · 1.21.11". */
   private static String activity() {
      Minecraft mc = Minecraft.getInstance();
      String where = mc.level == null ? "In the menus" : mc.hasSingleplayerServer() ? "Singleplayer" : "Multiplayer";
      return where + " · " + MC_VERSION;
   }

   private static String version(String mod) {
      return net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer(mod).map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("");
   }

   private static void send(String what) throws IOException {
      if (what == null) {
         if (pipe != null) {
            command(null);
            close();
         }
         return;
      }
      if (pipe == null) {
         pipe = Pipe.open();
         JsonObject hello = new JsonObject();
         hello.addProperty("v", 1);
         hello.addProperty("client_id", APPLICATION_ID);
         pipe.write(0, hello.toString());
         pipe.read();
         VexClient.LOGGER.info("Discord presence connected");
      }
      JsonObject activity = new JsonObject();
      activity.addProperty("details", what);
      JsonObject timestamps = new JsonObject();
      timestamps.addProperty("start", STARTED);
      activity.add("timestamps", timestamps);
      JsonObject assets = new JsonObject();
      assets.addProperty("large_image", LOGO_ASSET);
      assets.addProperty("large_text", VEX_VERSION.isEmpty() ? "VexClient" : "VexClient " + VEX_VERSION.replaceAll("\\+.*", ""));
      activity.add("assets", assets);
      com.google.gson.JsonArray buttons = new com.google.gson.JsonArray();
      JsonObject website = new JsonObject();
      website.addProperty("label", BUTTON_LABEL);
      website.addProperty("url", WEBSITE);
      buttons.add(website);
      activity.add("buttons", buttons);
      command(activity);
   }

   private static void command(JsonObject activity) throws IOException {
      JsonObject args = new JsonObject();
      args.addProperty("pid", ProcessHandle.current().pid());
      args.add("activity", activity);
      JsonObject message = new JsonObject();
      message.addProperty("cmd", "SET_ACTIVITY");
      message.add("args", args);
      message.addProperty("nonce", UUID.randomUUID().toString());
      pipe.write(1, message.toString());
      pipe.read();
   }

   private static void close() {
      if (pipe != null) {
         pipe.close();
         pipe = null;
      }
   }

   /** Discord's local IPC: a named pipe on Windows, a Unix socket elsewhere. Frames are (op, length, JSON). */
   private record Pipe(InputStream in, OutputStream out, AutoCloseable handle) {
      static Pipe open() throws IOException {
         for (int i = 0; i < 10; ++i) {
            try {
               if (File.separatorChar == '\\') {
                  RandomAccessFile file = new RandomAccessFile("\\\\.\\pipe\\discord-ipc-" + i, "rw");
                  return new Pipe(Channels.newInputStream(file.getChannel()), Channels.newOutputStream(file.getChannel()), file);
               }
               String dir = System.getenv("XDG_RUNTIME_DIR");
               if (dir == null) {
                  dir = System.getenv("TMPDIR");
               }
               if (dir == null) {
                  dir = "/tmp";
               }
               SocketChannel socket = SocketChannel.open(StandardProtocolFamily.UNIX);
               try {
                  socket.connect(UnixDomainSocketAddress.of(dir + "/discord-ipc-" + i));
               } catch (IOException e) {
                  socket.close();
                  throw e;
               }
               return new Pipe(Channels.newInputStream(socket), Channels.newOutputStream(socket), socket);
            } catch (IOException e) {
               // Not this one; Discord uses the first free number.
            }
         }
         throw new IOException("Discord isn't running");
      }

      void write(int op, String json) throws IOException {
         byte[] body = json.getBytes(StandardCharsets.UTF_8);
         ByteBuffer frame = ByteBuffer.allocate(8 + body.length).order(ByteOrder.LITTLE_ENDIAN);
         frame.putInt(op).putInt(body.length).put(body);
         this.out.write(frame.array());
         this.out.flush();
      }

      /** Reads (and drops) Discord's reply, so the pipe never fills up. */
      void read() throws IOException {
         DataInputStream data = new DataInputStream(this.in);
         byte[] header = new byte[8];
         data.readFully(header);
         ByteBuffer head = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN);
         int op = head.getInt();
         int length = head.getInt();
         if (length < 0 || length > 1 << 20) {
            throw new IOException("bad Discord reply");
         }
         data.readFully(new byte[length]);
         if (op == 2) {
            throw new IOException("Discord closed the connection");
         }
      }

      void close() {
         try {
            this.handle.close();
         } catch (Exception e) {
            // Already gone.
         }
      }
   }
}
