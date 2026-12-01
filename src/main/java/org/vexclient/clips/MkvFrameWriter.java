package org.vexclient.clips;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/**
 * Streams raw RGBA frames to ffmpeg as a minimal Matroska file, so every frame carries the moment
 * it was captured (in milliseconds). ffmpeg then builds a steady frame rate from those times
 * itself: a slow frame is held, a skipped one doesn't stretch the video, and the video always
 * runs at real speed.
 */
final class MkvFrameWriter {
   private static final long UNKNOWN_SIZE = 0x01FFFFFFFFFFFFFFL;
   private final OutputStream out;
   private long clusterStart = -1;
   private long last = -1;

   MkvFrameWriter(OutputStream out, int width, int height) throws IOException {
      this.out = out;
      ByteArrayOutputStream header = new ByteArrayOutputStream();
      element(header, 0x1A45DFA3, concat(
         uint(0x4286, 1), uint(0x42F7, 1), uint(0x42F2, 4), uint(0x42F3, 8),
         string(0x4282, "matroska"), uint(0x4287, 4), uint(0x4285, 2)));
      id(header, 0x18538067);
      header.write(sizeBytes(UNKNOWN_SIZE));
      element(header, 0x1549A966, concat(uint(0x2AD7B1, 1_000_000L), string(0x4D80, "VexClient"), string(0x5741, "VexClient")));
      byte[] video = concat(uint(0xB0, width), uint(0xBA, height), bytes(0x2EB524, "RGBA".getBytes(StandardCharsets.US_ASCII)));
      byte[] track = concat(uint(0xD7, 1), uint(0x73C5, 1), uint(0x83, 1), string(0x86, "V_UNCOMPRESSED"), bytes(0xE0, video));
      element(header, 0x1654AE6B, bytes(0xAE, track));
      this.out.write(header.toByteArray());
   }

   /** One frame at this time (ms from the start). Times must go up; a repeat is skipped. */
   boolean write(long ms, byte[] pixels, int length) throws IOException {
      if (ms <= this.last) {
         return false;
      }
      this.last = ms;
      if (this.clusterStart < 0 || ms - this.clusterStart > 30000L) {
         // A new cluster (block times are 16-bit offsets from the cluster's time).
         ByteArrayOutputStream cluster = new ByteArrayOutputStream();
         id(cluster, 0x1F43B675);
         cluster.write(sizeBytes(UNKNOWN_SIZE));
         cluster.write(uint(0xE7, ms));
         this.out.write(cluster.toByteArray());
         this.clusterStart = ms;
      }
      int offset = (int)(ms - this.clusterStart);
      ByteArrayOutputStream block = new ByteArrayOutputStream(16);
      id(block, 0xA3);
      block.write(sizeBytes(4L + length));
      block.write(0x81);
      block.write(offset >> 8);
      block.write(offset);
      block.write(0x80);
      this.out.write(block.toByteArray());
      this.out.write(pixels, 0, length);
      this.out.flush();
      return true;
   }

   private static void id(ByteArrayOutputStream out, int id) {
      if (id > 0xFFFFFF) {
         out.write(id >>> 24);
      }
      if (id > 0xFFFF) {
         out.write(id >>> 16);
      }
      if (id > 0xFF) {
         out.write(id >>> 8);
      }
      out.write(id);
   }

   /** An 8-byte size: the 0x01 marker then seven bytes. */
   private static byte[] sizeBytes(long size) {
      byte[] b = new byte[8];
      b[0] = 0x01;
      for (int i = 7; i >= 1; --i) {
         b[i] = (byte)size;
         size >>>= 8;
      }
      return b;
   }

   private static void element(ByteArrayOutputStream out, int id, byte[] data) throws IOException {
      id(out, id);
      out.write(sizeBytes(data.length));
      out.write(data);
   }

   private static byte[] bytes(int id, byte[] data) throws IOException {
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      element(out, id, data);
      return out.toByteArray();
   }

   private static byte[] uint(int id, long value) throws IOException {
      byte[] data = new byte[8];
      for (int i = 7; i >= 0; --i) {
         data[i] = (byte)value;
         value >>>= 8;
      }
      return bytes(id, data);
   }

   private static byte[] string(int id, String value) throws IOException {
      return bytes(id, value.getBytes(StandardCharsets.UTF_8));
   }

   private static byte[] concat(byte[]... parts) throws IOException {
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      for (byte[] p : parts) {
         out.write(p);
      }
      return out.toByteArray();
   }
}
