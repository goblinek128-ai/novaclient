package dev.bkclient.systems.modules.modules.bkmods.automarket;

import dev.bkclient.utility.inventory.ItemStackExtractor;
import java.text.Normalizer;
import java.text.Normalizer.Form;
import java.util.Locale;
import java.util.regex.Pattern;

public final class MarketSearch {
   private static final Pattern BK_RE_0 = Pattern.compile("&(?=[0-9A-FK-ORXa-fk-orx])");
   private static final Pattern BK_RE_1 = Pattern.compile("\\p{M}");
   private static final Pattern BK_RE_2 = Pattern.compile("\\s+");

   private MarketSearch() {
   }

   public static String normalize(String text) {
      if (text == null) {
         return "";
      } else {
         String readable = ItemStackExtractor.toReadablePlain(BK_RE_0.matcher(text).replaceAll("§"));
         return BK_RE_2.matcher(BK_RE_1.matcher(Normalizer.normalize(readable, Form.NFD)).replaceAll("").replace('ł', 'l').replace('Ł', 'L').replace(' ', ' '))
            .replaceAll(" ")
            .trim()
            .toLowerCase(Locale.ROOT);
      }
   }

   public static boolean matches(String name, String material, String query) {
      String normalizedQuery = normalize(query);
      return normalizedQuery.isEmpty() || normalize(name).contains(normalizedQuery) || normalize(material).contains(normalizedQuery);
   }
}
