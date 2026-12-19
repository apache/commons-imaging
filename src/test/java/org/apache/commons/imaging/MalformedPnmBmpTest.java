/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.apache.commons.imaging;

import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/**
 * Malformed PNM and BMP data must be reported as {@link ImagingException}, not as unchecked exceptions.
 */
public class MalformedPnmBmpTest {

    private static byte[] hex(final String s) {
        final byte[] b = new byte[s.length() / 2];
        for (int i = 0; i < b.length; i++) {
            b[i] = (byte) Integer.parseInt(s.substring(2 * i, 2 * i + 2), 16);
        }
        return b;
    }

    private static void assertImagingException(final byte[] data) {
        assertThrows(ImagingException.class, () -> Imaging.getBufferedImage(data));
    }

    @Test
    public void testPnmZeroWidth() {
        assertImagingException("P5 0 4 255\n\0\0\0\0".getBytes(java.nio.charset.StandardCharsets.ISO_8859_1));
    }

    @Test
    public void testPnmNegativeHeight() {
        assertImagingException("P6 5 -4 255\n\0\0\0\0".getBytes(java.nio.charset.StandardCharsets.ISO_8859_1));
    }

    @Test
    public void testPnmInvalidMaxValue() {
        assertImagingException("P6 5 4 25x\n\0\0\0\0".getBytes(java.nio.charset.StandardCharsets.ISO_8859_1));
    }

    @Test
    public void testPamInvalidDepth() {
        assertImagingException("P7\nWIDTH 2\nHEIGHT 2\nDEPTH x\nMAXVAL 255\nTUPLTYPE RGB\nENDHDR\n".getBytes(java.nio.charset.StandardCharsets.ISO_8859_1));
    }

    @Test
    public void testBmpColorTableIndexOutOfRange() {
        assertImagingException(hex("424da600000000000000860000002800000005000000040000000100080000000000200000000000000000000000140000000000000000000000003c00000078000000b40000000032000a3c3200147832001eb43200000c10000000006400143c6400287864003cb46400000096001e3c96003c7896005ab496000000c800283cc8005078c80078b4c80003070b0f1300000002060a0e120000000105090d110000000004080c10000000"));
    }

    @Test
    public void testBmpNegativeImageDataSize() {
        assertImagingException(hex("424da60000000000000086000000280000000500000004002200000100080000000000200000000000000000000000140000000000000000000000003c00000078000000b40000000032000a3c3200147832001eb4320000006400143c6400287864003cb46400000096001e39393939393939393939393939393939393939393c96003c7896005ab496000000c800283cc8005078c80078b4c80003070b0f1300000002060a0e120000000105090d110000000004080c100000"));
    }
}
