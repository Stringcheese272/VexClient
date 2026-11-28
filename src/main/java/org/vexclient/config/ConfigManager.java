package org.vexclient.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.LinkedHashMap;
import java.util.Map;
import org.vexclient.config.property.NamespaceProperty;
import org.vexclient.config.property.Property;

public class ConfigManager {
   private static final ObjectMapper MAPPER = new ObjectMapper();
   private static File configFile;
   private static final Map<String, Property> ROOT = new LinkedHashMap();
   private static JsonNode cachedJson = null;
   private final Map<String, Property> currentMap;
   private final String[] path;

   public ConfigManager(File configFile, String namespace) {
      ConfigManager.configFile = configFile;
      this.currentMap = new LinkedHashMap();
      this.path = new String[]{namespace};
      ROOT.put(namespace, Property.namespace(this.currentMap));
   }

   public ConfigManager(String namespace) {
      this.currentMap = new LinkedHashMap();
      this.path = new String[]{namespace};
      ROOT.put(namespace, Property.namespace(this.currentMap));
   }

   public ConfigManager(ConfigManager parent, String namespace) {
      this.currentMap = new LinkedHashMap();
      this.path = new String[parent.path.length + 1];
      System.arraycopy(parent.path, 0, this.path, 0, parent.path.length);
      this.path[this.path.length - 1] = namespace;
      parent.property(namespace, Property.namespace(this.currentMap));
   }

   public Property property(String name, Property value) {
      this.currentMap.put(name, value);
      this.loadSingleProperty(name, value);
      return value;
   }

   public Property property(String name, Property value, String description) {
      value.description = description;
      return this.property(name, value);
   }

   public ConfigManager sub(String name) {
      return new ConfigManager(this, name);
   }

   public void load() {
      JsonNode json = this.loadAndCache();
      if (json != null && json.isObject()) {
         loadRecursive((ObjectNode)json, ROOT);
      }
   }

   public static void save() {
      ObjectNode rootJson = MAPPER.createObjectNode();
      saveRecursive(rootJson, ROOT);

      try {
         MAPPER.writerWithDefaultPrettyPrinter().writeValue(configFile, rootJson);
      } catch (IOException e) {
         e.printStackTrace();
      }

   }

   private static void saveRecursive(ObjectNode json, Map<String, Property> map) {
      map.forEach((name, prop) -> {
         if (prop instanceof NamespaceProperty n) {
            ObjectNode child = json.objectNode();
            saveRecursive(child, n.value);
            json.set(name, child);
         } else {
            json.set(name, prop.toJson());
         }

      });
   }

   /** All current settings as one JSON object, the same shape as vex.json. */
   public static ObjectNode snapshot() {
      ObjectNode rootJson = MAPPER.createObjectNode();
      saveRecursive(rootJson, ROOT);
      return rootJson;
   }

   /**
    * Applies settings from a profile, then saves. Key bindings are left alone so loading someone
    * else's profile never changes your keys. Unknown or malformed entries are skipped.
    */
   public static void apply(JsonNode json) {
      if (json != null && json.isObject()) {
         applyRecursive(json, ROOT);
      }
      org.vexclient.mod.ModManager.updateEnabledModules();
      save();
   }

   private static void applyRecursive(JsonNode json, Map<String, Property> map) {
      map.forEach((name, prop) -> {
         JsonNode element = json.get(name);
         if (element == null || prop instanceof org.vexclient.config.property.KeybindingProperty) {
            return;
         }
         if (prop instanceof NamespaceProperty n) {
            if (element.isObject()) {
               applyRecursive(element, n.value);
            }
         } else {
            try {
               prop.loadFromJson(element);
            } catch (RuntimeException ignored) {
               // A value of the wrong type: keep the current one.
            }
         }
      });
   }

   /** Where settings are backed up before a profile is applied. */
   private static File backupFile() {
      return new File(configFile.getParentFile(), "vex-before-profile.json");
   }

   /** Saves the current settings so {@link #undoProfile} can bring them back. */
   public static void backupBeforeProfile() {
      try {
         MAPPER.writerWithDefaultPrettyPrinter().writeValue(backupFile(), snapshot());
      } catch (IOException e) {
         e.printStackTrace();
      }
   }

   public static boolean hasProfileBackup() {
      return configFile != null && backupFile().exists();
   }

   /** Restores the settings from before the last profile was applied. */
   public static boolean undoProfile() {
      try {
         File backup = backupFile();
         if (!backup.exists()) {
            return false;
         }
         apply(MAPPER.readTree(backup));
         Files.delete(backup.toPath());
         return true;
      } catch (IOException e) {
         e.printStackTrace();
         return false;
      }
   }

   private static void loadRecursive(ObjectNode json, Map<String, Property> map) {
      map.forEach((name, prop) -> {
         JsonNode element = json.get(name);
         if (element != null) {
            if (prop instanceof NamespaceProperty) {
               NamespaceProperty n = (NamespaceProperty)prop;
               loadRecursive((ObjectNode)element, n.value);
            } else {
               prop.loadFromJson(element);
            }

         }
      });
   }

   private void loadSingleProperty(String name, Property prop) {
      JsonNode element = this.getSaved(name);
      if (element != null) {
         prop.loadFromJson(element);
      }

   }

   private JsonNode getSaved(String name) {
      JsonNode source = cachedJson != null ? cachedJson : this.loadAndCache();
      if (source != null && source.isObject()) {
         JsonNode currentScope = source;

         for(String segment : this.path) {
            JsonNode next = currentScope.get(segment);
            if (next == null || !next.isObject()) {
               return null;
            }

            currentScope = next;
         }

         return currentScope.get(name);
      } else {
         return null;
      }
   }

   private JsonNode loadAndCache() {
      try {
         if (!configFile.exists()) {
            Files.writeString(configFile.toPath(), "{}");
            cachedJson = MAPPER.createObjectNode();
            return cachedJson;
         } else {
            cachedJson = MAPPER.readTree(configFile);
            return cachedJson;
         }
      } catch (IOException e) {
         e.printStackTrace();
         return null;
      }
   }

   public Map<String, Property> getProperties() {
      return this.currentMap;
   }
}
