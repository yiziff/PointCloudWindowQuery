import com.example.pointcloudwindowquery.Utils.GeometryUtils;
import com.example.pointcloudwindowquery.model.BoundingBox;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class GeometryUtillsTest
{
    private BoundingBox  box1;
    private BoundingBox box2;
    @BeforeEach
    void setUp(){
        box1=new BoundingBox();
        box1.setMin(new double[]{0,0,0});
        box1.setMax(new double[]{10,10,10});
        box2=new BoundingBox();
        box2.setMin(new double[]{5,5,5});
        box2.setMax(new double[]{15,15,15});
    }
        @Test
    void testCreateBoundingBox(){
    BoundingBox childBox = GeometryUtils.createChildBoundingBox(box1,   0);
    assertArrayEquals(childBox.getMin(),new double[]{0,0,0});
    assertArrayEquals(childBox.getMax(),new double[]{5,5,5});
    childBox = GeometryUtils.createChildBoundingBox(box1,   7);
    assertArrayEquals(childBox.getMin(),new double[]{5,5,5});
    assertArrayEquals(childBox.getMax(),new double[]{10,10,10});

    }
    @Test
    void tesCalculateOverlapRatio(){
        double ratio = GeometryUtils.calculateOverlapRatio(box1, box2);
        assertEquals(0.125,ratio,0.001);
        BoundingBox box3= new  BoundingBox() ;
        box3.setMin(new double[]{5,5,5});
        box3.setMax(new double[]{10,10,10});
        ratio= GeometryUtils.calculateOverlapRatio(box1, box3);
        assertEquals(0.216,ratio,0.001);
    }
    @Test
    void testispointinboundingbox(){
        assertTrue(GeometryUtils.isPointInBoundingBox(5,5,5,box1));
        assertFalse(GeometryUtils.isPointInBoundingBox(15,15,15,box1));
        assertTrue(GeometryUtils.isPointInBoundingBox(5,5,5,box2));
        assertFalse(GeometryUtils.isPointInBoundingBox(15.2,15.2,15.2,box2));

    }
}
