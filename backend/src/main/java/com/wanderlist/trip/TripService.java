package com.wanderlist.trip;

import com.wanderlist.bucketlist.BucketListRepository.ItemRow;
import com.wanderlist.bucketlist.BucketListService;
import com.wanderlist.common.ConflictException;
import com.wanderlist.common.ForbiddenException;
import com.wanderlist.common.NotFoundException;
import com.wanderlist.place.PlaceDtos.PlaceSummary;
import com.wanderlist.place.PlaceRepository;
import com.wanderlist.place.PlaceRepository.PlaceRow;
import com.wanderlist.trip.TripDtos.AddItineraryRequest;
import com.wanderlist.trip.TripDtos.ArrangeRequest.Placement;
import com.wanderlist.trip.TripDtos.BudgetSummary;
import com.wanderlist.trip.TripDtos.CategoryTotal;
import com.wanderlist.trip.TripDtos.CreateTripRequest;
import com.wanderlist.trip.TripDtos.Expense;
import com.wanderlist.trip.TripDtos.ExpenseRequest;
import com.wanderlist.trip.TripDtos.ItineraryEntry;
import com.wanderlist.trip.TripDtos.Member;
import com.wanderlist.trip.TripDtos.TripDetail;
import com.wanderlist.trip.TripDtos.TripSummary;
import com.wanderlist.trip.TripDtos.UpdateItineraryRequest;
import com.wanderlist.trip.TripDtos.UpdateTripRequest;
import com.wanderlist.trip.TripRepository.ExpenseRow;
import com.wanderlist.trip.TripRepository.TripRow;
import com.wanderlist.user.User;
import com.wanderlist.user.UserRepository;
import com.wanderlist.user.UserService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Trips, itineraries, members and budgets. Every operation requires trip membership. */
@Service
public class TripService {

    private static final List<String> EXPENSE_CATEGORIES =
            List.of("ACCOMMODATION", "TRANSPORT", "FOOD", "ACTIVITIES", "SHOPPING", "OTHER");

    private final TripRepository trips;
    private final PlaceRepository places;
    private final BucketListService bucketList;
    private final UserRepository users;

    public TripService(TripRepository trips, PlaceRepository places, BucketListService bucketList, UserRepository users) {
        this.trips = trips;
        this.places = places;
        this.bucketList = bucketList;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public List<TripSummary> list(UUID viewerId) {
        return trips.listForMember(viewerId).stream().map(TripService::summary).toList();
    }

    @Transactional(readOnly = true)
    public TripDetail detail(UUID tripId, UUID viewerId) {
        TripRow trip = member(tripId, viewerId);
        List<TripRepository.ItemRow> items = trips.items(tripId);
        Map<UUID, PlaceRow> placeById = places.findAll(items.stream().map(TripRepository.ItemRow::placeId)
                        .filter(Objects::nonNull).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(PlaceRow::id, Function.identity()));
        Map<UUID, UUID> saved = places.savedItemIds(viewerId, placeById.keySet());

        List<ItineraryEntry> itinerary = items.stream().map(i -> new ItineraryEntry(i.id(), i.title(), i.notes(),
                i.dayNumber(), i.position(), i.startTime(),
                i.placeId() == null ? null : PlaceSummary.from(placeById.get(i.placeId()), saved.get(i.placeId())),
                viewerId.equals(i.createdBy()) ? i.bucketListItemId() : null,
                i.createdByHandle())).toList();
        List<ExpenseRow> expenseRows = trips.expenses(tripId);
        List<Expense> expenses = expenseRows.stream().map(e -> new Expense(e.id(), e.description(), e.category(),
                e.estimatedAmount(), e.actualAmount(), e.spentOn(), e.createdByHandle())).toList();
        List<Member> members = trips.members(tripId).stream()
                .map(m -> new Member(m.handle(), m.displayName(), m.role())).toList();
        return new TripDetail(summary(trip), trip.notes(), members, itinerary, expenses, budget(trip, expenseRows));
    }

    @Transactional
    public TripSummary create(UUID ownerId, CreateTripRequest r) {
        checkDates(r.startDate(), r.endDate());
        UUID id = trips.insert(ownerId, r.name().trim(), Objects.requireNonNullElse(r.destination(), "").trim(),
                r.startDate(), r.endDate(), r.budget(), Objects.requireNonNullElse(r.currency(), "EUR"),
                Objects.requireNonNullElse(r.notes(), ""));
        return summary(member(id, ownerId));
    }

    @Transactional
    public TripSummary update(UUID tripId, UUID viewerId, UpdateTripRequest r) {
        TripRow t = member(tripId, viewerId);
        LocalDate start = r.startDate() == null ? t.startDate() : r.startDate();
        LocalDate end = r.endDate() == null ? t.endDate() : r.endDate();
        checkDates(start, end);
        BigDecimal budget = Boolean.TRUE.equals(r.clearBudget()) ? null : r.budget() == null ? t.budget() : r.budget();
        trips.update(tripId, r.name() == null ? t.name() : r.name().trim(),
                r.destination() == null ? t.destination() : r.destination().trim(), start, end, budget,
                r.currency() == null ? t.currency() : r.currency(), r.notes() == null ? t.notes() : r.notes());
        trips.unscheduleBeyond(tripId, dayCount(start, end));
        return summary(member(tripId, viewerId));
    }

    @Transactional
    public void delete(UUID tripId, UUID viewerId) {
        requireOwner(member(tripId, viewerId));
        trips.delete(tripId);
    }

    // ---- members ------------------------------------------------------------

    @Transactional
    public void addMember(UUID tripId, UUID viewerId, String handle) {
        requireOwner(member(tripId, viewerId));
        User user = users.findByHandle(UserService.normalizeHandle(handle))
                .orElseThrow(() -> new NotFoundException("No traveller with that handle."));
        if (trips.members(tripId).stream().anyMatch(m -> m.userId().equals(user.getId()))) {
            throw new ConflictException("@" + user.getHandle() + " is already on this trip.");
        }
        trips.addMember(tripId, user.getId(), "EDITOR");
        trips.touch(tripId);
    }

    /** Owners remove anyone but themselves; editors can only leave. */
    @Transactional
    public void removeMember(UUID tripId, UUID viewerId, String handle) {
        TripRow trip = member(tripId, viewerId);
        TripRepository.MemberRow target = trips.members(tripId).stream()
                .filter(m -> m.handle().equals(UserService.normalizeHandle(handle)))
                .findFirst()
                .orElseThrow(() -> new NotFoundException("That traveller is not on this trip."));
        if (target.role().equals("OWNER")) {
            throw new IllegalArgumentException("The trip owner can't be removed. Delete the trip instead.");
        }
        if (!trip.role().equals("OWNER") && !target.userId().equals(viewerId)) {
            throw new ForbiddenException("Only the trip owner can remove other travellers.");
        }
        trips.removeMember(tripId, target.userId());
        trips.touch(tripId);
    }

    // ---- itinerary ----------------------------------------------------------

    @Transactional
    public void addItem(UUID tripId, UUID viewerId, AddItineraryRequest r) {
        TripRow trip = member(tripId, viewerId);
        Integer day = checkDay(trip, r.dayNumber());
        UUID placeId = r.placeId();
        String title = blankToNull(r.title());
        UUID bucketItemId = null;
        if (r.bucketListItemId() != null) {
            ItemRow item = bucketList.owned(viewerId, r.bucketListItemId());
            bucketItemId = item.id();
            placeId = item.placeId();
            title = title == null ? item.title() : title;
            bucketList.advanceStatus(item, "PLANNED");
        } else if (placeId != null) {
            PlaceRow place = places.find(placeId).orElseThrow(() -> new NotFoundException("Place not found."));
            title = title == null ? place.name() : title;
        }
        if (title == null) {
            throw new IllegalArgumentException("Give the plan a title.");
        }
        trips.insertItem(tripId, placeId, bucketItemId, title.length() > 200 ? title.substring(0, 200) : title,
                Objects.requireNonNullElse(r.notes(), ""), day, time(r.startTime()), viewerId);
        trips.touch(tripId);
    }

    @Transactional
    public void updateItem(UUID tripId, UUID viewerId, UUID itemId, UpdateItineraryRequest r) {
        TripRow trip = member(tripId, viewerId);
        TripRepository.ItemRow item = trips.item(tripId, itemId)
                .orElseThrow(() -> new NotFoundException("Plan not found."));
        Integer day = r.dayNumber() == null ? item.dayNumber() : r.dayNumber() == 0 ? null : checkDay(trip, r.dayNumber());
        LocalTime start = r.startTime() == null ? item.startTime() : time(r.startTime());
        trips.updateItem(itemId, r.title() == null ? item.title() : r.title().trim(),
                r.notes() == null ? item.notes() : r.notes(), day, item.position(), start);
        trips.touch(tripId);
    }

    @Transactional
    public void deleteItem(UUID tripId, UUID viewerId, UUID itemId) {
        member(tripId, viewerId);
        trips.item(tripId, itemId).orElseThrow(() -> new NotFoundException("Plan not found."));
        trips.deleteItem(itemId);
        trips.touch(tripId);
    }

    /** Applies a complete arrangement (days and order) in one go, e.g. after a move between days. */
    @Transactional
    public void arrange(UUID tripId, UUID viewerId, List<Placement> placements) {
        TripRow trip = member(tripId, viewerId);
        Set<UUID> existing = trips.items(tripId).stream().map(TripRepository.ItemRow::id).collect(Collectors.toSet());
        Set<UUID> given = new HashSet<>();
        for (Placement p : placements) {
            if (!existing.contains(p.id()) || !given.add(p.id())) {
                throw new IllegalArgumentException("The arrangement doesn't match this trip's plans.");
            }
        }
        for (Placement p : placements) {
            trips.place(p.id(), p.dayNumber() == 0 ? null : checkDay(trip, p.dayNumber()), p.position());
        }
        trips.touch(tripId);
    }

    // ---- expenses -----------------------------------------------------------

    @Transactional
    public void addExpense(UUID tripId, UUID viewerId, ExpenseRequest r) {
        member(tripId, viewerId);
        trips.insertExpense(tripId, r.description().trim(), r.category(), r.estimatedAmount(), r.actualAmount(),
                r.spentOn(), viewerId);
        trips.touch(tripId);
    }

    @Transactional
    public void updateExpense(UUID tripId, UUID viewerId, UUID expenseId, ExpenseRequest r) {
        member(tripId, viewerId);
        if (trips.updateExpense(tripId, expenseId, r.description().trim(), r.category(), r.estimatedAmount(),
                r.actualAmount(), r.spentOn()) == 0) {
            throw new NotFoundException("Expense not found.");
        }
        trips.touch(tripId);
    }

    @Transactional
    public void deleteExpense(UUID tripId, UUID viewerId, UUID expenseId) {
        member(tripId, viewerId);
        if (trips.deleteExpense(tripId, expenseId) == 0) {
            throw new NotFoundException("Expense not found.");
        }
        trips.touch(tripId);
    }

    static BudgetSummary budget(TripRow trip, List<ExpenseRow> expenses) {
        Map<String, BigDecimal[]> totals = new LinkedHashMap<>();
        EXPENSE_CATEGORIES.forEach(c -> totals.put(c, new BigDecimal[] {BigDecimal.ZERO, BigDecimal.ZERO}));
        BigDecimal estimated = BigDecimal.ZERO;
        BigDecimal actual = BigDecimal.ZERO;
        for (ExpenseRow e : expenses) {
            BigDecimal[] t = totals.get(e.category());
            if (e.estimatedAmount() != null) {
                estimated = estimated.add(e.estimatedAmount());
                t[0] = t[0].add(e.estimatedAmount());
            }
            if (e.actualAmount() != null) {
                actual = actual.add(e.actualAmount());
                t[1] = t[1].add(e.actualAmount());
            }
        }
        List<CategoryTotal> byCategory = totals.entrySet().stream()
                .filter(en -> en.getValue()[0].signum() > 0 || en.getValue()[1].signum() > 0)
                .map(en -> new CategoryTotal(en.getKey(), en.getValue()[0], en.getValue()[1])).toList();
        BigDecimal remaining = trip.budget() == null ? null : trip.budget().subtract(actual);
        return new BudgetSummary(trip.budget(), estimated, actual, remaining, byCategory);
    }

    // ---- helpers ------------------------------------------------------------

    private TripRow member(UUID tripId, UUID viewerId) {
        return trips.findForMember(tripId, viewerId).orElseThrow(() -> new NotFoundException("Trip not found."));
    }

    private static void requireOwner(TripRow trip) {
        if (!trip.role().equals("OWNER")) {
            throw new ForbiddenException("Only the trip owner can do this.");
        }
    }

    private static void checkDates(LocalDate start, LocalDate end) {
        if (end.isBefore(start)) {
            throw new IllegalArgumentException("The trip can't end before it starts.");
        }
        if (dayCount(start, end) > TripDtos.MAX_DAYS) {
            throw new IllegalArgumentException("Trips can be at most a year long.");
        }
    }

    private static Integer checkDay(TripRow trip, Integer day) {
        if (day == null) {
            return null;
        }
        if (day < 1 || day > dayCount(trip.startDate(), trip.endDate())) {
            throw new IllegalArgumentException("That day is outside the trip.");
        }
        return day;
    }

    static int dayCount(LocalDate start, LocalDate end) {
        return (int) ChronoUnit.DAYS.between(start, end) + 1;
    }

    private static LocalTime time(String value) {
        return value == null || value.isBlank() ? null : LocalTime.parse(value);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    static TripSummary summary(TripRow t) {
        return new TripSummary(t.id(), t.name(), t.destination(), t.startDate(), t.endDate(),
                dayCount(t.startDate(), t.endDate()), t.budget(), t.currency(), t.role(), t.memberCount(),
                t.itemCount(), t.coverPlaceId() == null ? null : "/api/v1/places/" + t.coverPlaceId() + "/photo",
                t.updatedAt());
    }
}
