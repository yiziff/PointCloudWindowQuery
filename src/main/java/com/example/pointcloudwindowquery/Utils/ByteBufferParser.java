package com.example.pointcloudwindowquery.Utils;

import lombok.extern.slf4j.Slf4j;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

@Slf4j
public class ByteBufferParser {
    private final ByteBuffer buffer;

    public ByteBufferParser(byte[] data) {
        this.buffer = ByteBuffer.wrap(data);
        this.buffer.order(ByteOrder.LITTLE_ENDIAN); // Potree使用小端序
    }

    /**
     * 读取1字节无符号整数（返回0-255）
     */
    public int getUint8() {
        return buffer.get() & 0xFF;  // 关键：与0xFF进行按位与
    }

    /**
     * 读取1字节有符号整数（返回-128到127）
     */
    public byte getInt8() {
        return buffer.get();
    }

    public int getInt32() {
        return buffer.getInt();
    }

    public long getInt64() {
        return buffer.getLong();
    }

    public float getFloat() {
        return buffer.getFloat();
    }

    public float[] getFloats(int count) {
        float[] result = new float[count];
        for(int i = 0; i < count; i++) {
            result[i] = getFloat();
        }
        return result;
    }

    public byte[] getBytes(int count) {
        byte[] result = new byte[count];
        buffer.get(result);
        return result;
    }

    // 获取当前位置
    public int position() {
        return buffer.position();
    }

    public void position(int position) {
        buffer.position(position);
    }

    public int remaining() {
        return buffer.remaining();
    }

    public boolean hasRemaining() {
        return buffer.hasRemaining();
    }

    /**
     * 跳过指定数量的字节
     */
    public void skip(int bytes) {
        buffer.position(buffer.position() + bytes);
    }
}