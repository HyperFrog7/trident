package net.minecraft.util;

import java.util.HashMap;
import java.util.Map;

public class ClassTreeIdRegistry {
   public static final int NO_ID_VALUE = -1;
   private final Map<String, Integer> classToLastIdCache = new HashMap<>();

   public int getLastIdFor(final Class<?> clazz) {
      Class<?> superclass = clazz;
      while (superclass != null && superclass != Object.class) {
         Integer id = this.classToLastIdCache.get(superclass.getName());
         if (id != null) {
            return id;
         }
         superclass = superclass.getSuperclass();
      }

      return NO_ID_VALUE;
   }

   public int getCount(final Class<?> clazz) {
      return this.getLastIdFor(clazz) + 1;
   }

   public int define(final Class<?> clazz) {
      int id = this.getLastIdFor(clazz);
      int nextId = id == NO_ID_VALUE ? 0 : id + 1;
      this.classToLastIdCache.put(clazz.getName(), nextId);
      return nextId;
   }
}
