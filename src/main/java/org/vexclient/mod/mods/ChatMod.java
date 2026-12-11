package org.vexclient.mod.mods;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import org.vexclient.config.property.BoolProperty;
import org.vexclient.config.property.Property;
import org.vexclient.config.property.SelectProperty;
import org.vexclient.mod.Mod;
import org.vexclient.mod.ModSpec;

/** Chat tweaks: a time on each message, and a much longer history to scroll back through. */
public class ChatMod extends Mod {
   private static final DateTimeFormatter TIME_24 = DateTimeFormatter.ofPattern("HH:mm");
   private static final DateTimeFormatter TIME_12 = DateTimeFormatter.ofPattern("h:mm a");
   private static final BoolProperty enabled = Property.bool(false);
   private static final BoolProperty timestamps = Property.bool(true);
   private static final SelectProperty clock = Property.select(0, "24-hour", "12-hour");
   private static final BoolProperty longHistory = Property.bool(true);

   public ChatMod() {
      super((new ModSpec("Chat", "chat")).description("Timestamps on messages and a longer chat history").version("v0.1.0").tags("Utility"),
         enabled.named("Enabled"),
         timestamps.named("Timestamps").description("Show the time each message arrived"),
         clock.named("Clock").description("24-hour (14:05) or 12-hour (2:05 PM) times"),
         longHistory.named("Longer history").description("Keep 1000 messages instead of 100"));
   }

   /** The message as it's shown: with the time in front, if timestamps are on. */
   public static Component decorate(Component message) {
      if (!enabled.value || !timestamps.value || message == null) {
         return message;
      }
      String time = LocalTime.now().format(clock.value == 1 ? TIME_12 : TIME_24);
      return Component.literal("[" + time + "] ").withStyle(ChatFormatting.GRAY).append(message);
   }

   /** How many messages chat keeps (vanilla: 100). */
   public static int historyLimit(int vanilla) {
      return enabled.value && longHistory.value ? Math.max(vanilla, 1000) : vanilla;
   }

   public boolean isEnabled() {
      return enabled.value;
   }

   public void onEnabled(boolean e) {
      enabled.value = e;
   }
}
