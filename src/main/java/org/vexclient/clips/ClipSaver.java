package org.vexclient.clips;

import java.io.BufferedOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import org.vexclient.common.provider.Providers;

/** Turns the last part of the instant replay into an MP4 in the clips folder. */
public final class ClipSaver {
   private static final long NANOS = 1_000_000_000L;
   private static final DateTimeFormatter NAME = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss");
   private static volatile boolean saving;
   private static volatile String status = "";

   private ClipSaver() {
   }

   public static boolean saving() {
      return saving;
   }

   /** What the last save did, for the Clips page. */
   public static String status() {
      return status;
   }

   /** Saves the last clip-length seconds, in the background. */
   public static void save() {
      ReplayBuffer.Session session = ReplayBuffer.session();
      if (session == null || !session.alive) {
         Clips.notify("Instant replay is off", "Turn it on in the Clips tab first");
         return;
      }
      if (saving) {
         return;
      }
      saving = true;
      status = "Saving clip...";
      long endNs = System.nanoTime();
      int seconds = ClipConfig.length.value;
      Thread thread = new Thread(() -> {
         try {
            File clip = write(session, endNs, seconds);
            status = "Saved " + clip.getName();
            Clips.saved(clip);
         } catch (Exception e) {
            Providers.vex.logError("Couldn't save a clip", e);
            status = "Couldn't save the clip: " + (e.getMessage() == null ? e.toString() : e.getMessage());
            Clips.notify("Clip not saved", e.getMessage() == null ? "Something went wrong" : e.getMessage());
         } finally {
            saving = false;
         }
      }, "VexClient clip saver");
      thread.setDaemon(true);
      thread.start();
   }

   private static File write(ReplayBuffer.Session session, long endNs, int seconds) throws Exception {
      // Wait for the segment holding the moment the key was pressed to be finished.
      long endFrame = session.frameNow();
      if (endFrame < 0) {
         throw new IOException("Nothing recorded yet");
      }
      // The encoder can run a little behind on a busy computer; give it time to catch up.
      long deadline = System.currentTimeMillis() + 10000L;
      while (session.finishedUpTo() < endFrame && System.currentTimeMillis() < deadline && session.alive) {
         Thread.sleep(100L);
      }
      long startFrame = endFrame - (long)seconds * session.fps;
      List<ReplayBuffer.Segment> chosen = new ArrayList<>();
      for (ReplayBuffer.Segment segment : session.segments()) {
         if (segment.endFrame() > startFrame && segment.startFrame() < endFrame && segment.file().isFile()) {
            chosen.add(segment);
         }
      }
      if (chosen.isEmpty()) {
         throw new IOException("Nothing recorded yet");
      }

      File work = new File(Providers.vex.getClient().getRunDirectory(), "vexclient/replay-save");
      deleteTree(work);
      Files.createDirectories(work.toPath());
      try {
         // Copy right away: the replay reuses these files a few seconds from now.
         StringBuilder list = new StringBuilder();
         for (int i = 0; i < chosen.size(); ++i) {
            File copy = new File(work, "part" + i + ".ts");
            Files.copy(chosen.get(i).file().toPath(), copy.toPath(), StandardCopyOption.REPLACE_EXISTING);
            list.append("file '").append(copy.getName()).append("'\n");
         }
         Files.writeString(new File(work, "list.txt").toPath(), list.toString(), StandardCharsets.UTF_8);

         boolean audio = session.gameAudio != null || session.micAudio != null;
         if (audio) {
            writeAudio(new File(work, "audio.wav"), session, chosen);
         }

         File folder = Clips.folder();
         Files.createDirectories(folder.toPath());
         File out = new File(folder, "VexClient_" + LocalDateTime.now().format(NAME) + ".mp4");
         for (int n = 2; out.exists(); ++n) {
            out = new File(folder, "VexClient_" + LocalDateTime.now().format(NAME) + "_" + n + ".mp4");
         }
         List<String> args = new ArrayList<>(List.of("-hide_banner", "-loglevel", "error", "-y", "-f", "concat", "-safe", "0", "-i", new File(work, "list.txt").getPath()));
         if (audio) {
            args.addAll(List.of("-i", new File(work, "audio.wav").getPath(), "-map", "0:v", "-map", "1:a", "-c:a", "aac", "-b:a", "192k", "-shortest"));
         }
         args.addAll(List.of("-c:v", "copy", "-movflags", "+faststart", out.getPath()));
         Ffmpeg.run(args, 120);
         Clips.makeThumbnail(out);
         return out;
      } finally {
         deleteTree(work);
      }
   }

   /** The game and microphone audio for exactly the frames in these segments, mixed. */
   private static void writeAudio(File file, ReplayBuffer.Session session, List<ReplayBuffer.Segment> segments) throws IOException {
      long totalFrames = 0;
      for (ReplayBuffer.Segment s : segments) {
         totalFrames += samplesFor(s, session.fps);
      }
      float game = ClipConfig.gameVolume.value / 100.0F;
      float mic = ClipConfig.micVolume.value / 100.0F;
      try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(new FileOutputStream(file), 1 << 16))) {
         writeWavHeader(out, totalFrames);
         byte[] bytes = new byte[0];
         for (ReplayBuffer.Segment s : segments) {
            int frames = (int)samplesFor(s, session.fps);
            int[] mix = new int[frames * 2];
            long from = session.timeOf(s.startFrame()) + ClipConfig.audioSync.value * 1_000_000L;
            if (session.gameAudio != null) {
               session.gameAudio.mixInto(mix, from, game);
            }
            if (session.micAudio != null) {
               session.micAudio.mixInto(mix, from, mic);
            }
            if (bytes.length < mix.length * 2) {
               bytes = new byte[mix.length * 2];
            }
            for (int i = 0; i < mix.length; ++i) {
               int v = Math.max(-32768, Math.min(32767, mix[i]));
               bytes[i * 2] = (byte)v;
               bytes[i * 2 + 1] = (byte)(v >> 8);
            }
            out.write(bytes, 0, mix.length * 2);
         }
      }
   }

   private static long samplesFor(ReplayBuffer.Segment segment, int fps) {
      return (segment.endFrame() - segment.startFrame()) * AudioTrack.RATE / fps;
   }

   private static void writeWavHeader(OutputStream out, long frames) throws IOException {
      long data = frames * 4;
      out.write("RIFF".getBytes(StandardCharsets.US_ASCII));
      le32(out, (int)(36 + data));
      out.write("WAVEfmt ".getBytes(StandardCharsets.US_ASCII));
      le32(out, 16);
      le16(out, 1);
      le16(out, 2);
      le32(out, AudioTrack.RATE);
      le32(out, AudioTrack.RATE * 4);
      le16(out, 4);
      le16(out, 16);
      out.write("data".getBytes(StandardCharsets.US_ASCII));
      le32(out, (int)data);
   }

   private static void le32(OutputStream out, int v) throws IOException {
      out.write(v);
      out.write(v >> 8);
      out.write(v >> 16);
      out.write(v >> 24);
   }

   private static void le16(OutputStream out, int v) throws IOException {
      out.write(v);
      out.write(v >> 8);
   }

   static void deleteTree(File dir) {
      File[] files = dir.listFiles();
      if (files != null) {
         for (File f : files) {
            if (f.isDirectory()) {
               deleteTree(f);
            }
            f.delete();
         }
      }
      dir.delete();
   }
}
