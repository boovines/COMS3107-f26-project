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

class GetRestaurantsInCuisineTest {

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
    void getRestaurantsInCuisine() {
        RestaurantProcessor p = processor(
                Arrays.asList(
                        rating("JOE'S PIZZA", "10027", "Pizza", "4.5", "$$"),
                        rating("THAI PLACE", "10027", "Thai", "4.0", "$"),
                        rating("DOWNTOWN PIZZA", "10001", "Pizza", "3.5", "$")),
                Arrays.asList(
                        inspection("JOE'S PIZZA", "BROADWAY", "9", "A"),
                        inspection("THAI PLACE", "AMSTERDAM", "12", "B"),
                        inspection("DOWNTOWN PIZZA", "7TH AVE", "20", "C")),
                Arrays.asList(zip("Harlem", "10027"), zip("Chelsea", "10001")));

        List<RestaurantSummary> results = p.getRestaurantsInCuisine("Harlem", "Pizza");

        assertEquals(1, results.size());
        RestaurantSummary s = results.get(0);
        assertEquals("JOE'S PIZZA", s.restaurant);
        assertEquals("BROADWAY", s.street);
        assertEquals("10027", s.zip);
        assertEquals("Pizza", s.cuisine);
        assertEquals("4.5", s.rating);
        assertEquals("$$", s.priceLevel);
        assertEquals("A", s.inspectionGrade);
        assertEquals("9", s.inspectionScore);
    }

    @Test
    void getRestaurantsInCuisine_multipleZips_includesAllOfThatCuisine() {
        RestaurantProcessor p = processor(
                Arrays.asList(
                        rating("ONE", "10027", "Pizza", "4.5", "$$"),
                        rating("TWO", "10030", "Pizza", "4.0", "$"),
                        rating("THREE", "10030", "Thai", "4.2", "$"),
                        rating("FOUR", "10001", "Pizza", "3.5", "$")),
                Arrays.asList(
                        inspection("ONE", "S1", "9", "A"),
                        inspection("TWO", "S2", "10", "A"),
                        inspection("THREE", "S3", "11", "A"),
                        inspection("FOUR", "S4", "12", "A")),
                Arrays.asList(
                        zip("Harlem", "10027"),
                        zip("Harlem", "10030"),
                        zip("Chelsea", "10001")));

        List<RestaurantSummary> results = p.getRestaurantsInCuisine("Harlem", "Pizza");

        assertEquals(2, results.size());
        assertEquals("ONE", results.get(0).restaurant);
        assertEquals("TWO", results.get(1).restaurant);
    }

    @Test
    void getRestaurantsInCuisine_sortedAlphabeticallyIgnoringCase() {
        RestaurantProcessor p = processor(
                Arrays.asList(
                        rating("zebra grill", "10027", "Pizza", "4.0", "$$"),
                        rating("Apple Cafe", "10027", "Pizza", "4.0", "$"),
                        rating("mango tree", "10027", "Pizza", "4.0", "$$")),
                Arrays.asList(
                        inspection("zebra grill", "S1", "9", "A"),
                        inspection("Apple Cafe", "S2", "9", "A"),
                        inspection("mango tree", "S3", "9", "A")),
                Collections.singletonList(zip("Harlem", "10027")));

        List<RestaurantSummary> results = p.getRestaurantsInCuisine("Harlem", "Pizza");

        assertEquals(3, results.size());
        assertEquals("Apple Cafe", results.get(0).restaurant);
        assertEquals("mango tree", results.get(1).restaurant);
        assertEquals("zebra grill", results.get(2).restaurant);
    }

    @Test
    void getRestaurantsInCuisine_ignoresCaseAndWhitespace() {
        RestaurantProcessor p = processor(
                Collections.singletonList(rating("ONE", " 10027 ", "  pIzZa ", "4.5", "$$")),
                Collections.singletonList(inspection("ONE", "S1", "9", "A")),
                Collections.singletonList(zip("Harlem", "10027 ")));

        List<RestaurantSummary> results = p.getRestaurantsInCuisine("  hArLeM ", " pizza ");

        assertEquals(1, results.size());
        assertEquals("ONE", results.get(0).restaurant);
    }

    @Test
    void getRestaurantsInCuisine_unknownNeighborhood_returnsEmptyList() {
        RestaurantProcessor p = processor(
                Collections.singletonList(rating("ONE", "10027", "Pizza", "4.5", "$$")),
                Collections.singletonList(inspection("ONE", "S1", "9", "A")),
                Collections.singletonList(zip("Harlem", "10027")));

        List<RestaurantSummary> results = p.getRestaurantsInCuisine("Atlantis", "Pizza");

        assertNotNull(results);
        assertTrue(results.isEmpty());
    }

    @Test
    void getRestaurantsInCuisine_noMatchingCuisine_returnsEmptyList() {
        RestaurantProcessor p = processor(
                Collections.singletonList(rating("ONE", "10027", "Thai", "4.5", "$$")),
                Collections.singletonList(inspection("ONE", "S1", "9", "A")),
                Collections.singletonList(zip("Harlem", "10027")));

        assertTrue(p.getRestaurantsInCuisine("Harlem", "Pizza").isEmpty());
    }

    @Test
    void getRestaurantsInCuisine_nullRatingZip_isSkipped() {
        RestaurantProcessor p = processor(
                Arrays.asList(
                        rating("NO ZIP", null, "Pizza", "4.5", "$$"),
                        rating("HAS ZIP", "10027", "Pizza", "4.0", "$")),
                Arrays.asList(
                        inspection("NO ZIP", "S1", "9", "A"),
                        inspection("HAS ZIP", "S2", "9", "A")),
                Collections.singletonList(zip("Harlem", "10027")));

        List<RestaurantSummary> results = p.getRestaurantsInCuisine("Harlem", "Pizza");

        assertEquals(1, results.size());
        assertEquals("HAS ZIP", results.get(0).restaurant);
    }

    @Test
    void getRestaurantsInCuisine_zipOutsideNeighborhood_isSkipped() {
        RestaurantProcessor p = processor(
                Arrays.asList(
                        rating("IN HOOD", "10027", "Pizza", "4.5", "$$"),
                        rating("OUT OF HOOD", "10001", "Pizza", "4.9", "$")),
                Arrays.asList(
                        inspection("IN HOOD", "S1", "9", "A"),
                        inspection("OUT OF HOOD", "S2", "9", "A")),
                Arrays.asList(zip("Harlem", "10027"), zip("Chelsea", "10001")));

        List<RestaurantSummary> results = p.getRestaurantsInCuisine("Harlem", "Pizza");

        assertEquals(1, results.size());
        assertEquals("IN HOOD", results.get(0).restaurant);
    }

    @Test
    void getRestaurantsInCuisine_missingInspection_usesNotAvailable() {
        RestaurantProcessor p = processor(
                Collections.singletonList(rating("ONE", "10027", "Pizza", "4.5", "$$")),
                Collections.emptyList(),
                Collections.singletonList(zip("Harlem", "10027")));

        List<RestaurantSummary> results = p.getRestaurantsInCuisine("Harlem", "Pizza");

        assertEquals(1, results.size());
        assertEquals("N/A", results.get(0).street);
        assertEquals("N/A", results.get(0).inspectionGrade);
        assertEquals("N/A", results.get(0).inspectionScore);
    }

    @Test
    void getRestaurantsInCuisine_nullCuisineOnRating_isSkipped() {
        RestaurantProcessor p = processor(
                Arrays.asList(
                        rating("NO CUISINE", "10027", null, "4.9", "$$"),
                        rating("HAS CUISINE", "10027", "Pizza", "4.0", "$")),
                Arrays.asList(
                        inspection("NO CUISINE", "S1", "9", "A"),
                        inspection("HAS CUISINE", "S2", "9", "A")),
                Collections.singletonList(zip("Harlem", "10027")));

        List<RestaurantSummary> results = p.getRestaurantsInCuisine("Harlem", "Pizza");

        assertEquals(1, results.size());
        assertEquals("HAS CUISINE", results.get(0).restaurant);
    }

    @Test
    void getRestaurantsInCuisine_nullOrBlank_throwsIllegalArgumentException() {
        RestaurantProcessor p = processor(
                Collections.emptyList(),
                Collections.emptyList(),
                Collections.emptyList());

        assertThrows(IllegalArgumentException.class, () -> p.getRestaurantsInCuisine(null, "Pizza"));
        assertThrows(IllegalArgumentException.class, () -> p.getRestaurantsInCuisine("", "Pizza"));
        assertThrows(IllegalArgumentException.class, () -> p.getRestaurantsInCuisine("  ", "Pizza"));
        assertThrows(IllegalArgumentException.class, () -> p.getRestaurantsInCuisine("Harlem", null));
        assertThrows(IllegalArgumentException.class, () -> p.getRestaurantsInCuisine("Harlem", ""));
        assertThrows(IllegalArgumentException.class, () -> p.getRestaurantsInCuisine("Harlem", "  "));
    }
}
