package cn.bingerz.flipble.utils;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class HexUtilTest {

    @Test
    public void encodesAndDecodesLowerAndUpperCaseHex() {
        byte[] raw = new byte[]{0x00, 0x0A, 0x7F, (byte) 0xFF};

        assertEquals("000a7fff", HexUtil.encodeHexStr(raw));
        assertEquals("000A7FFF", HexUtil.encodeHexStr(raw, false));
        assertEquals("00 0a 7f ff", HexUtil.formatHexString(raw, true));
        assertEquals("000a7fff", HexUtil.formatHexString(raw, false));
        assertArrayEquals(raw, HexUtil.decodeHex("000a7fff".toCharArray()));
        assertArrayEquals(raw, HexUtil.hexStringToBytes("000A7FFF"));
        assertEquals("7f", HexUtil.extractData(raw, 2));
    }

    @Test
    public void handlesNullAndEmptyInputsSafely() {
        assertNull(HexUtil.encodeHexStr(null));
        assertNull(HexUtil.formatHexString(null));
        assertNull(HexUtil.formatHexString(new byte[0]));
        assertNull(HexUtil.hexStringToBytes(null));
        assertNull(HexUtil.hexStringToBytes(""));
    }

    @Test(expected = RuntimeException.class)
    public void decodeHexRejectsOddLength() {
        HexUtil.decodeHex("abc".toCharArray());
    }

    @Test(expected = RuntimeException.class)
    public void decodeHexRejectsInvalidCharacter() {
        HexUtil.decodeHex("0g".toCharArray());
    }
}
