package org.telegram.tgnet;

import org.telegram.messenger.BuildVars;
import org.telegram.messenger.FileLog;

public abstract class BaseSerializedData extends AbstractSerializedData {

    protected boolean justCalc;
    protected int len;

    protected abstract void writeRawByte(int b) throws Exception;

    protected abstract void writeRawBytes(byte[] b, int offset, int count) throws Exception;

    protected abstract void writeRawInt32(int x) throws Exception;

    protected abstract void writeRawInt64(long x) throws Exception;

    protected abstract int readRawUnsignedByte() throws Exception;

    protected abstract int readRawInt32() throws Exception;

    protected abstract long readRawInt64() throws Exception;

    protected abstract void readArrayBytes(byte[] b) throws Exception;

    protected abstract void readRawBytes(byte[] b, int offset, int count) throws Exception;

    protected void restoreReadPosition(int position) {
    }

    protected final void writeBytesRaw(byte[] b, int offset, int count) throws Exception {
        if (!justCalc) {
            writeRawBytes(b, offset, count);
        } else {
            len += count;
        }
    }

    protected final void writeLengthPrefix(int count) throws Exception {
        if (!justCalc) {
            if (count <= 253) {
                writeRawByte(count);
            } else {
                writeRawByte(254);
                writeRawByte(count);
                writeRawByte(count >> 8);
                writeRawByte(count >> 16);
            }
        } else {
            len += count <= 253 ? 1 : 4;
        }
    }

    protected final void writeArrayPadding(int count) throws Exception {
        int i = count <= 253 ? 1 : 4;
        while ((count + i) % 4 != 0) {
            if (!justCalc) {
                writeRawByte(0);
            } else {
                len += 1;
            }
            i++;
        }
    }

    protected final void handleReadException(boolean exception, String errorMessage, Exception e) {
        if (exception) {
            throw new RuntimeException(errorMessage, e);
        } else {
            if (BuildVars.LOGS_ENABLED) {
                FileLog.e(errorMessage);
                FileLog.e(e);
            }
        }
    }

    protected final void readBytesWithError(byte[] b, boolean exception, String errorMessage) {
        try {
            readRawBytes(b, 0, b.length);
        } catch (Exception e) {
            handleReadException(exception, errorMessage, e);
        }
    }

    protected final void readBytesInternal(byte[] b, int offset, int count, boolean exception, String errorMessage) {
        try {
            readRawBytes(b, offset, count);
        } catch (Exception e) {
            handleReadException(exception, errorMessage, e);
        }
    }

    protected final byte[] readLengthPrefixedBytes(boolean exception, String errorMessage, boolean restorePositionOnError) {
        int startReadPosition = restorePositionOnError ? getPosition() : 0;
        try {
            int sl = 1;
            int l = readRawUnsignedByte();
            if (l >= 254) {
                l = readRawUnsignedByte() | (readRawUnsignedByte() << 8) | (readRawUnsignedByte() << 16);
                sl = 4;
            }
            byte[] b = new byte[l];
            readArrayBytes(b);
            int i = sl;
            while ((l + i) % 4 != 0) {
                readRawUnsignedByte();
                i++;
            }
            return b;
        } catch (Exception e) {
            if (exception) {
                throw new RuntimeException(errorMessage, e);
            } else {
                if (BuildVars.LOGS_ENABLED) {
                    FileLog.e(errorMessage);
                    FileLog.e(e);
                }
            }
            if (restorePositionOnError) {
                restoreReadPosition(startReadPosition);
            }
        }
        return null;
    }

    @Override
    public void writeInt32(int x) {
        try {
            if (!justCalc) {
                writeRawInt32(x);
            } else {
                len += 4;
            }
        } catch (Exception e) {
            if (BuildVars.LOGS_ENABLED) {
                FileLog.e("write int32 error");
                FileLog.e(e);
            }
        }
    }

    @Override
    public void writeInt64(long x) {
        try {
            if (!justCalc) {
                writeRawInt64(x);
            } else {
                len += 8;
            }
        } catch (Exception e) {
            if (BuildVars.LOGS_ENABLED) {
                FileLog.e("write int64 error");
                FileLog.e(e);
            }
        }
    }

    @Override
    public void writeBool(boolean value) {
        if (!justCalc) {
            if (value) {
                writeInt32(0x997275b5);
            } else {
                writeInt32(0xbc799737);
            }
        } else {
            len += 4;
        }
    }

    @Override
    public void writeBytes(byte[] b) {
        try {
            writeBytesRaw(b, 0, b.length);
        } catch (Exception e) {
            if (BuildVars.LOGS_ENABLED) {
                FileLog.e("write raw error");
                FileLog.e(e);
            }
        }
    }

    @Override
    public void writeBytes(byte[] b, int offset, int count) {
        try {
            writeBytesRaw(b, offset, count);
        } catch (Exception e) {
            if (BuildVars.LOGS_ENABLED) {
                FileLog.e("write raw error");
                FileLog.e(e);
            }
        }
    }

    @Override
    public void writeByte(int i) {
        writeByte((byte) i);
    }

    @Override
    public void writeByte(byte b) {
        try {
            if (!justCalc) {
                writeRawByte(b);
            } else {
                len += 1;
            }
        } catch (Exception e) {
            if (BuildVars.LOGS_ENABLED) {
                FileLog.e("write byte error");
                FileLog.e(e);
            }
        }
    }

    @Override
    public void writeString(String s) {
        try {
            writeByteArray(s.getBytes("UTF-8"));
        } catch (Exception e) {
            if (BuildVars.LOGS_ENABLED) {
                FileLog.e("write string error");
                FileLog.e(e);
            }
        }
    }

    @Override
    public void writeByteArray(byte[] b, int offset, int count) {
        try {
            writeLengthPrefix(count);
            writeBytesRaw(b, offset, count);
            writeArrayPadding(count);
        } catch (Exception e) {
            if (BuildVars.LOGS_ENABLED) {
                FileLog.e("write byte array error");
                FileLog.e(e);
            }
        }
    }

    @Override
    public void writeByteArray(byte[] b) {
        try {
            writeByteArray(b, 0, b.length);
        } catch (Exception e) {
            if (BuildVars.LOGS_ENABLED) {
                FileLog.e("write byte array error");
                FileLog.e(e);
            }
        }
    }

    @Override
    public void writeDouble(double d) {
        try {
            writeInt64(Double.doubleToRawLongBits(d));
        } catch (Exception e) {
            if (BuildVars.LOGS_ENABLED) {
                FileLog.e("write double error");
                FileLog.e(e);
            }
        }
    }

    @Override
    public void writeByteBuffer(NativeByteBuffer buffer) {
    }

    @Override
    public int readInt32(boolean exception) {
        try {
            return readRawInt32();
        } catch (Exception e) {
            if (exception) {
                throw new RuntimeException("read int32 error", e);
            } else {
                if (BuildVars.LOGS_ENABLED) {
                    FileLog.e("read int32 error");
                    FileLog.e(e);
                }
            }
        }
        return 0;
    }

    @Override
    public boolean readBool(boolean exception) {
        int consructor = readInt32(exception);
        if (consructor == 0x997275b5) {
            return true;
        } else if (consructor == 0xbc799737) {
            return false;
        }
        if (exception) {
            throw new RuntimeException("Not bool value!");
        } else {
            if (BuildVars.LOGS_ENABLED) {
                FileLog.e("Not bool value!");
            }
        }
        return false;
    }

    @Override
    public long readInt64(boolean exception) {
        try {
            return readRawInt64();
        } catch (Exception e) {
            if (exception) {
                throw new RuntimeException("read int64 error", e);
            } else {
                if (BuildVars.LOGS_ENABLED) {
                    FileLog.e("read int64 error");
                    FileLog.e(e);
                }
            }
        }
        return 0;
    }

    @Override
    public void readBytes(byte[] b, boolean exception) {
        readBytesWithError(b, exception, "read raw error");
    }

    @Override
    public byte[] readData(int count, boolean exception) {
        byte[] arr = new byte[count];
        readBytes(arr, exception);
        return arr;
    }

    @Override
    public double readDouble(boolean exception) {
        try {
            return Double.longBitsToDouble(readInt64(exception));
        } catch (Exception e) {
            if (exception) {
                throw new RuntimeException("read double error", e);
            } else {
                if (BuildVars.LOGS_ENABLED) {
                    FileLog.e("read double error");
                    FileLog.e(e);
                }
            }
        }
        return 0;
    }

    @Override
    public NativeByteBuffer readByteBuffer(boolean exception) {
        return null;
    }
}
