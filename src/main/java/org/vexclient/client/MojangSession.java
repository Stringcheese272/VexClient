package org.vexclient.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;
import java.util.UUID;

public final class MojangSession {
   private static final URI JOIN_URI = URI.create("https://sessionserver.mojang.com/session/minecraft/join");
   private static final ObjectMapper MAPPER = new ObjectMapper();

   private MojangSession() {
   }

   public static JoinResult join(HttpClient http, String accessToken, UUID profile, String serverId) {
      ObjectNode body = MAPPER.createObjectNode().put("accessToken", accessToken).put("selectedProfile", profile.toString().replace("-", "")).put("serverId", serverId);
      HttpRequest request = HttpRequest.newBuilder(JOIN_URI).timeout(Duration.ofSeconds(10L)).header("Content-Type", "application/json").POST(BodyPublishers.ofString(body.toString())).build();

      try {
         int status = http.send(request, BodyHandlers.discarding()).statusCode();
         if (status != 204 && status != 200) {
            return status != 401 && status != 403 ? MojangSession.JoinResult.FAILED : MojangSession.JoinResult.REJECTED;
         } else {
            return MojangSession.JoinResult.JOINED;
         }
      } catch (InterruptedException var7) {
         Thread.currentThread().interrupt();
         return MojangSession.JoinResult.FAILED;
      } catch (Exception var8) {
         return MojangSession.JoinResult.FAILED;
      }
   }

   public static enum JoinResult {
      JOINED,
      REJECTED,
      FAILED;

      // $FF: synthetic method
      private static JoinResult[] $values() {
         return new JoinResult[]{JOINED, REJECTED, FAILED};
      }
   }
}
