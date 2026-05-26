package dev.imran.exception;

public class MealNotFoundException extends RuntimeException {
    public MealNotFoundException(String id) {
        super("No meal found with id: " + id);
    }
}