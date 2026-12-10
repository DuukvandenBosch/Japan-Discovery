package com.wanderlist.place;

import java.util.Locale;
import java.util.Set;

/**
 * The fixed category taxonomy (mirrors the category table) and the mapping of
 * provider place types onto it.
 */
public final class Categories {

    public static final int ATTRACTIONS = 1;
    public static final int ACTIVITIES = 2;
    public static final int FOOD = 3;
    public static final int SHOPPING = 4;
    public static final int NATURE = 5;
    public static final int EVENTS = 6;

    private static final Set<String> FOOD_TYPES = Set.of("cafe", "bar", "bakery", "coffee_shop", "food_court",
            "meal_takeaway", "meal_delivery", "ice_cream_shop", "pub", "wine_bar", "tea_house", "dessert_shop",
            "food", "fast_food", "biergarten", "confectionery", "deli", "brewery", "izakaya");
    private static final Set<String> NATURE_TYPES = Set.of("park", "national_park", "hiking_area", "beach",
            "garden", "botanical_garden", "campground", "natural_feature", "state_park", "nature_reserve",
            "peak", "volcano", "waterfall", "lake", "forest", "wood", "island", "cave_entrance", "viewpoint");
    private static final Set<String> ACTIVITY_TYPES = Set.of("amusement_park", "aquarium", "zoo", "spa",
            "water_park", "ski_resort", "golf_course", "bowling_alley", "theme_park", "sports_centre",
            "adventure_sports_center", "marina", "public_bath", "onsen", "escape_room", "climbing", "dive_centre");
    private static final Set<String> SHOPPING_TYPES = Set.of("shopping_mall", "market", "department_store",
            "night_club", "movie_theater", "cinema", "casino", "karaoke", "amusement_center", "arcade",
            "marketplace", "mall", "nightclub", "theatre");
    private static final Set<String> EVENT_TYPES = Set.of("event_venue", "stadium", "convention_center",
            "concert_hall", "performing_arts_theater", "events_venue", "conference_centre", "arena", "festival");
    private static final Set<String> ATTRACTION_TYPES = Set.of("tourist_attraction", "museum", "art_gallery",
            "historical_landmark", "monument", "place_of_worship", "church", "hindu_temple", "mosque",
            "synagogue", "observation_deck", "landmark", "cultural_landmark", "historical_place", "castle",
            "attraction", "gallery", "artwork", "memorial", "ruins", "shrine", "temple", "archaeological_site",
            "buddhist_temple", "shinto_shrine", "palace", "tower");

    private Categories() {}

    /** Map a list of provider types (most specific first) to a category id, or null if unknown. */
    public static Integer fromTypes(Iterable<String> types) {
        for (String raw : types) {
            Integer category = fromType(raw);
            if (category != null) {
                return category;
            }
        }
        return null;
    }

    public static Integer fromType(String raw) {
        if (raw == null) {
            return null;
        }
        String type = raw.toLowerCase(Locale.ROOT);
        if (type.endsWith("_restaurant") || type.equals("restaurant") || FOOD_TYPES.contains(type)) {
            return FOOD;
        }
        if (ATTRACTION_TYPES.contains(type)) {
            return ATTRACTIONS;
        }
        if (NATURE_TYPES.contains(type)) {
            return NATURE;
        }
        if (ACTIVITY_TYPES.contains(type)) {
            return ACTIVITIES;
        }
        if (EVENT_TYPES.contains(type)) {
            return EVENTS;
        }
        if (SHOPPING_TYPES.contains(type) || type.endsWith("_store") || type.equals("store") || type.equals("shop")) {
            return SHOPPING;
        }
        return null;
    }

    /** A search phrase that finds places of a category, for providers without category filters. */
    public static String keyword(Integer categoryId) {
        if (categoryId == null) {
            return "tourist attraction";
        }
        return switch (categoryId) {
            case ATTRACTIONS -> "tourist attraction";
            case ACTIVITIES -> "things to do";
            case FOOD -> "restaurant";
            case SHOPPING -> "shopping";
            case NATURE -> "park";
            case EVENTS -> "event venue";
            default -> "tourist attraction";
        };
    }

    public static boolean isValid(Integer categoryId) {
        return categoryId != null && categoryId >= ATTRACTIONS && categoryId <= EVENTS;
    }
}
