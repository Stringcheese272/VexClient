package org.vexclient.media;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Time-synced lyrics for the song that's playing, from LRCLIB (lrclib.net, free and keyless). Each
 * song is looked up once, in the background; until it arrives (or if there are none) there are no lines.
 */
public final class Lyrics {
   public record Line(long timeMs, String text) {
   }

   private static final String API = "https://lrclib.net/api/";
   private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).followRedirects(HttpClient.Redirect.NORMAL).build();
   private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(r -> {
      Thread t = new Thread(r, "VexClient lyrics");
      t.setDaemon(true);
      return t;
   });
   /** Song key -> its lines; an empty list means none were found. */
   private static final Map<String, List<Line>> CACHE = new ConcurrentHashMap<>();
   private static final Map<String, Boolean> PENDING = new ConcurrentHashMap<>();
   private static final Pattern LRC = Pattern.compile("^\\[(\\d+):(\\d+)(?:[.:](\\d+))?\\](.*)$");
   /** "(Official Video)", "[Lyrics]", "ft. Someone" and the like, which song databases don't have. */
   private static final Pattern NOISE = Pattern.compile("\\s*[\\(\\[][^\\)\\]]*(official|video|audio|lyric|visuali[sz]er|music|clip|hd|4k|explicit|remaster)[^\\)\\]]*[\\)\\]]|\\s+(ft\\.?|feat\\.?)\\s.*$", Pattern.CASE_INSENSITIVE);

   private Lyrics() {
   }

   private static String key(MediaSession.Track track) {
      return track.artist() + "\n" + track.title();
   }

   /** The song's lines in time order, or null while they're still being looked up. */
   public static List<Line> lines(MediaSession.Track track) {
      if (track == null || track.title().isBlank()) {
         return Collections.emptyList();
      }
      String key = key(track);
      List<Line> cached = CACHE.get(key);
      if (cached != null) {
         return cached;
      }
      if (PENDING.putIfAbsent(key, Boolean.TRUE) == null) {
         String title = track.title(), artist = track.artist();
         long duration = track.durationMs();
         WORKER.execute(() -> {
            List<Line> found;
            try {
               found = find(title, artist, duration);
            } catch (Exception e) {
               found = Collections.emptyList();
            }
            if (CACHE.size() > 200) {
               CACHE.clear();
            }
            CACHE.put(key, found);
            PENDING.remove(key);
         });
      }
      return null;
   }

   private static List<Line> find(String title, String artist, long durationMs) throws Exception {
      String song = clean(title);
      String singer = artist.replaceAll("\\s*-\\s*Topic$", "").trim();
      // Videos are often titled "Artist - Song", with the channel as the artist.
      int dash = song.indexOf(" - ");
      if (dash > 0 && (singer.isEmpty() || !song.toLowerCase().contains(singer.toLowerCase()) || dash < song.length() - 3)) {
         String left = song.substring(0, dash).trim(), right = song.substring(dash + 3).trim();
         if (!left.isEmpty() && !right.isEmpty()) {
            List<Line> split = exact(right, left, durationMs);
            if (!split.isEmpty()) {
               return split;
            }
         }
      }
      if (!singer.isEmpty()) {
         List<Line> lines = exact(song, singer, durationMs);
         if (!lines.isEmpty()) {
            return lines;
         }
      }
      return search(singer.isEmpty() ? song : song + " " + singer, durationMs);
   }

   private static String clean(String title) {
      String s = title;
      for (int i = 0; i < 3; ++i) {
         s = NOISE.matcher(s).replaceAll("");
      }
      return s.trim();
   }

   private static List<Line> exact(String song, String artist, long durationMs) throws Exception {
      String url = API + "get?track_name=" + enc(song) + "&artist_name=" + enc(artist) + (durationMs > 0 ? "&duration=" + Math.round(durationMs / 1000.0) : "");
      JsonElement json = get(url);
      if (json != null && json.isJsonObject()) {
         List<Line> lines = parse(json.getAsJsonObject());
         if (!lines.isEmpty()) {
            return lines;
         }
      }
      // The duration has to match closely for "get"; search without it before giving up.
      JsonElement results = get(API + "search?track_name=" + enc(song) + "&artist_name=" + enc(artist));
      return best(results, durationMs);
   }

   private static List<Line> search(String query, long durationMs) throws Exception {
      return best(get(API + "search?q=" + enc(query)), durationMs);
   }

   /** The result closest in length to the song that has synced lyrics. */
   private static List<Line> best(JsonElement results, long durationMs) {
      if (results == null || !results.isJsonArray()) {
         return Collections.emptyList();
      }
      JsonArray array = results.getAsJsonArray();
      JsonObject pick = null;
      double bestGap = Double.MAX_VALUE;
      for (JsonElement e : array) {
         if (!e.isJsonObject()) {
            continue;
         }
         JsonObject o = e.getAsJsonObject();
         if (!o.has("syncedLyrics") || o.get("syncedLyrics").isJsonNull()) {
            continue;
         }
         double gap = durationMs > 0 && o.has("duration") && !o.get("duration").isJsonNull() ? Math.abs(o.get("duration").getAsDouble() - durationMs / 1000.0) : 0.0;
         if (gap < bestGap) {
            bestGap = gap;
            pick = o;
         }
      }
      // A match more than 15 seconds off is a different recording: its timing would be wrong.
      return pick == null || bestGap > 15.0 ? Collections.emptyList() : parse(pick);
   }

   private static List<Line> parse(JsonObject o) {
      if (!o.has("syncedLyrics") || o.get("syncedLyrics").isJsonNull()) {
         return Collections.emptyList();
      }
      List<Line> lines = new ArrayList<>();
      for (String raw : o.get("syncedLyrics").getAsString().split("\\r?\\n")) {
         Matcher m = LRC.matcher(raw.trim());
         if (!m.matches()) {
            continue;
         }
         String frac = m.group(3) == null ? "0" : m.group(3);
         long ms = Long.parseLong(m.group(1)) * 60_000L + Long.parseLong(m.group(2)) * 1000L + Math.round(Double.parseDouble("0." + frac) * 1000.0);
         lines.add(new Line(ms, m.group(4).trim()));
      }
      lines.sort((a, b) -> Long.compare(a.timeMs(), b.timeMs()));
      return Collections.unmodifiableList(lines);
   }

   private static JsonElement get(String url) throws Exception {
      HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(10))
         .header("User-Agent", "VexClient (https://vexclient.dev)").GET().build();
      HttpResponse<String> response = HTTP.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
      return response.statusCode() == 200 ? JsonParser.parseString(response.body()) : null;
   }

   private static String enc(String s) {
      return URLEncoder.encode(s, StandardCharsets.UTF_8);
   }

   /** Index of the line being sung at this point in the song, or -1 before the first. */
   public static int lineAt(List<Line> lines, long positionMs) {
      int lo = 0, hi = lines.size() - 1, found = -1;
      while (lo <= hi) {
         int mid = (lo + hi) >>> 1;
         if (lines.get(mid).timeMs() <= positionMs) {
            found = mid;
            lo = mid + 1;
         } else {
            hi = mid - 1;
         }
      }
      return found;
   }
}
