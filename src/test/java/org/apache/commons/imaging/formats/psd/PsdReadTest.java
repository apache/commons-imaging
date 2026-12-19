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
package org.apache.commons.imaging.formats.psd;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.List;

import org.apache.commons.imaging.ImageInfo;
import org.apache.commons.imaging.Imaging;
import org.apache.commons.imaging.common.ImageMetadata;
import org.apache.commons.imaging.internal.Debug;
import org.junit.jupiter.api.Test;

class PsdReadTest extends AbstractPsdTest {

    @Test
    void test() throws Exception {
        Debug.debug("start");

        final List<File> images = getPsdImages();
        for (final File imageFile : images) {

            Debug.debug("imageFile", imageFile);

            final ImageMetadata metadata = Imaging.getMetadata(imageFile);
            assertFalse(metadata instanceof File); // Dummy check to avoid unused warning (it may be null)

            final ImageInfo imageInfo = Imaging.getImageInfo(imageFile);
            assertNotNull(imageInfo);

            Imaging.getIccProfile(imageFile);

            final BufferedImage image = Imaging.getBufferedImage(imageFile);
            assertNotNull(image);
        }
    }

    /**
     * Tests that uncompressed image data shorter than the header declares is rejected.
     */
    @Test
    void testTruncatedUncompressedImageData() {
        final ByteBuffer psd = ByteBuffer.allocate(41);
        // Header: signature, version, reserved, channels, rows, columns, depth, mode (RGB)
        psd.put(new byte[] { '8', 'B', 'P', 'S' }).putShort((short) 1).put(new byte[6]);
        psd.putShort((short) 3).putInt(1000).putInt(1000).putShort((short) 8).putShort((short) 3);
        // Empty color mode data, image resources, and layer and mask sections
        psd.putInt(0).putInt(0).putInt(0);
        // Image data: raw compression, then a single byte instead of 3 * 1000 * 1000
        psd.putShort((short) 0).put((byte) 0);
        assertThrows(IOException.class, () -> Imaging.getBufferedImage(psd.array()));
    }

}
