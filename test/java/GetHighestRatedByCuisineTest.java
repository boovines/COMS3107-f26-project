import restaurant.common.Inspection;
import restaurant.common.Rating;
import restaurant.common.RestaurantSummary;
import restaurant.common.ZipCode;
import restaurant.data.InspectionReader;
import restaurant.data.RatingReader;
import restaurant.data.ZipCodeReader;
import restaurant.processor.RestaurantProcessor;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GetHighestRatedByCuisineTest {

    private static Rating rating(String name, String zip, String cuisine,
                                 String rating, String price) {
        return new Rating(name, zip, cuisine, rating, price);
    }

    private static Inspection inspection(String name, String street, String score, String grade) {
        return new Inspection(name, "MANHATTAN", street, "10027", "some violation", "Y",
                score, grade, "2025-01-01");
    }

    private static ZipCode zip(String neighborhood, String zip) {
        return new ZipCode("Manhattan", neighborhood, zip);
    }

    /** Data-tier mocks: the readers return the lists supplied by the test. */
    private static RestaurantProcessor processor(List<Rating> ratings,
                                                 List<Inspection> inspections,
                                                 List<ZipCode> zips) {
        RatingReader ratingReader = new RatingReader("unused.csv") {
            @Override
            public List<Rating> readRatings() {
                return ratings;
            }
        };
        InspectionReader inspectionReader = new InspectionReader("unused.csv") {
            @Override
            public List<Inspection> readInspections() {
                return inspections;
            }
        };
        ZipCodeReader zipCodeReader = new ZipCodeReader("unused.csv") {
            @Override
            public List<ZipCode> readZipCodes() {
                return zips;
            }
        };
        return new RestaurantProcessor(ratingReader, inspectionReader, zipCodeReader);
    }

    @Test
    void getHighestRatedByCuisine() {
        RestaurantProcessor p = processor(
                Arrays.asList(
                        rating("LOW PIZZA", "10027", "Pizza", "3.2", "$"),
                        rating("HIGH PIZZA", "10027", "Pizza", "4.8", "$$")),
                Arrays.asList(
                        inspection("LOW PIZZA", "SIDE ST", "20", "B"),
                        inspection("HIGH PIZZA", "BROADWAY", "9", "A")),
                Collections.singletonList(zip("Harlem", "10027")));

        List<RestaurantSummary> results = p.getHighestRatedByCuisine("Harlem");

        assertEquals(1, results.size());
        RestaurantSummary s = results.get(0);
        assertEquals("HIGH PIZZA", s.restaurant);
        assertEquals("BROADWAY", s.street);
        assertEquals("10027", s.zip);
        assertEquals("Pizza", s.cuisine);
        assertEquals("4.8", s.rating);
        assertEquals("$$", s.priceLevel);
        assertEquals("A", s.inspectionGrade);
        assertEquals("9", s.inspectionScore);
    }

    @Test
    void getHighestRatedByCuisine_tie_includesEveryRestaurantWithThatRating() {
        RestaurantProcessor p = processor(
                Arrays.asList(
                        rating("beta grill", "10027", "Thai", "4.5", "$$"),
                        rating("Alpha Cafe", "10027", "Thai", "4.5", "$"),
                        rating("LOWER", "10027", "Thai", "3.0", "$")),
                Arrays.asList(
                        inspection("beta grill", "S1", "9", "A"),
                        inspection("Alpha Cafe", "S2", "9", "A"),
                        inspection("LOWER", "S3", "9", "A")),
                Collections.singletonList(zip("Harlem", "10027")));

        List<RestaurantSummary> results = p.getHighestRatedByCuisine("Harlem");

        assertEquals(2, results.size());
        assertEquals("Alpha Cafe", results.get(0).restaurant);
        assertEquals("beta grill", results.get(1).restaurant);
        assertEquals("4.5", results.get(0).rating);
        assertEquals("4.5", results.get(1).rating);
    }

    @Test
    void getHighestRatedByCuisine_oneWinnerPerCuisine_orderedByCuisineThenName() {
        RestaurantProcessor p = processor(
                Arrays.asList(
                        rating("Zeta Thai", "10027", "Thai", "4.0", "$"),
                        rating("Best Pizza", "10027", "Pizza", "4.9", "$$"),
                        rating("Other Pizza", "10027", "Pizza", "2.0", "$"),
                        rating("Bakery Spot", "10027", "Bakery", "3.5", "$")),
                Arrays.asList(
                        inspection("Zeta Thai", "S1", "9", "A"),
                        inspection("Best Pizza", "S2", "9", "A"),
                        inspection("Other Pizza", "S3", "9", "A"),
                        inspection("Bakery Spot", "S4", "9", "A")),
                Collections.singletonList(zip("Harlem", "10027")));

        List<RestaurantSummary> results = p.getHighestRatedByCuisine("Harlem");

        assertEquals(3, results.size());
        assertEquals("Bakery Spot", results.get(0).restaurant);
        assertEquals("Best Pizza", results.get(1).restaurant);
        assertEquals("Zeta Thai", results.get(2).restaurant);
    }

    @Test
    void getHighestRatedByCuisine_groupsCuisineIgnoringCaseAndWhitespace() {
        RestaurantProcessor p = processor(
                Arrays.asList(
                        rating("PLAIN", "10027", "Pizza", "4.0", "$"),
                        rating("FANCY", "10027", "  pIzZa ", "4.7", "$$")),
                Arrays.asList(
                        inspection("PLAIN", "S1", "9", "A"),
                        inspection("FANCY", "S2", "9", "A")),
                Collections.singletonList(zip("Harlem", "10027")));

        List<RestaurantSummary> results = p.getHighestRatedByCuisine("  hArLeM ");

        assertEquals(1, results.size());
        assertEquals("FANCY", results.get(0).restaurant);
        assertEquals("4.7", results.get(0).rating);
    }

    @Test
    void getHighestRatedByCuisine_multipleZips_usesEveryZipInNeighborhood() {
        RestaurantProcessor p = processor(
                Arrays.asList(
                        rating("NORTH", "10027", "Pizza", "3.0", "$"),
                        rating("SOUTH", "10030", "Pizza", "4.6", "$$"),
                        rating("ELSEWHERE", "10001", "Pizza", "5.0", "$$$")),
                Arrays.asList(
                        inspection("NORTH", "S1", "9", "A"),
                        inspection("SOUTH", "S2", "9", "A"),
                        inspection("ELSEWHERE", "S3", "9", "A")),
                Arrays.asList(
                        zip("Harlem", "10027"),
                        zip("Harlem", "10030"),
                        zip("Chelsea", "10001")));

        List<RestaurantSummary> results = p.getHighestRatedByCuisine("Harlem");

        assertEquals(1, results.size());
        assertEquals("SOUTH", results.get(0).restaurant);
    }

    @Test
    void getHighestRatedByCuisine_unknownNeighborhood_returnsEmptyList() {
        RestaurantProcessor p = processor(
                Collections.singletonList(rating("ONE", "10027", "Pizza", "4.5", "$$")),
                Collections.singletonList(inspection("ONE", "S1", "9", "A")),
                Collections.singletonList(zip("Harlem", "10027")));

        List<RestaurantSummary> results = p.getHighestRatedByCuisine("Atlantis");

        assertNotNull(results);
        assertTrue(results.isEmpty());
    }

    @Test
    void getHighestRatedByCuisine_nullZipAndOutsideZip_areSkipped() {
        RestaurantProcessor p = processor(
                Arrays.asList(
                        rating("NO ZIP", null, "Pizza", "5.0", "$$"),
                        rating("OUT OF HOOD", "10001", "Pizza", "4.9", "$$"),
                        rating("IN HOOD", "10027", "Pizza", "3.1", "$")),
                Arrays.asList(
                        inspection("NO ZIP", "S1", "9", "A"),
                        inspection("OUT OF HOOD", "S2", "9", "A"),
                        inspection("IN HOOD", "S3", "9", "A")),
                Arrays.asList(zip("Harlem", "10027"), zip("Chelsea", "10001")));

        List<RestaurantSummary> results = p.getHighestRatedByCuisine("Harlem");

        assertEquals(1, results.size());
        assertEquals("IN HOOD", results.get(0).restaurant);
        assertEquals("3.1", results.get(0).rating);
    }

    @Test
    void getHighestRatedByCuisine_nullCuisine_isItsOwnGroup() {
        RestaurantProcessor p = processor(
                Collections.singletonList(rating("MYSTERY", "10027", null, "4.2", "$")),
                Collections.singletonList(inspection("MYSTERY", "S1", "9", "A")),
                Collections.singletonList(zip("Harlem", "10027")));

        List<RestaurantSummary> results = p.getHighestRatedByCuisine("Harlem");

        assertEquals(1, results.size());
        assertEquals("MYSTERY", results.get(0).restaurant);
        assertNull(results.get(0).cuisine);
    }

    @Test
    void getHighestRatedByCuisine_nonNumericBlankAndNullRatings_loseToANumber() {
        RestaurantProcessor p = processor(
                Arrays.asList(
                        rating("BLANK", "10027", "Pizza", "  ", "$"),
                        rating("MISSING", "10027", "Pizza", null, "$"),
                        rating("WORD", "10027", "Pizza", "high", "$"),
                        rating("NUMBER", "10027", "Pizza", " 4.50 ", "$$")),
                Arrays.asList(
                        inspection("BLANK", "S1", "9", "A"),
                        inspection("MISSING", "S2", "9", "A"),
                        inspection("WORD", "S3", "9", "A"),
                        inspection("NUMBER", "S4", "9", "A")),
                Collections.singletonList(zip("Harlem", "10027")));

        List<RestaurantSummary> results = p.getHighestRatedByCuisine("Harlem");

        assertEquals(1, results.size());
        assertEquals("NUMBER", results.get(0).restaurant);
        assertEquals(" 4.50 ", results.get(0).rating);
    }

    @Test
    void getHighestRatedByCuisine_onlyUnusableRatings_includesAllOfThem() {
        RestaurantProcessor p = processor(
                Arrays.asList(
                        rating("BLANK", "10027", "Pizza", "", "$"),
                        rating("WORD", "10027", "Pizza", "n/a", "$")),
                Arrays.asList(
                        inspection("BLANK", "S1", "9", "A"),
                        inspection("WORD", "S2", "9", "A")),
                Collections.singletonList(zip("Harlem", "10027")));

        List<RestaurantSummary> results = p.getHighestRatedByCuisine("Harlem");

        assertEquals(2, results.size());
        assertEquals("BLANK", results.get(0).restaurant);
        assertEquals("WORD", results.get(1).restaurant);
    }

    @Test
    void getHighestRatedByCuisine_equalNumericRatingsWithDifferentText_tie() {
        RestaurantProcessor p = processor(
                Arrays.asList(
                        rating("BETA", "10027", "Pizza", "4.5", "$"),
                        rating("ALPHA", "10027", "Pizza", "4.50", "$")),
                Arrays.asList(
                        inspection("BETA", "S1", "9", "A"),
                        inspection("ALPHA", "S2", "9", "A")),
                Collections.singletonList(zip("Harlem", "10027")));

        List<RestaurantSummary> results = p.getHighestRatedByCuisine("Harlem");

        assertEquals(2, results.size());
        assertEquals("ALPHA", results.get(0).restaurant);
        assertEquals("BETA", results.get(1).restaurant);
    }

    @Test
    void getHighestRatedByCuisine_missingInspection_usesNotAvailable() {
        RestaurantProcessor p = processor(
                Collections.singletonList(rating("ONE", "10027", "Pizza", "4.5", "$$")),
                Collections.emptyList(),
                Collections.singletonList(zip("Harlem", "10027")));

        List<RestaurantSummary> results = p.getHighestRatedByCuisine("Harlem");

        assertEquals(1, results.size());
        assertEquals("N/A", results.get(0).street);
        assertEquals("N/A", results.get(0).inspectionGrade);
        assertEquals("N/A", results.get(0).inspectionScore);
    }

    @Test
    void getHighestRatedByCuisine_nullOrBlank_throwsIllegalArgumentException() {
        RestaurantProcessor p = processor(
                Collections.emptyList(),
                Collections.emptyList(),
                Collections.emptyList());

        assertThrows(IllegalArgumentException.class, () -> p.getHighestRatedByCuisine(null));
        assertThrows(IllegalArgumentException.class, () -> p.getHighestRatedByCuisine(""));
        assertThrows(IllegalArgumentException.class, () -> p.getHighestRatedByCuisine("  "));
    }
}
