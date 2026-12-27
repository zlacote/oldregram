package org.telegram.tgnet;

import org.telegram.messenger.BuildVars;
import org.telegram.messenger.FileLog;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedList;

public class NativeByteBuffer extends BaseSerializedData {

    protected long address;
    public ByteBuffer buffer;
    public boolean reused = true;

    private static final ThreadLocal<LinkedList<NativeByteBuffer>> addressWrappers = new ThreadLocal<>() {
        @Override
        protected LinkedList<NativeByteBuffer> initialValue() {
            return new LinkedList<>();
        }
    };

    public static NativeByteBuffer wrap(long address) {
        if (address != 0) {
            LinkedList<NativeByteBuffer> queue = addressWrappers.get();
            NativeByteBuffer result = queue.poll();
            if (result == null) {
                result = new NativeByteBuffer(0, true);
            }
            result.address = address;
            result.reused = false;
            result.buffer = native_getJavaByteBuffer(address);
            result.buffer.limit(native_limit(address));
            int position = native_position(address);
            if (position <= result.buffer.limit()) {
                result.buffer.position(position);
            }
            result.buffer.order(ByteOrder.LITTLE_ENDIAN);
            return result;
        } else {
            return null;
        }
    }

    private NativeByteBuffer(int address, boolean wrap) {

    }

    public NativeByteBuffer(int size) throws Exception {
        if (size >= 0) {
            address = native_getFreeBuffer(size);
            if (address != 0) {
                buffer = native_getJavaByteBuffer(address);
                buffer.position(0);
                buffer.limit(size);
                buffer.order(ByteOrder.LITTLE_ENDIAN);
            }
        } else {
            throw new Exception("invalid NativeByteBuffer size");
        }
    }

    public NativeByteBuffer(boolean calculate) {
        justCalc = calculate;
    }

    public int position() {
        return buffer.position();
    }

    public void position(int position) {
        buffer.position(position);
    }

    public int capacity() {
        return buffer.capacity();
    }

    public int limit() {
        return buffer.limit();
    }

    public void limit(int limit) {
        buffer.limit(limit);
    }

    public void put(ByteBuffer buff) {
        buffer.put(buff);
    }

    public void rewind() {
        if (justCalc) {
            len = 0;
        } else {
            buffer.rewind();
        }
    }

    public void compact() {
        buffer.compact();
    }

    public boolean hasRemaining() {
        return buffer.hasRemaining();
    }

    @Override
    protected void writeRawInt32(int x) throws Exception {
        buffer.putInt(x);
    }

    @Override
    protected void writeRawInt64(long x) throws Exception {
        buffer.putLong(x);
    }

    @Override
    protected void writeRawByte(int b) throws Exception {
        buffer.put((byte) b);
    }

    @Override
    protected void writeRawBytes(byte[] b, int offset, int count) throws Exception {
        buffer.put(b, offset, count);
    }

    @Override
    protected int readRawUnsignedByte() throws Exception {
        return getIntFromByte(buffer.get());
    }

    @Override
    protected int readRawInt32() throws Exception {
        return buffer.getInt();
    }

    @Override
    protected long readRawInt64() throws Exception {
        return buffer.getLong();
    }

    @Override
    protected void readArrayBytes(byte[] b) throws Exception {
        buffer.get(b);
    }

    @Override
    protected void readRawBytes(byte[] b, int offset, int count) throws Exception {
        buffer.get(b, offset, count);
    }

    @Override
    protected void restoreReadPosition(int position) {
        position(position);
    }

    @Override
    public void writeString(String s) {
        if (s == null) {
            if (BuildVars.LOGS_ENABLED) {
                FileLog.e("write string null");
                FileLog.e(new Throwable());
            }
            s = "";
        }
        super.writeString(s);
    }

    @Override
    public void writeByteBuffer(NativeByteBuffer b) {
        try {
            int l = b.limit();
            writeLengthPrefix(l);
            if (!justCalc) {
                b.rewind();
                buffer.put(b.buffer);
            } else {
                len += l;
            }
            writeArrayPadding(l);
        } catch (Exception e) {
            FileLog.e(e);
        }
    }

    public void writeBytes(NativeByteBuffer b) {
        if (justCalc) {
            len += b.limit();
        } else {
            b.rewind();
            buffer.put(b.buffer);
        }
    }

    public int getIntFromByte(byte b) {
        return b >= 0 ? b : ((int) b) + 256;
    }

    @Override
    public int length() {
        if (!justCalc) {
            return buffer.position();
        }
        return len;
    }

    @Override
    public void skip(int count) {
        if (count == 0) {
            return;
        }
        if (!justCalc) {
            buffer.position(buffer.position() + count);
        } else {
            len += count;
        }
    }

    @Override
    public int getPosition() {
        return buffer.position();
    }

    @Override
    public void readBytes(byte[] b, boolean exception) {
        readBytesWithError(b, exception, "read raw error");
    }

    public void readBytes(byte[] b, int offset, int count, boolean exception) {
        readBytesInternal(b, offset, count, exception, "read raw error");
    }

    @Override
    public String readString(boolean exception) {
        byte[] b = readLengthPrefixedBytes(exception, "read string error", true);
        return b != null ? new String(b, StandardCharsets.UTF_8) : "";
    }

    @Override
    public byte[] readByteArray(boolean exception) {
        byte[] b = readLengthPrefixedBytes(exception, "read byte array error", false);
        return b != null ? b : new byte[0];
    }

    @Override
    public NativeByteBuffer readByteBuffer(boolean exception) {
        try {
            int sl = 1;
            int l = readRawUnsignedByte();
            if (l >= 254) {
                l = readRawUnsignedByte() | (readRawUnsignedByte() << 8) | (readRawUnsignedByte() << 16);
                sl = 4;
            }
            NativeByteBuffer b = new NativeByteBuffer(l);
            int old = buffer.limit();
            buffer.limit(buffer.position() + l);
            b.buffer.put(buffer);
            buffer.limit(old);
            b.buffer.position(0);
            int i = sl;
            while ((l + i) % 4 != 0) {
                readRawUnsignedByte();
                i++;
            }
            return b;
        } catch (Exception e) {
            if (exception) {
                throw new RuntimeException("read byte array error", e);
            } else {
                if (BuildVars.LOGS_ENABLED) {
                    FileLog.e("read byte array error");
                    FileLog.e(e);
                }
            }
        }
        return null;
    }

    public void reuse() {
        if (address != 0) {
            addressWrappers.get().add(this);
            reused = true;
            native_reuse(address);
        }
    }

    @Override
    public int remaining() {
        return buffer.remaining();
    }

    @Override
    protected void finalize() throws Throwable {
        if (!reused) {
            reuse();
        }
        super.finalize();
    }

    public static native long native_getFreeBuffer(int length);
    public static native ByteBuffer native_getJavaByteBuffer(long address);
    public static native int native_limit(long address);
    public static native int native_position(long address);
    public static native void native_reuse(long address);
}
