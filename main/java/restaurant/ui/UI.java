package restaurant.ui;

import restaurant.common.Inspection;
import restaurant.common.RestaurantSummary;
import restaurant.processor.RestaurantProcessor;

import java.util.List;
import java.util.Optional;
import java.util.Scanner;

public class UI {
    private RestaurantProcessor processor;

    public UI(RestaurantProcessor rp){
        this.processor = rp;
    }

    public void doInspectionForRestaurant(Scanner scanner){
        System.out.println("Enter a restaurant name: ");
        String name = scanner.nextLine().trim();
        //convert to uppercase for case insensitivity
        Optional<Inspection> inspection = processor.getInspectionForRestaurant(name.toUpperCase());
        //handle processor not returning anything
        if (inspection.isEmpty()) {
            System.out.println("No data found");
        } else {
            System.out.println(inspection.get());
        }
    }

    public void doRestaurantInfo(Scanner scanner){
        System.out.println("Enter a restaurant name: ");
        String name = scanner.nextLine().trim();
        //convert to uppercase for case insensitivity
        Optional<RestaurantSummary> summary = processor.getRestaurantInfo(name.toUpperCase());
        //handle processor not returning anything
        if (summary.isEmpty()) {
            System.out.println("No data found");
        } else {
            System.out.println(summary.get());
        }
    }

    public void doRestaurantsInNeighborhood(Scanner scanner){
        System.out.println("Enter a neighborhood name: ");
        String name = scanner.nextLine().trim();
        List<RestaurantSummary> list = processor.getRestaurantsInNeighborhood(name.toUpperCase());
        //handle processor not returning anything
        if (list.isEmpty()) {
            System.out.println("No data found");
        } else {
            list.forEach(r -> System.out.println(r));
        }
    }

    public void doRestaurantsInCuisine(Scanner scanner){
        System.out.println("Enter a neighborhood name: ");
        String neighborhood = scanner.nextLine().trim();
        System.out.println("Enter a cuisine type: ");
        String cuisine = scanner.nextLine().trim();
        List<RestaurantSummary> list = processor.getRestaurantsInCuisine(
                neighborhood.toUpperCase(), cuisine.toUpperCase());
        if (list.isEmpty()) {
            System.out.println("No restaurants found");
        } else {
            list.forEach(r -> System.out.println(r));
        }
    }

    public void doHighestRatedByCuisine(Scanner scanner){
        System.out.println("Enter a neighborhood name: ");
        String neighborhood = scanner.nextLine().trim();
        List<RestaurantSummary> list = processor.getHighestRatedByCuisine(neighborhood.toUpperCase());
        if (list.isEmpty()) {
            System.out.println("No restaurants found");
        } else {
            list.forEach(r -> System.out.println(r));
        }
    }

    public void showMenu(){
        System.out.println("1: Show inspection for restaurant\n2: Show restaurant info\n3: Get restaurants in neighborhood\n4: Get restaurants by cuisine in a neighborhood\n5: Get highest rated restaurant by cuisine in a neighborhood\n0: Exit");
    }

    public void start() {

        Scanner scanner = new Scanner(System.in);
        while (true){
            showMenu();
            System.out.println("Hello! Please select an option: ");
            int option;
            try {
                option = Integer.parseInt(scanner.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.println("Invalid selection");
                continue;
            }
            if (option == 1){
                doInspectionForRestaurant(scanner);
            } else if (option == 2){
                doRestaurantInfo(scanner);
            } else if (option == 3){
                doRestaurantsInNeighborhood(scanner);
            } else if (option == 4){
                doRestaurantsInCuisine(scanner);
            } else if (option == 5){
                doHighestRatedByCuisine(scanner);
            } else if (option == 0){
                break;
            } else {
                System.out.println("Invalid selection");
            }
        }

    }
}

