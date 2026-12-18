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

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.awt.image.BufferedImage;
import java.awt.image.DataBuffer;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import javax.imageio.ImageIO;

import org.apache.commons.imaging.common.AllocationRequestException;
import org.apache.commons.imaging.common.Allocator;
import org.apache.commons.imaging.common.RgbBufferedImageFactory;
import org.apache.commons.imaging.formats.pcx.PcxImageParser;
import org.apache.commons.imaging.formats.png.PngImageParser;
import org.apache.commons.imaging.formats.png.PngImagingParameters;
import org.apache.commons.imaging.formats.psd.PsdImageParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.ThrowingSupplier;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Checks output raster sizes using valid images. Run this class separately with
 * {@code -Dorg.apache.commons.imaging.common.Allocator=255} to exercise rejection without allocating large images.
 */
class OutputAllocationTest {

    private static void checkRaster(final int elements, final int elementSize, final ThrowingSupplier<BufferedImage> decode) {
        if (elements * elementSize > Integer.getInteger(Allocator.class.getName(), Integer.MAX_VALUE)) {
            final AllocationRequestException exception = assertThrows(AllocationRequestException.class, decode::get);
            assertEquals(elements, exception.getRequest().intValueExact());
        } else {
            final DataBuffer buffer = assertDoesNotThrow(decode).getRaster().getDataBuffer();
            assertEquals(elements, buffer.getSize());
            assertEquals(elementSize * Byte.SIZE, DataBuffer.getDataTypeSize(buffer.getDataType()));
        }
    }

    @ParameterizedTest
    @CsvSource({ "2, 4", "3, 7", "4, 7" })
    void testPcx(final int planes, final int bytesPerRow) {
        // Uncompressed 13 x 65 image with two bytes per plane per row. The output rounds each packed row up to a whole byte.
        final ByteBuffer pcx = ByteBuffer.allocate(128 + 65 * planes * 2).order(ByteOrder.LITTLE_ENDIAN);
        pcx.put((byte) 10).put((byte) 5).put((byte) 0).put((byte) 1);
        pcx.putShort(8, (short) 12).putShort(10, (short) 64);
        pcx.put(65, (byte) planes).putShort(66, (short) 2).putShort(68, (short) 1);
        checkRaster(bytesPerRow * 65, Byte.BYTES, () -> new PcxImageParser().getBufferedImage(pcx.array(), null));
    }

    @ParameterizedTest
    @CsvSource({ "false, 1", "true, 4" })
    void testGrayscalePng(final boolean rgb, final int elementSize) throws IOException {
        final ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(16, 16, BufferedImage.TYPE_BYTE_GRAY), "png", output);
        final PngImagingParameters params = new PngImagingParameters();
        if (rgb) {
            params.setBufferedImageFactory(new RgbBufferedImageFactory());
        }
        checkRaster(256, elementSize, () -> new PngImageParser().getBufferedImage(output.toByteArray(), params));
    }

    @ParameterizedTest
    @ValueSource(strings = { "trns-gray.png", "trns-rgb.png" })
    void testTransparentPng(final String name) {
        final File file = new File(ImagingTestConstants.TEST_IMAGE_FOLDER, "png/5/" + name);
        checkRaster(256, Integer.BYTES, () -> new PngImageParser().getBufferedImage(file, null));
    }

    @Test
    void testPsd() {
        // Uncompressed 16 x 16 RGB image with three 8-bit channels and empty metadata sections.
        final ByteBuffer psd = ByteBuffer.allocate(40 + 16 * 16 * 3);
        psd.putInt(0x38425053).putShort((short) 1); // 8BPS, version 1.
        psd.position(12);
        psd.putShort((short) 3).putInt(16).putInt(16).putShort((short) 8).putShort((short) 3);
        checkRaster(256, Integer.BYTES, () -> new PsdImageParser().getBufferedImage(psd.array(), null));
    }
}
