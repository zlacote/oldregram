/*
 * This is the source code of Telegram for Android v. 5.x.x.
 * It is licensed under GNU GPL v. 2 or later.
 * You should have received a copy of the license in this archive (see LICENSE).
 *
 * Copyright Nikolai Kudashov, 2013-2018.
 */

package org.telegram.tgnet;

import org.telegram.messenger.BuildVars;
import org.telegram.messenger.FileLog;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.nio.charset.StandardCharsets;

public class SerializedData extends BaseSerializedData {
    protected boolean isOut = true;
    private ByteArrayOutputStream outbuf;
    private DataOutputStream out;
    private ByteArrayInputStream inbuf;
    private DataInputStream in;

    public SerializedData() {
        outbuf = new ByteArrayOutputStream();
        out = new DataOutputStream(outbuf);
    }

    public SerializedData(boolean calculate) {
        if (!calculate) {
            outbuf = new ByteArrayOutputStream();
            out = new DataOutputStream(outbuf);
        }
        justCalc = calculate;
        len = 0;
    }

    public SerializedData(int size) {
        outbuf = new ByteArrayOutputStream(size);
        out = new DataOutputStream(outbuf);
    }

    public SerializedData(byte[] data) {
        isOut = false;
        inbuf = new ByteArrayInputStream(data);
        in = new DataInputStream(inbuf);
        len = 0;
    }

    public void cleanup() {
        try {
            if (inbuf != null) {
                inbuf.close();
                inbuf = null;
            }
        } catch (Exception e) {
            FileLog.e(e);
        }
        try {
            if (in != null) {
                in.close();
                in = null;
            }
        } catch (Exception e) {
            FileLog.e(e);
        }
        try {
            if (outbuf != null) {
                outbuf.close();
                outbuf = null;
            }
        } catch (Exception e) {
            FileLog.e(e);
        }
        try {
            if (out != null) {
                out.close();
                out = null;
            }
        } catch (Exception e) {
            FileLog.e(e);
        }
    }

    public SerializedData(File file) throws Exception {
        FileInputStream is = new FileInputStream(file);
        byte[] data = new byte[(int) file.length()];
        new DataInputStream(is).readFully(data);
        is.close();

        isOut = false;
        inbuf = new ByteArrayInputStream(data);
        in = new DataInputStream(inbuf);
    }

    @Override
    protected void writeRawInt32(int x) throws Exception {
        for (int i = 0; i < 4; i++) {
            out.write(x >> (i * 8));
        }
    }

    @Override
    protected void writeRawInt64(long x) throws Exception {
        for (int i = 0; i < 8; i++) {
            out.write((int) (x >> (i * 8)));
        }
    }

    @Override
    protected void writeRawByte(int b) throws Exception {
        out.write(b);
    }

    @Override
    protected void writeRawBytes(byte[] b, int offset, int count) throws Exception {
        out.write(b, offset, count);
    }

    @Override
    protected int readRawUnsignedByte() throws Exception {
        int value = in.read();
        len++;
        return value;
    }

    @Override
    protected int readRawInt32() throws Exception {
        int i = 0;
        for (int j = 0; j < 4; j++) {
            i |= (in.read() << (j * 8));
            len++;
        }
        return i;
    }

    @Override
    protected long readRawInt64() throws Exception {
        long i = 0;
        for (int j = 0; j < 8; j++) {
            i |= ((long) in.read() << (j * 8));
            len++;
        }
        return i;
    }

    @Override
    protected void readArrayBytes(byte[] b) throws Exception {
        in.read(b);
        len++;
    }

    @Override
    protected void readRawBytes(byte[] b, int offset, int count) throws Exception {
        in.read(b, offset, count);
        len += count;
    }

    @Override
    public void writeBytes(byte[] b, int offset, int count) {
        try {
            writeBytesRaw(b, offset, count);
        } catch (Exception e) {
            if (BuildVars.LOGS_ENABLED) {
                FileLog.e("write bytes error");
                FileLog.e(e);
            }
        }
    }

    public void writeFloat(float d) {
        try {
            writeInt32(Float.floatToIntBits(d));
        } catch (Exception e) {
            if (BuildVars.LOGS_ENABLED) {
                FileLog.e("write float error");
                FileLog.e(e);
            }
        }
    }

    public int length() {
        if (!justCalc) {
            return isOut ? outbuf.size() : inbuf.available();
        }
        return len;
    }

    protected void set(byte[] newData) {
        isOut = false;
        inbuf = new ByteArrayInputStream(newData);
        in = new DataInputStream(inbuf);
    }

    public byte[] toByteArray() {
        return outbuf.toByteArray();
    }

    public void skip(int count) {
        if (count == 0) {
            return;
        }
        if (!justCalc) {
            if (in != null) {
                try {
                    in.skipBytes(count);
                } catch (Exception e) {
                    FileLog.e(e);
                }
            }
        } else {
            len += count;
        }
    }

    public int getPosition() {
        return len;
    }

    public byte readByte(boolean exception) {
        try {
            byte result = in.readByte();
            len += 1;
            return result;
        } catch (Exception e) {
            if (exception) {
                throw new RuntimeException("read byte error", e);
            } else {
                if (BuildVars.LOGS_ENABLED) {
                    FileLog.e("read byte error");
                    FileLog.e(e);
                }
            }
        }
        return 0;
    }

    @Override
    public void readBytes(byte[] b, boolean exception) {
        readBytesWithError(b, exception, "read bytes error");
    }

    @Override
    public String readString(boolean exception) {
        byte[] b = readLengthPrefixedBytes(exception, "read string error", false);
        return b != null ? new String(b, StandardCharsets.UTF_8) : null;
    }

    @Override
    public byte[] readByteArray(boolean exception) {
        return readLengthPrefixedBytes(exception, "read byte array error", false);
    }

    public float readFloat(boolean exception) {
        try {
            return Float.intBitsToFloat(readInt32(exception));
        } catch (Exception e) {
            if (exception) {
                throw new RuntimeException("read float error", e);
            } else {
                if (BuildVars.LOGS_ENABLED) {
                    FileLog.e("read float error");
                    FileLog.e(e);
                }
            }
        }
        return 0;
    }

    @Override
    public int remaining() {
        try {
            return in.available();
        } catch (Exception e) {
            return Integer.MAX_VALUE;
        }
    }
}
