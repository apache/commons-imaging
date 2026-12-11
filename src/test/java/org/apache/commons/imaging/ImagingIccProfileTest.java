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

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.awt.color.ColorSpace;
import java.awt.color.ICC_Profile;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.CRC32;
import java.util.zip.DeflaterOutputStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Tests {@link Imaging#getIccProfile(byte[])} error handling for ICC profiles rejected by the JDK.
 */
public class ImagingIccProfileTest {

    private static byte[] createInvalidJdkIccProfile() {
        // 128-byte ICC header + 4-byte tag count (0): accepted by IccProfileParser (non-sRGB),
        // but rejected by ICC_Profile.getInstance(byte[]) with IllegalArgumentException.
        final byte[] icc = new byte[132];
        // Profile size = 132 (big-endian)
        icc[3] = (byte) 132;
        // Profile file signature 'acsp' at offset 36
        icc[36] = 'a';
        icc[37] = 'c';
        icc[38] = 's';
        icc[39] = 'p';
        return icc;
    }

    private static byte[] createPngWithIccProfile(final byte[] iccProfile) throws IOException {
        final BufferedImage image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);
        final byte[] basePng = Imaging.writeImageToBytes(image, ImageFormats.PNG);

        // Build iCCP chunk payload: profile name + NUL + compression method (0) + zlib-compressed profile
        final ByteArrayOutputStream iccpPayload = new ByteArrayOutputStream();
        iccpPayload.write("bad".getBytes(StandardCharsets.ISO_8859_1));
        iccpPayload.write(0);
        iccpPayload.write(0);
        try (DeflaterOutputStream deflater = new DeflaterOutputStream(iccpPayload)) {
            deflater.write(iccProfile);
        }
        final byte[] payloadBytes = iccpPayload.toByteArray();

        // PNG signature (8 bytes) + IHDR chunk (4 len + 4 type + 13 data + 4 crc = 25 bytes) = 33 bytes
        final int insertPos = 33;
        final ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(basePng, 0, insertPos);
        writeChunk(out, "iCCP", payloadBytes);
        out.write(basePng, insertPos, basePng.length - insertPos);
        return out.toByteArray();
    }

    private static void writeChunk(final ByteArrayOutputStream out, final String type, final byte[] data) throws IOException {
        final byte[] typeBytes = type.getBytes(StandardCharsets.ISO_8859_1);
        final DataOutputStream dos = new DataOutputStream(out);
        dos.writeInt(data.length);
        dos.write(typeBytes);
        dos.write(data);
        final CRC32 crc = new CRC32();
        crc.update(typeBytes);
        crc.update(data);
        dos.writeInt((int) crc.getValue());
    }

    @Test
    void testGetIccProfileReturnsValidNonSrgbProfile() throws IOException {
        final byte[] validProfile = ICC_Profile.getInstance(ColorSpace.CS_LINEAR_RGB).getData();
        final byte[] pngBytes = createPngWithIccProfile(validProfile);

        final ICC_Profile profile = Imaging.getIccProfile(pngBytes);
        assertNotNull(profile);
    }

    @Test
    void testGetIccProfileWrapsJdkIllegalArgumentException(@TempDir final Path tempDir) throws IOException {
        final byte[] pngBytes = createPngWithIccProfile(createInvalidJdkIccProfile());
        final Path pngFile = tempDir.resolve("invalid-icc.png");
        Files.write(pngFile, pngBytes);

        final ImagingException exFromBytes = assertThrows(ImagingException.class, () -> Imaging.getIccProfile(pngBytes));
        assertInstanceOf(IllegalArgumentException.class, exFromBytes.getCause());

        final ImagingException exFromFile = assertThrows(ImagingException.class, () -> Imaging.getIccProfile(pngFile.toFile()));
        assertInstanceOf(IllegalArgumentException.class, exFromFile.getCause());

        final ImagingException exFromStream = assertThrows(ImagingException.class,
                () -> Imaging.getIccProfile(new ByteArrayInputStream(pngBytes), "invalid-icc.png"));
        assertInstanceOf(IllegalArgumentException.class, exFromStream.getCause());
    }
}
