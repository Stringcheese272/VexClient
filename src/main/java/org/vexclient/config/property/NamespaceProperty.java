package org.vexclient.config.property;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.Map;

public class NamespaceProperty extends Property {
   public final Map<String, Property> value;

   public NamespaceProperty(Map<String, Property> value) {
      this.value = value;
   }

   public void reset() {
      this.value.values().forEach(Property::reset);
   }

   public JsonNode toJson() {
      ObjectNode nested = JsonNodeFactory.instance.objectNode();
      this.value.forEach((k, v) -> nested.set(k, v.toJson()));
      return nested;
   }

   public void loadFromJson(JsonNode element) {
      if (element.isObject()) {
         ObjectNode obj = (ObjectNode)element;
         this.value.forEach((k, v) -> {
            JsonNode e = obj.get(k);
            if (e != null) {
               v.loadFromJson(e);
            }
         });
      }

   }

   public Map<String, Property> getNamespaceMap() {
      return this.value;
   }
}
