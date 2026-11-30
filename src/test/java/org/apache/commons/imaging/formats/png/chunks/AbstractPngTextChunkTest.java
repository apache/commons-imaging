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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.zip.DeflaterOutputStream;

import org.apache.commons.imaging.common.AllocationRequestException;
import org.apache.commons.lang3.StringUtils;
import org.junit.jupiter.api.Test;

/**
 * Tests {@link AbstractPngTextChunk#inflateText(byte[], int, java.nio.charset.Charset, int)}.
 */
class AbstractPngTextChunkTest {

    private static final byte[] PREFIX = { 'k', 0, 0 };

    /**
     * Builds chunk data: a 3-byte prefix followed by the deflated text.
     */
    private static byte[] chunkData(final String text) throws IOException {
        final ByteArrayOutputStream data = new ByteArrayOutputStream();
        data.write(PREFIX);
        try (DeflaterOutputStream deflater = new DeflaterOutputStream(data)) {
            deflater.write(text.getBytes(StandardCharsets.ISO_8859_1));
        }
        return data.toByteArray();
    }

    @Test
    void testInflateTextAboveLimit() throws IOException {
        final byte[] data = chunkData(StringUtils.repeat('a', 1001));
        assertThrows(AllocationRequestException.class, () -> AbstractPngTextChunk.inflateText(data, PREFIX.length, StandardCharsets.ISO_8859_1, 1000));
    }

    @Test
    void testInflateTextAtLimit() throws IOException {
        final String text = StringUtils.repeat('a', 1000);
        assertEquals(text, AbstractPngTextChunk.inflateText(chunkData(text), PREFIX.length, StandardCharsets.ISO_8859_1, 1000));
    }

    /**
     * Tests that inflation stops at the limit, however large the text would become.
     */
    @Test
    void testInflateTextFarAboveLimit() throws IOException {
        final byte[] data = chunkData(StringUtils.repeat('a', 10_000_000));
        assertThrows(AllocationRequestException.class, () -> AbstractPngTextChunk.inflateText(data, PREFIX.length, StandardCharsets.ISO_8859_1, 1000));
    }

    @Test
    void testInflateTextUtf8() throws IOException {
        final String text = "Zażółć gęślą jaźń";
        final ByteArrayOutputStream data = new ByteArrayOutputStream();
        data.write(PREFIX);
        try (DeflaterOutputStream deflater = new DeflaterOutputStream(data)) {
            deflater.write(text.getBytes(StandardCharsets.UTF_8));
        }
        assertEquals(text, AbstractPngTextChunk.inflateText(data.toByteArray(), PREFIX.length, StandardCharsets.UTF_8));
    }
}
