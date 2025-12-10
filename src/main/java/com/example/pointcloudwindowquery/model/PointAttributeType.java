package com.example.pointcloudwindowquery.model;

public enum PointAttributeType {
    INT32(4, Integer.class, true),
    UINT16(2, Integer.class, false),
    UINT8(1, Integer.class, false),
    INT16(2, Short.class, true),
    DOUBLE(8, Double.class, true),
    FLOAT(4, Float.class, true);

    private final int size;
    private final Class<?> javaType;
    private final boolean signed;

    PointAttributeType(int size, Class<?> javaType, boolean signed) {
        this.size = size;
        this.javaType = javaType;
        this.signed = signed;
    }

    public int getSize() {
        return size;
    }

    public Class<?> getJavaType() {
        return javaType;
    }

    public boolean isSigned() {
        return signed;
    }

    /**
     * 根据类型名称获取枚举
     */
    public static PointAttributeType fromString(String typeName) {
        switch (typeName.toLowerCase()) {
            case "int32": return INT32;
            case "uint16": return UINT16;
            case "uint8": return UINT8;
            case "int16": return INT16;
            case "double": return DOUBLE;
            case "float": return FLOAT;
            default:
                throw new IllegalArgumentException("不支持的数据类型: " + typeName);
        }
    }

    /**
     * 将编码值转换为实际值（考虑缩放和偏移）
     */
    public double decodeValue(long encodedValue, double scale, double offset) {
        double value;

        switch (this) {
            case INT32:
                value = (int) encodedValue * scale + offset;
                break;
            case UINT16:
                value = (encodedValue & 0xFFFF) * scale + offset;
                break;
            case UINT8:
                value = (encodedValue & 0xFF) * scale + offset;
                break;
            case INT16:
                value = (short) encodedValue * scale + offset;
                break;
            case DOUBLE:
                value = Double.longBitsToDouble(encodedValue) * scale + offset;
                break;
            case FLOAT:
                value = Float.intBitsToFloat((int) encodedValue) * scale + offset;
                break;
            default:
                value = encodedValue * scale + offset;
        }

        return value;
    }
}