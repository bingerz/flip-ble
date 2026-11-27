package cn.bingerz.flipble.utils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class BleLruHashMapTest {

    @Test
    public void storesEntriesAndFormatsToString() {
        BleLruHashMap<String, Integer> map = new BleLruHashMap<>(4);
        map.put("AA:BB", 1);
        map.put("CC:DD", 2);

        assertEquals(2, map.size());
        assertEquals(Integer.valueOf(1), map.get("AA:BB"));
        String text = map.toString();
        assertTrue(text.contains("AA:BB:1"));
        assertTrue(text.contains("CC:DD:2"));
    }
}
