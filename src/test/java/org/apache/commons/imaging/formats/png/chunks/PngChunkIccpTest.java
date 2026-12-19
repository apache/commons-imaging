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
package org.apache.commons.imaging.formats.png.chunks;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.awt.color.ColorSpace;
import java.awt.color.ICC_Profile;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.zip.DeflaterOutputStream;

import org.apache.commons.imaging.ImagingConstants;
import org.apache.commons.imaging.ImagingException;
import org.apache.commons.imaging.common.AllocationRequestException;
import org.junit.jupiter.api.Test;

/**
 * Tests for {@link PngChunkIccp}.
 */
class PngChunkIccpTest {

    private static final int chunkType = 1766015824;

    /**
     * Builds the data of an iCCP chunk: a profile name, a null separator, the compression method and the deflated profile.
     */
    private static byte[] chunkData(final byte[] profile) throws IOException {
        final ByteArrayOutputStream data = new ByteArrayOutputStream();
        data.write("my-profile-01".getBytes(StandardCharsets.ISO_8859_1));
        data.write(0); // null separator
        data.write(0); // 0=deflate compression method
        try (DeflaterOutputStream deflater = new DeflaterOutputStream(data)) {
            deflater.write(profile);
        }
        return data.toByteArray();
    }

    /**
     * Builds dummy profile data of the given length, whose first 4 bytes declare the given size.
     */
    private static byte[] profile(final int declaredSize, final int length) {
        final byte[] profile = new byte[length];
        for (int i = 4; i < length; i++) {
            profile[i] = (byte) i;
        }
        ByteBuffer.wrap(profile).putInt(declaredSize);
        return profile;
    }

    @Test
    void testErrorOnNoProfileName() {
        final byte[] data = ImagingConstants.EMPTY_BYTE_ARRAY;
        assertThrows(ImagingException.class, () -> new PngChunkIccp(0, chunkType, 0, data));
    }

    @Test
    void testParsingIccpChunk() throws ImagingException, IOException {
        final byte[] profile = profile(200, 200);
        final byte[] data = chunkData(profile);
        final PngChunkIccp chunk = new PngChunkIccp(data.length, chunkType, 0, data);
        assertArrayEquals(profile, chunk.getUncompressedProfile());
    }

    /**
     * Tests that only the declared profile size is inflated, even if the compressed data continues.
     */
    @Test
    void testProfileLongerThanDeclared() throws ImagingException, IOException {
        final byte[] profile = profile(200, 10_000_000);
        final byte[] data = chunkData(profile);
        final PngChunkIccp chunk = new PngChunkIccp(data.length, chunkType, 0, data);
        assertArrayEquals(Arrays.copyOf(profile, 200), chunk.getUncompressedProfile());
    }

    @Test
    void testProfileShorterThanDeclared() throws IOException {
        final byte[] data = chunkData(profile(1_000_000, 200));
        assertThrows(ImagingException.class, () -> new PngChunkIccp(data.length, chunkType, 0, data));
    }

    @Test
    void testProfileShorterThanHeader() throws IOException {
        final byte[] data = chunkData(profile(100, 100));
        assertThrows(ImagingException.class, () -> new PngChunkIccp(data.length, chunkType, 0, data));
    }

    @Test
    void testProfileSizeExceedsAllocationLimit() throws IOException {
        final byte[] data = chunkData(profile(Integer.MAX_VALUE, 200));
        assertThrows(AllocationRequestException.class, () -> new PngChunkIccp(data.length, chunkType, 0, data));
    }

    @Test
    void testProfileSizeSmallerThanHeader() throws IOException {
        final byte[] data = chunkData(profile(100, 200));
        assertThrows(ImagingException.class, () -> new PngChunkIccp(data.length, chunkType, 0, data));
    }

    @Test
    void testRealProfile() throws ImagingException, IOException {
        final byte[] profile = ICC_Profile.getInstance(ColorSpace.CS_sRGB).getData();
        final byte[] data = chunkData(profile);
        final PngChunkIccp chunk = new PngChunkIccp(data.length, chunkType, 0, data);
        assertArrayEquals(profile, chunk.getUncompressedProfile());
        assertEquals(ColorSpace.TYPE_RGB, ICC_Profile.getInstance(chunk.getUncompressedProfile()).getColorSpaceType());
    }
}
