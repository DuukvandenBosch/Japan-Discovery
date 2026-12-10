package com.wanderlist.trip;

import com.wanderlist.auth.AuthenticatedUser;
import com.wanderlist.trip.TripDtos.AddItineraryRequest;
import com.wanderlist.trip.TripDtos.AddMemberRequest;
import com.wanderlist.trip.TripDtos.ArrangeRequest;
import com.wanderlist.trip.TripDtos.CreateTripRequest;
import com.wanderlist.trip.TripDtos.ExpenseRequest;
import com.wanderlist.trip.TripDtos.TripDetail;
import com.wanderlist.trip.TripDtos.TripSummary;
import com.wanderlist.trip.TripDtos.UpdateItineraryRequest;
import com.wanderlist.trip.TripDtos.UpdateTripRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Trips. Mutations return the refreshed trip so the client can render it directly. */
@RestController
@RequestMapping("/api/v1/trips")
public class TripController {

    private final TripService trips;

    public TripController(TripService trips) {
        this.trips = trips;
    }

    @GetMapping
    public List<TripSummary> list(@AuthenticationPrincipal AuthenticatedUser me) {
        return trips.list(me.id());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TripSummary create(@AuthenticationPrincipal AuthenticatedUser me, @Valid @RequestBody CreateTripRequest body) {
        return trips.create(me.id(), body);
    }

    @GetMapping("/{id}")
    public TripDetail detail(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable UUID id) {
        return trips.detail(id, me.id());
    }

    @PatchMapping("/{id}")
    public TripDetail update(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable UUID id,
                             @Valid @RequestBody UpdateTripRequest body) {
        trips.update(id, me.id(), body);
        return trips.detail(id, me.id());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable UUID id) {
        trips.delete(id, me.id());
    }

    @PostMapping("/{id}/members")
    public TripDetail addMember(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable UUID id,
                                @Valid @RequestBody AddMemberRequest body) {
        trips.addMember(id, me.id(), body.handle());
        return trips.detail(id, me.id());
    }

    @DeleteMapping("/{id}/members/{handle}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeMember(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable UUID id,
                             @PathVariable String handle) {
        trips.removeMember(id, me.id(), handle);
    }

    @PostMapping("/{id}/items")
    public TripDetail addItem(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable UUID id,
                              @Valid @RequestBody AddItineraryRequest body) {
        trips.addItem(id, me.id(), body);
        return trips.detail(id, me.id());
    }

    @PatchMapping("/{id}/items/{itemId}")
    public TripDetail updateItem(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable UUID id,
                                 @PathVariable UUID itemId, @Valid @RequestBody UpdateItineraryRequest body) {
        trips.updateItem(id, me.id(), itemId, body);
        return trips.detail(id, me.id());
    }

    @DeleteMapping("/{id}/items/{itemId}")
    public TripDetail deleteItem(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable UUID id,
                                 @PathVariable UUID itemId) {
        trips.deleteItem(id, me.id(), itemId);
        return trips.detail(id, me.id());
    }

    @PutMapping("/{id}/items/arrangement")
    public TripDetail arrange(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable UUID id,
                              @Valid @RequestBody ArrangeRequest body) {
        trips.arrange(id, me.id(), body.placements());
        return trips.detail(id, me.id());
    }

    @PostMapping("/{id}/expenses")
    public TripDetail addExpense(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable UUID id,
                                 @Valid @RequestBody ExpenseRequest body) {
        trips.addExpense(id, me.id(), body);
        return trips.detail(id, me.id());
    }

    @PutMapping("/{id}/expenses/{expenseId}")
    public TripDetail updateExpense(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable UUID id,
                                    @PathVariable UUID expenseId, @Valid @RequestBody ExpenseRequest body) {
        trips.updateExpense(id, me.id(), expenseId, body);
        return trips.detail(id, me.id());
    }

    @DeleteMapping("/{id}/expenses/{expenseId}")
    public TripDetail deleteExpense(@AuthenticationPrincipal AuthenticatedUser me, @PathVariable UUID id,
                                    @PathVariable UUID expenseId) {
        trips.deleteExpense(id, me.id(), expenseId);
        return trips.detail(id, me.id());
    }
}
