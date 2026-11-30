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
package org.apache.commons.imaging.formats.tiff;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import org.apache.commons.imaging.FormatCompliance;
import org.apache.commons.imaging.ImagingException;
import org.apache.commons.imaging.bytesource.ByteSource;
import org.junit.jupiter.api.Test;

/**
 * Tests {@link TiffReader} on crafted directory structures.
 */
class TiffReaderTest {

    private static final int HEADER_SIZE = 8;

    /** An empty directory: entry count and next directory offset. */
    private static final int EMPTY_DIRECTORY_SIZE = 6;

    /** A directory with one entry: entry count, one 12-byte entry and next directory offset. */
    private static final int EXIF_DIRECTORY_SIZE = 18;

    /**
     * Builds a little-endian TIFF whose empty directories follow each other at the given offsets, in order.
     */
    private static byte[] directoryChain(final int count, final int lastNextOffset) {
        final ByteBuffer tiff = header(HEADER_SIZE + count * EMPTY_DIRECTORY_SIZE);
        for (int i = 0; i < count; i++) {
            tiff.putShort((short) 0);
            tiff.putInt(i < count - 1 ? HEADER_SIZE + (i + 1) * EMPTY_DIRECTORY_SIZE : lastNextOffset);
        }
        return tiff.array();
    }

    private static ByteBuffer header(final int size) {
        final ByteBuffer tiff = ByteBuffer.allocate(size).order(ByteOrder.LITTLE_ENDIAN);
        tiff.put((byte) 'I').put((byte) 'I').putShort((short) 42).putInt(HEADER_SIZE);
        return tiff;
    }

    /**
     * Builds a little-endian TIFF whose first directory contains an EXIF offset to a directory that contains an EXIF offset, and so on.
     */
    private static byte[] nestedExifDirectories(final int depth) {
        final ByteBuffer tiff = header(HEADER_SIZE + depth * EXIF_DIRECTORY_SIZE + EMPTY_DIRECTORY_SIZE);
        for (int i = 0; i < depth; i++) {
            tiff.putShort((short) 1);
            tiff.putShort((short) 0x8769).putShort((short) 4).putInt(1).putInt(HEADER_SIZE + (i + 1) * EXIF_DIRECTORY_SIZE);
            tiff.putInt(0);
        }
        tiff.putShort((short) 0).putInt(0);
        return tiff.array();
    }

    private static TiffContents readDirectories(final byte[] tiff, final boolean strict) throws Exception {
        return new TiffReader(strict).readDirectories(ByteSource.array(tiff), false, FormatCompliance.getDefault());
    }

    @Test
    void testDirectoryChainLoop() throws Exception {
        // The last directory points back to the first one.
        assertEquals(3, readDirectories(directoryChain(3, HEADER_SIZE), false).directories.size());
    }

    @Test
    void testLongDirectoryChain() throws Exception {
        assertEquals(20_000, readDirectories(directoryChain(20_000, 0), false).directories.size());
    }

    @Test
    void testNestedExifDirectoriesAtLimit() throws Exception {
        // The root directory and 8 nested EXIF directories.
        assertEquals(9, readDirectories(nestedExifDirectories(8), true).directories.size());
    }

    @Test
    void testNestedExifDirectoriesBeyondLimit() throws Exception {
        // Sub-directories beyond the limit are skipped and their offset field removed.
        final TiffContents contents = readDirectories(nestedExifDirectories(20_000), false);
        assertEquals(9, contents.directories.size());
        assertTrue(contents.directories.get(8).getDirectoryEntries().isEmpty());
    }

    @Test
    void testNestedExifDirectoriesBeyondLimitStrict() {
        assertThrows(ImagingException.class, () -> readDirectories(nestedExifDirectories(9), true));
    }
}
