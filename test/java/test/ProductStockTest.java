package test;

import main.java.ProductStock;
import org.junit.jupiter.api.*;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("ProductStock JUnit 5 Tests")
class ProductStockTest {

    private ProductStock stock;

    @BeforeAll
    static void beforeAll() {
        System.out.println(">>> Starting ProductStock test suite");
    }

    @AfterAll
    static void afterAll() {
        System.out.println(">>> Finished ProductStock test suite");
    }

    @BeforeEach
    void setUp() {
        stock = new ProductStock("P-100", "WH-1-A3",
                50,
                10,
                100
        );
    }

    @AfterEach
    void tearDown() {
        stock = null;
    }


    // Constructor tests
    @Test
    @DisplayName("Constructor with valid arguments initializes fields correctly")
    @Tag("sanity")
    void constructorValidArguments() {
        assertAll(
                () -> assertEquals("P-100", stock.getProductId()),
                () -> assertEquals("WH-1-A3", stock.getLocation()),
                () -> assertEquals(50, stock.getOnHand()),
                () -> assertEquals(0, stock.getReserved()),
                () -> assertEquals(50, stock.getAvailable()),
                () -> assertEquals(10, stock.getReorderThreshold()),
                () -> assertEquals(100, stock.getMaxCapacity())
        );
    }

    @Test
    @DisplayName("Constructor rejects null productId")
    @Tag("regression")
    void constructorRejectsNullProductId() {
        assertThrows(IllegalArgumentException.class, () ->
                new ProductStock(null, "WH-1-A3", 10, 2, 50));
    }

    @Test
    @DisplayName("Constructor rejects blank location")
    void constructorRejectsBlankLocation() {
        assertThrows(IllegalArgumentException.class, () ->
                new ProductStock("P-1", "   ", 10, 2, 50));
    }

    @Test
    @DisplayName("Constructor rejects negative initialOnHand")
    void constructorRejectsNegativeOnHand() {
        assertThrows(IllegalArgumentException.class, () ->
                new ProductStock("P-1", "WH-1", -1, 0, 50));
    }

    @Test
    @DisplayName("Constructor rejects negative reorderThreshold")
    void constructorRejectsNegativeReorderThreshold() {
        assertThrows(IllegalArgumentException.class, () ->
                new ProductStock("P-1", "WH-1", 0, -1, 50));
    }

    @Test
    @DisplayName("Constructor rejects non-positive maxCapacity")
    void constructorRejectsNonPositiveMaxCapacity() {
        assertThrows(IllegalArgumentException.class, () ->
                new ProductStock("P-1", "WH-1", 0, 0, 0));
    }

    @Test
    @DisplayName("Constructor rejects initialOnHand that exceeds maxCapacity")
    void constructorRejectsInitialOnHandExceedingCapacity() {
        assertThrows(IllegalArgumentException.class, () ->
                new ProductStock("P-1", "WH-1", 101, 0, 100));
    }


    // Location change tests
    @Test
    @DisplayName("changeLocation updates location when given a valid string")
    void changeLocationValid() {
        stock.changeLocation("WH-2-B5");
        assertEquals("WH-2-B5", stock.getLocation());
    }

    @Test
    @DisplayName("changeLocation rejects null or blank locations")
    void changeLocationInvalid() {
        assertThrows(IllegalArgumentException.class,
                () -> stock.changeLocation(null));
        assertThrows(IllegalArgumentException.class,
                () -> stock.changeLocation("   "));
    }


    // addStock tests (normal, boundary, error), @ParameterizedTest and @Timeout
    @ParameterizedTest(name = "addStock({0}) within capacity updates onHand")
    @ValueSource(ints = {1, 10, 50})
    @DisplayName("addStock increases onHand within capacity")
    @Tag("sanity")
    @Timeout(1)
    void addStockWithinCapacity(int amount) {
        int before = stock.getOnHand();
        stock.addStock(amount);
        assertEquals(before + amount, stock.getOnHand());
    }

    @Test
    @DisplayName("addStock at boundary: exactly reaches maxCapacity")
    void addStockExactToMaxCapacity() {
        int amountToAdd = stock.getMaxCapacity() - stock.getOnHand();
        stock.addStock(amountToAdd);
        assertEquals(100, stock.getOnHand());
    }

    @Test
    @DisplayName("addStock rejects non-positive amount")
    void addStockRejectsNonPositive() {
        assertThrows(IllegalArgumentException.class, () -> stock.addStock(0));
        assertThrows(IllegalArgumentException.class, () -> stock.addStock(-5));
    }

    @Test
    @DisplayName("addStock rejects amount that would exceed maxCapacity")
    void addStockExceedsCapacity() {
        int amountToAdd = (stock.getMaxCapacity() - stock.getOnHand()) + 1;
        assertThrows(IllegalStateException.class, () -> stock.addStock(amountToAdd));
    }


    // reserve / releaseReservation tests
    @Test
    @DisplayName("reserve reduces available stock and increases reserved (normal case)")
    @Tag("sanity")
    void reserveNormal() {
        int beforeReserved = stock.getReserved();
        int beforeOnHand = stock.getOnHand();
        stock.reserve(20);
        assertAll(
                () -> assertEquals(beforeReserved + 20, stock.getReserved()),
                () -> assertEquals(beforeOnHand, stock.getOnHand()),
                () -> assertEquals(beforeOnHand - (beforeReserved + 20), stock.getAvailable())
        );
    }

    @Test
    @DisplayName("reserve rejects non-positive amount")
    void reserveRejectsNonPositive() {
        assertThrows(IllegalArgumentException.class, () -> stock.reserve(0));
        assertThrows(IllegalArgumentException.class, () -> stock.reserve(-3));
    }

    @Test
    @DisplayName("reserve rejects amount larger than available stock")
    void reserveMoreThanAvailable() {
        int tooMuch = stock.getAvailable() + 1;
        assertThrows(IllegalStateException.class, () -> stock.reserve(tooMuch));
    }

    @Nested
    @DisplayName("When stock has reservations")
    class WhenStockHasReservations {

        @BeforeEach
        void setUpReservation() {
            stock.reserve(20);
        }

        @Test
        @DisplayName("releaseReservation decreases reserved and keeps onHand")
        void releaseReservationNormal() {
            stock.releaseReservation(10);
            assertAll(
                    () -> assertEquals(10, stock.getReserved()),
                    () -> assertEquals(50, stock.getOnHand()),
                    () -> assertEquals(40, stock.getAvailable())
            );
        }

        @Test
        @DisplayName("releaseReservation rejects non-positive amount")
        void releaseReservationRejectsNonPositive() {
            assertThrows(IllegalArgumentException.class, () -> stock.releaseReservation(0));
            assertThrows(IllegalArgumentException.class, () -> stock.releaseReservation(-1));
        }

        @Test
        @DisplayName("releaseReservation rejects amount larger than reserved")
        void releaseReservationMoreThanReserved() {
            assertThrows(IllegalStateException.class, () -> stock.releaseReservation(21));
        }
    }


    // shipReserved tests
    @Test
    @DisplayName("shipReserved reduces both reserved and onHand for shipped amount")
    @Tag("sanity")
    void shipReservedNormal() {
        stock.reserve(30);
        stock.shipReserved(10);
        assertAll(
                () -> assertEquals(20, stock.getReserved()),
                () -> assertEquals(40, stock.getOnHand()),
                () -> assertEquals(20, stock.getAvailable())
        );
    }

    @Test
    @DisplayName("shipReserved rejects non-positive amount")
    void shipReservedRejectsNonPositive() {
        stock.reserve(10);
        assertThrows(IllegalArgumentException.class, () -> stock.shipReserved(0));
        assertThrows(IllegalArgumentException.class, () -> stock.shipReserved(-5));
    }

    @Test
    @DisplayName("shipReserved rejects amount larger than reserved")
    void shipReservedMoreThanReserved() {
        stock.reserve(10);
        assertThrows(IllegalStateException.class, () -> stock.shipReserved(11));
    }



    // removeDamaged tests
    @Test
    @DisplayName("removeDamaged removes from onHand and keeps reserved unchanged if still <= onHand")
    void removeDamagedNormal() {
        stock.reserve(10);
        stock.removeDamaged(5);
        assertAll(
                () -> assertEquals(45, stock.getOnHand()),
                () -> assertEquals(10, stock.getReserved()),
                () -> assertEquals(35, stock.getAvailable())
        );
    }

    @Test
    @DisplayName("removeDamaged adjusts reserved if it becomes greater than onHand")
    void removeDamagedAdjustsReservedIfTooHigh() {
        stock.reserve(30);
        stock.removeDamaged(40);
        assertAll(
                () -> assertEquals(10, stock.getOnHand()),
                () -> assertEquals(10, stock.getReserved()),
                () -> assertEquals(0, stock.getAvailable())
        );
    }

    @Test
    @DisplayName("removeDamaged rejects non-positive amount")
    void removeDamagedRejectsNonPositive() {
        assertThrows(IllegalArgumentException.class, () -> stock.removeDamaged(0));
        assertThrows(IllegalArgumentException.class, () -> stock.removeDamaged(-1));
    }

    @Test
    @DisplayName("removeDamaged rejects amount larger than onHand")
    void removeDamagedMoreThanOnHand() {
        assertThrows(IllegalStateException.class, () -> stock.removeDamaged(stock.getOnHand() + 1));
    }

    // isReorderNeeded tests
    @Test
    @DisplayName("isReorderNeeded returns false when available > threshold")
    void isReorderNeededFalseWhenAboveThreshold() {
        assertFalse(stock.isReorderNeeded());
    }

    @Test
    @DisplayName("isReorderNeeded returns false when available == threshold")
    void isReorderNeededFalseWhenEqualToThreshold() {
        stock.updateReorderThreshold(stock.getAvailable());
        assertFalse(stock.isReorderNeeded());
    }

    @Test
    @DisplayName("isReorderNeeded returns true when available < threshold")
    @Tag("regression")
    void isReorderNeededTrueWhenBelowThreshold() {
        stock.reserve(45);
        assertTrue(stock.isReorderNeeded());
    }


    // updateReorderThreshold tests
    @Test
    @DisplayName("updateReorderThreshold accepts 0 and values up to maxCapacity")
    void updateReorderThresholdValid() {
        stock.updateReorderThreshold(0);
        assertEquals(0, stock.getReorderThreshold());

        stock.updateReorderThreshold(stock.getMaxCapacity());
        assertEquals(stock.getMaxCapacity(), stock.getReorderThreshold());
    }

    @Test
    @DisplayName("updateReorderThreshold rejects negative values")
    void updateReorderThresholdRejectsNegative() {
        assertThrows(IllegalArgumentException.class, () -> stock.updateReorderThreshold(-1));
    }

    @Test
    @DisplayName("updateReorderThreshold rejects values over maxCapacity")
    void updateReorderThresholdRejectsOverCapacity() {
        assertThrows(IllegalArgumentException.class,
                () -> stock.updateReorderThreshold(stock.getMaxCapacity() + 1));
    }

    // updateMaxCapacity tests
    @Test
    @DisplayName("updateMaxCapacity accepts positive value >= onHand")
    void updateMaxCapacityValid() {
        stock.updateMaxCapacity(120);
        assertEquals(120, stock.getMaxCapacity());
    }

    @Test
    @DisplayName("updateMaxCapacity rejects non-positive values")
    void updateMaxCapacityRejectsNonPositive() {
        assertThrows(IllegalArgumentException.class, () -> stock.updateMaxCapacity(0));
    }

    @Test
    @DisplayName("updateMaxCapacity rejects value lower than current onHand")
    void updateMaxCapacityRejectsBelowOnHand() {
        assertThrows(IllegalStateException.class, () -> stock.updateMaxCapacity(40));
    }

    @Test
    @DisplayName("updateMaxCapacity reduces maxCapacity and clamps reorderThreshold if needed")
    void updateMaxCapacityClampsReorderThreshold() {
        stock.updateReorderThreshold(80);
        stock.updateMaxCapacity(60);
        assertAll(
                () -> assertEquals(60, stock.getMaxCapacity()),
                () -> assertEquals(60, stock.getReorderThreshold())
        );
    }

    // Disabled test (future feature)
    @Test
    @Disabled("Future feature: multi-location stock transfer not yet implemented")
    @DisplayName("transferToLocation moves stock between locations (future)")
    void futureStockTransferFeature() {
        fail("Not implemented yet");
    }
}
