import com.example.pointcloudwindowquery.Utils.AttributeDecoder;
import com.example.pointcloudwindowquery.Utils.GeometryUtils;
import com.example.pointcloudwindowquery.model.PointAttribute;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class AttributeDecoderTest {
    private PointAttribute pointAttri;
    private PointAttribute colorrAttr;
    @BeforeEach
    void setUp(){
        pointAttri=new PointAttribute();
        pointAttri.setName("point");
        pointAttri.setType("int32");
        pointAttri.setScale(new double[]{0.01,0.01,0.01});
        pointAttri.setOffset(new double[]{100,300,300});
        //准备颜色属性的测试数据
        colorrAttr=new PointAttribute();
        colorrAttr.setName("rgba");
        colorrAttr.setType("uint8");
        colorrAttr.setScale(new double []{1.0});
        colorrAttr.setOffset(new double []{0.0});

    }
    @Test
    void testDecodePosition(){
        double [] globalScale={1.0,1.0,1.0};
        double []globalOffset={0.0,0.0,0.0};
        long x= 1000;
        long y=2000;
        long z=3000;
        double [] result = AttributeDecoder.decodePosition(pointAttri,x,y,z,globalScale,globalOffset);
        assertEquals(110.0,result[0],0.01);
        assertEquals(320.0,result[1],0.01);
        assertEquals(330.0,result[2],0.01);
    }
    @Test
    void testDecoderPositionWithNullScaleAndOffset(){
        pointAttri.setScale(null);
        pointAttri.setOffset(  null);
        double[] globalScale=null;
        double[] globalOffset =null;
      long x=1000;
      long y=2000;
      long z=3000;
      double [] result = AttributeDecoder.decodePosition(pointAttri,x,y,z,globalScale,globalOffset);
     assertEquals(1000.0,result[0],0.01);
     assertEquals(2000.0,result[1],0.01);
     assertEquals(3000.0,result[2],0.01);

    }

}
