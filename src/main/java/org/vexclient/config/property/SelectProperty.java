package org.vexclient.config.property;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;

public class SelectProperty extends Property {
   public int value;
   public final int defaultValue;
   public final String[] availableValues;

   public SelectProperty(int defaultValue, String... availableValues) {
      this.value = defaultValue;
      this.defaultValue = defaultValue;
      this.availableValues = availableValues;
   }

   public void reset() {
      this.value = this.defaultValue;
      this.isReset = true;
   }

   public JsonNode toJson() {
      return JsonNodeFactory.instance.numberNode(this.value);
   }

   public void loadFromJson(JsonNode element) {
      if (element.isInt()) {
         this.setSelection(element.intValue());
      }

   }

   public void next() {
      int i = Integer.valueOf(this.value);
      this.value = i < this.availableValues.length - 1 ? i + 1 : 0;
   }

   public void prev() {
      int i = Integer.valueOf(this.value);
      this.value = i > 0 ? i - 1 : this.availableValues.length - 1;
   }

   public void setSelection(int selection) {
      if (selection >= 0 && selection < this.availableValues.length) {
         this.value = selection;
      }

   }

   public String getSelection() {
      return this.availableValues[Integer.valueOf(this.value)];
   }
}
