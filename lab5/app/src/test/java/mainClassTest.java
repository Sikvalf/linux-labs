import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class mainClassTest {

    private final mainClass calculator = new mainClass();

    @Test
    public void testPlus() {
        assertEquals(15, calculator.plus(5, 10));
    }

    @Test
    public void testMinus() {
        assertEquals(-5, calculator.minus(5, 10));
    }
}
