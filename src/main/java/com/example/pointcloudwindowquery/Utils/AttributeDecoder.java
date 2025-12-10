package com.example.pointcloudwindowquery.Utils;

import com.example.pointcloudwindowquery.model.PointAttribute;
import com.example.pointcloudwindowquery.model.PointAttributeType;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class AttributeDecoder {

    /**
     * 解码属性值（考虑缩放和偏移）
     */
    public static double decodeAttributeValue(PointAttribute attribute, long encodedValue) {
        PointAttributeType type = PointAttributeType.fromString(attribute.getType());

        // 获取缩放和偏移（默认都为1和0）
        double scale = attribute.getScale() != null && attribute.getScale().length > 0
                ? attribute.getScale()[0] : 1.0;
        double offset = attribute.getOffset() != null && attribute.getOffset().length > 0
                ? attribute.getOffset()[0] : 0.0;

        return type.decodeValue(encodedValue, scale, offset);
    }

    /**
     * 解码位置坐标（特殊处理，因为有3个分量）
     * 如果属性本身没有提供 scale/offset，则回退到全局元数据的 scale/offset
     */
    public static double[] decodePosition(PointAttribute positionAttr,
                                          long xEncoded, long yEncoded, long zEncoded,
                                          double[] globalScale, double[] globalOffset) {
        double[] result = new double[3];

        // 位置属性应该有3个分量的缩放和偏移；Potree 通常将 global scale/offset 设在 metadata 上
        double[] scales = buildScaleComponents(positionAttr.getScale(), globalScale);
        double[] offsets = buildOffsetComponents(positionAttr.getOffset(), globalOffset);

        PointAttributeType type = PointAttributeType.fromString(positionAttr.getType());

        result[0] = type.decodeValue(xEncoded, scales[0], offsets[0]);
        result[1] = type.decodeValue(yEncoded, scales[1], offsets[1]);
        result[2] = type.decodeValue(zEncoded, scales[2], offsets[2]);

        return result;
    }

    private static double[] buildScaleComponents(double[] attributeScale,
                                                 double[] globalScale) {
        double[] result = new double[3];
        for (int i = 0; i < 3; i++) {
            double attr = (attributeScale != null && attributeScale.length == 3) ? attributeScale[i] : 1.0;
            double global = (globalScale != null && globalScale.length == 3) ? globalScale[i] : 1.0;
            result[i] = attr * global; // 两级 scale 同时生效
        }
        return result;
    }

    private static double[] buildOffsetComponents(double[] attributeOffset,
                                                  double[] globalOffset) {
        double[] result = new double[3];
        for (int i = 0; i < 3; i++) {
            double attr = (attributeOffset != null && attributeOffset.length == 3) ? attributeOffset[i] : 0.0;
            double global = (globalOffset != null && globalOffset.length == 3) ? globalOffset[i] : 0.0;
            result[i] = global + attr; // 元数据 offset + 属性 offset
        }
        return result;
    }
}