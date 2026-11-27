package cn.bingerz.flipble.scanner;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Collections;

public class ScanRuleConfigTest {

    @Test
    public void builderAppliesDefaultsAndCustomValues() {
        ScanRuleConfig defaults = new ScanRuleConfig.Builder().build();
        assertEquals(ScanRuleConfig.SCAN_MODE_HIGH_POWER, defaults.getScanMode());
        assertEquals(0L, defaults.getScanDuration());
        assertEquals(0L, defaults.getScanInterval());
        assertFalse(defaults.getAllowDuplicates());
        assertTrue(defaults.getScanFilterConfigs().isEmpty());

        ScanRuleConfig custom = new ScanRuleConfig.Builder()
                .setScanMode(ScanRuleConfig.SCAN_MODE_BALANCED)
                .setScanDuration(25_000L)
                .setScanInterval(300L)
                .setAllowDuplicates(true)
                .setScanFilterConfigs(Collections.emptyList())
                .build();
        assertEquals(ScanRuleConfig.SCAN_MODE_BALANCED, custom.getScanMode());
        assertEquals(25_000L, custom.getScanDuration());
        assertEquals(300L, custom.getScanInterval());
        assertTrue(custom.getAllowDuplicates());
    }
}
