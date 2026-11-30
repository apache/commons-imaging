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

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.util.zip.InflaterInputStream;

import org.apache.commons.imaging.common.AllocationRequestException;
import org.apache.commons.imaging.common.Allocator;
import org.apache.commons.imaging.formats.png.AbstractPngText;
import org.apache.commons.io.IOUtils;
import org.apache.commons.io.input.BoundedInputStream;

/**
 * Abstract class for PNG text chunks.
 */
public abstract class AbstractPngTextChunk extends PngChunk {

    /**
     * Inflates compressed text, up to the {@link Allocator} limit.
     *
     * @param bytes   the chunk data.
     * @param offset  the offset of the compressed text in the chunk data.
     * @param charset the charset of the text.
     * @return the inflated text.
     * @throws AllocationRequestException if the inflated text is larger than the {@link Allocator} limit.
     * @throws IOException                if the text cannot be inflated.
     */
    static String inflateText(final byte[] bytes, final int offset, final Charset charset) throws IOException {
        return inflateText(bytes, offset, charset, Allocator.getLimit());
    }

    /**
     * Inflates compressed text, up to the given limit.
     *
     * @param bytes   the chunk data.
     * @param offset  the offset of the compressed text in the chunk data.
     * @param charset the charset of the text.
     * @param limit   the maximum size of the inflated text, in bytes.
     * @return the inflated text.
     * @throws AllocationRequestException if the inflated text is larger than {@code limit}.
     * @throws IOException                if the text cannot be inflated.
     */
    static String inflateText(final byte[] bytes, final int offset, final Charset charset, final int limit) throws IOException {
        try (InputStream in = BoundedInputStream.builder()
                .setInputStream(new InflaterInputStream(new ByteArrayInputStream(bytes, offset, bytes.length - offset)))
                // Reading one byte past the limit means that the text is too large.
                .setMaxCount(limit + 1L)
                .setOnMaxCount((max, count) -> {
                    throw new AllocationRequestException(limit, count, null);
                })
                .get()) {
            return IOUtils.toString(in, charset);
        }
    }

    /**
     * Constructs a new PNG text chunk.
     *
     * @param length The length of the chunk data.
     * @param chunkType The chunk type.
     * @param crc The CRC value.
     * @param bytes The chunk data bytes.
     */
    public AbstractPngTextChunk(final int length, final int chunkType, final int crc, final byte[] bytes) {
        super(length, chunkType, crc, bytes);
    }

    /**
     * Gets the text contents of this chunk.
     *
     * @return The text contents.
     */
    public abstract AbstractPngText getContents();

    /**
     * Gets the keyword of this text chunk.
     *
     * @return The keyword.
     */
    public abstract String getKeyword();

    /**
     * Gets the text value of this text chunk.
     *
     * @return The text.
     */
    public abstract String getText();

}
