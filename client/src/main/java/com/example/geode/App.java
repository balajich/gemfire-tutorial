package com.example.geode;

import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import org.apache.geode.cache.Region;
import org.apache.geode.cache.client.ClientCache;
import org.apache.geode.cache.client.ClientCacheFactory;
import org.apache.geode.cache.client.ClientRegionShortcut;
import org.apache.geode.cache.query.SelectResults;
import org.apache.geode.cache.query.Struct;

/**
 * Connects to a Geode cluster through the locator and reads the Customers region.
 */
public class App {

  public static void main(String[] args) throws Exception {
    // 1. Connect. The client asks the locator where the servers are.
    try (ClientCache cache = new ClientCacheFactory()
        .addPoolLocator("localhost", 10334)
        .set("log-level", "warn")
        .create()) {

      // 2. Get a client view of the server-side region.
      //    PROXY = keep nothing locally; every call goes to the server.
      Region<String, String> customers = cache
          .<String, String>createClientRegionFactory(ClientRegionShortcut.PROXY)
          .create("Customers");

      // 3. Read a single entry by key.
      System.out.println("\n== get(\"C001\") ==");
      System.out.println("C001 -> " + customers.get("C001"));

      // 4. Read every entry. With PROXY, keySet() would be empty: ask the server instead.
      System.out.println("\n== all entries ==");
      Set<String> keys = customers.keySetOnServer();
      Map<String, String> all = new TreeMap<>(customers.getAll(keys));
      all.forEach((k, v) -> System.out.println(k + " -> " + v));

      // 5. Query with OQL (Geode's SQL-like query language).
      String oql = "SELECT e.key, e.value FROM /Customers.entrySet e WHERE e.value LIKE '%London%'";
      System.out.println("\n== OQL: " + oql + " ==");
      SelectResults<Struct> results =
          (SelectResults<Struct>) cache.getQueryService().newQuery(oql).execute();
      for (Struct row : results) {
        System.out.println(row.get("key") + " -> " + row.get("value"));
      }
    }
  }
}
