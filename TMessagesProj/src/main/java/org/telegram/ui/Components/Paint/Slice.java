package org.telegram.ui.Components.Paint;

import android.graphics.RectF;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.DispatchQueue;
import org.telegram.messenger.FileLog;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.ByteBuffer;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

public class Slice {
    private final RectF bounds;
    private final int texture;
    private File file;

    public Slice(final ByteBuffer data, int tex, RectF rect, DispatchQueue queue) {
        bounds = rect;
        texture = tex;

        try {
            File outputDir = ApplicationLoader.applicationContext.getCacheDir();
            file = File.createTempFile("paint", ".bin", outputDir);
        } catch (Exception e) {
            FileLog.e(e);
        }

        if (file == null)
            return;

        storeData(data);
    }

    public void cleanResources() {
        if (file != null) {
            file.delete();
            file = null;
        }
    }

    private void storeData(ByteBuffer data) {
        final Deflater deflater = new Deflater(Deflater.BEST_SPEED, true);
        try (FileOutputStream fos = new FileOutputStream(file)) {
            final byte[] input = data.array();
            deflater.setInput(input, data.arrayOffset(), data.remaining());
            deflater.finish();

            byte[] buf = new byte[4096];
            while (!deflater.finished()) {
                int byteCount = deflater.deflate(buf);
                if (byteCount > 0) {
                    fos.write(buf, 0, byteCount);
                }
            }
        } catch (Exception e) {
            FileLog.e(e);
        } finally {
            deflater.end();
        }
    }

    public ByteBuffer getData() {
        Inflater inflater = new Inflater(true);
        try (FileInputStream fin = new FileInputStream(file);
             ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
            byte[] input = new byte[4096];
            byte[] output = new byte[4096];

            while (true) {
                int numRead = fin.read(input);
                if (numRead != -1) {
                    inflater.setInput(input, 0, numRead);
                }

                int numDecompressed;
                while ((numDecompressed = inflater.inflate(output, 0, output.length)) != 0) {
                    bos.write(output, 0, numDecompressed);
                }

                if (inflater.finished()) {
                    break;
                } else if (inflater.needsInput()) {
                    if (numRead == -1) {
                        break;
                    }
                    continue;
                }
            }

            return ByteBuffer.wrap(bos.toByteArray(), 0, bos.size());
        } catch (Exception e) {
            FileLog.e(e);
        } finally {
            inflater.end();
        }

        return null;
    }

    public int getX() {
        return (int) bounds.left;
    }

    public int getY() {
        return (int) bounds.top;
    }

    public int getWidth() {
        return (int) bounds.width();
    }

    public int getHeight() {
        return (int) bounds.height();
    }

    public RectF getBounds() {
        return new RectF(bounds);
    }

    public int getTexture() {
        return texture;
    }
}
