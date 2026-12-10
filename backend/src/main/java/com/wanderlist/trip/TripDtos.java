package com.wanderlist.trip;

import com.wanderlist.place.PlaceDtos.PlaceSummary;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public final class TripDtos {

    private TripDtos() {}

    static final String CURRENCY = "^[A-Z]{3}$";
    static final String EXPENSE_CATEGORY = "ACCOMMODATION|TRANSPORT|FOOD|ACTIVITIES|SHOPPING|OTHER";
    static final String TIME = "^$|^([01][0-9]|2[0-3]):[0-5][0-9]$";

    public record TripSummary(
            UUID id, String name, String destination, LocalDate startDate, LocalDate endDate, int dayCount,
            BigDecimal budget, String currency, String role, int memberCount, int itemCount, String coverUrl,
            OffsetDateTime updatedAt) {
    }

    public record Member(String handle, String displayName, String role) {}

    /** {@code bucketListItemId} is only shown to the member who added the item (it points into their private list). */
    public record ItineraryEntry(
            UUID id, String title, String notes, Integer dayNumber, int position, LocalTime startTime,
            PlaceSummary place, UUID bucketListItemId, String addedBy) {
    }

    public record Expense(
            UUID id, String description, String category, BigDecimal estimatedAmount, BigDecimal actualAmount,
            LocalDate spentOn, String addedBy) {
    }

    public record CategoryTotal(String category, BigDecimal estimated, BigDecimal actual) {}

    public record BudgetSummary(
            BigDecimal budget, BigDecimal estimatedTotal, BigDecimal actualTotal, BigDecimal remaining,
            List<CategoryTotal> byCategory) {
    }

    public record TripDetail(
            TripSummary trip, String notes, List<Member> members, List<ItineraryEntry> itinerary,
            List<Expense> expenses, BudgetSummary budget) {
    }

    public record CreateTripRequest(
            @NotBlank(message = "Give the trip a name.") @Size(max = 120, message = "Name is too long.") String name,
            @Size(max = 200, message = "Destination is too long.") String destination,
            @NotNull(message = "Choose a start date.") LocalDate startDate,
            @NotNull(message = "Choose an end date.") LocalDate endDate,
            @DecimalMin(value = "0", message = "Budget can't be negative.") @DecimalMax("9999999999") BigDecimal budget,
            @Pattern(regexp = CURRENCY, message = "Use a 3-letter currency code, like EUR.") String currency,
            @Size(max = 5000, message = "Notes are too long.") String notes) {
    }

    /** Partial update; {@code clearBudget} removes the budget. */
    public record UpdateTripRequest(
            @Size(min = 1, max = 120, message = "Name must be 1 to 120 characters.") String name,
            @Size(max = 200, message = "Destination is too long.") String destination,
            LocalDate startDate,
            LocalDate endDate,
            @DecimalMin(value = "0", message = "Budget can't be negative.") @DecimalMax("9999999999") BigDecimal budget,
            Boolean clearBudget,
            @Pattern(regexp = CURRENCY, message = "Use a 3-letter currency code, like EUR.") String currency,
            @Size(max = 5000, message = "Notes are too long.") String notes) {
    }

    /** Add from the bucket list (bucketListItemId), from a place (placeId), or as free text (title). */
    public record AddItineraryRequest(
            UUID bucketListItemId,
            UUID placeId,
            @Size(max = 200, message = "Title is too long.") String title,
            @Size(max = 2000, message = "Notes are too long.") String notes,
            @Min(value = 1, message = "Days start at 1.") Integer dayNumber,
            @Pattern(regexp = TIME, message = "Use a time like 09:30.") String startTime) {
    }

    /** Partial update. {@code dayNumber} 0 moves the item to "unscheduled"; an empty startTime clears it. */
    public record UpdateItineraryRequest(
            @Size(min = 1, max = 200, message = "Title must be 1 to 200 characters.") String title,
            @Size(max = 2000, message = "Notes are too long.") String notes,
            @Min(value = 0, message = "Days start at 1.") Integer dayNumber,
            @Pattern(regexp = TIME, message = "Use a time like 09:30.") String startTime) {
    }

    /** The complete new arrangement after a move or reorder. dayNumber 0 = unscheduled. */
    public record ArrangeRequest(@NotNull @Size(max = 2000) List<@Valid @NotNull Placement> placements) {
        public record Placement(@NotNull UUID id, @NotNull @Min(0) Integer dayNumber, @NotNull @Min(0) Integer position) {}
    }

    public record AddMemberRequest(@NotBlank(message = "Enter a handle.") @Size(max = 30) String handle) {}

    public record ExpenseRequest(
            @NotBlank(message = "Describe the expense.") @Size(max = 200, message = "Description is too long.") String description,
            @NotNull(message = "Choose a category.") @Pattern(regexp = EXPENSE_CATEGORY, message = "Unknown category.") String category,
            @DecimalMin(value = "0", message = "Amounts can't be negative.") @DecimalMax("9999999999") BigDecimal estimatedAmount,
            @DecimalMin(value = "0", message = "Amounts can't be negative.") @DecimalMax("9999999999") BigDecimal actualAmount,
            LocalDate spentOn) {
    }

    /** Validated range for dates; checked in the service. */
    public static final int MAX_DAYS = 365;
}
