/*
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *
 *       https://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 *  under the License.
 */
package org.apache.commons.imaging.formats.xbm;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.apache.commons.imaging.ImageInfo;
import org.apache.commons.imaging.Imaging;
import org.apache.commons.imaging.ImagingException;
import org.apache.commons.imaging.bytesource.ByteSource;
import org.apache.commons.imaging.common.ImageMetadata;
import org.apache.commons.imaging.internal.Debug;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class XbmReadTest extends AbstractXbmTest {

    /**
     * Malformed XBM input must be reported with {@link ImagingException}, not with an unchecked exception such as
     * {@link NumberFormatException}, {@link IllegalArgumentException} or {@link NegativeArraySizeException}.
     */
    @ParameterizedTest
    @ValueSource(strings = {
            // Width literal overflows int: NumberFormatException
            "#define x_width 0xffffffff\n#define x_height 1\nstatic unsigned char x_bits[] = {0x00};\n",
            // Width literal is not a number: NumberFormatException
            "#define x_width zz\n#define x_height 1\nstatic unsigned char x_bits[] = {0x00};\n",
            // Negative width: IllegalArgumentException from Raster
            "#define x_width -8\n#define x_height 1\nstatic unsigned char x_bits[] = {0x00};\n",
            // Negative height: NegativeArraySizeException
            "#define x_width 8\n#define x_height -4\nstatic unsigned char x_bits[] = {0x00};\n" })
    void testMalformedThrowsImagingException(final String xbm) {
        final ByteSource byteSource = ByteSource.array(xbm.getBytes(StandardCharsets.US_ASCII));
        assertThrows(ImagingException.class, () -> new XbmImageParser().getBufferedImage(byteSource, null));
    }

    @Test
    void test() throws Exception {
        Debug.debug("start");

        final List<File> images = getXbmImages();
        for (final File imageFile : images) {

            Debug.debug("imageFile", imageFile);

            final ImageMetadata metadata = Imaging.getMetadata(imageFile);
            assertFalse(metadata instanceof File); // Dummy check to avoid unused warning (it may be null)

            final ImageInfo imageInfo = Imaging.getImageInfo(imageFile);
            assertNotNull(imageInfo);

            final BufferedImage image = Imaging.getBufferedImage(imageFile);
            assertNotNull(image);
        }
    }

}
