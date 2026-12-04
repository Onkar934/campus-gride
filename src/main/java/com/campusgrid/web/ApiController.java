package com.campusgrid.web;

import com.campusgrid.model.*;
import com.campusgrid.security.AccessService;
import com.campusgrid.service.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/** JSON API used by the JavaScript front end. */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ApiController {
    private final TimetableService timetables;
    private final GeneratorService generator;
    private final FloorService floors;
    private final MasterService master;
    private final UserService users;
    private final AvailabilityService availability;
    private final AccessService access;

    // ------------------------------------------------------------------ timetable

    @GetMapping("/timetable/{view}/{id}")
    public List<EntryView> timetable(@PathVariable String view, @PathVariable Long id, @RequestParam(required = false) Long tt) {
        return timetables.view(tt, view, id);
    }

    @PreAuthorize("hasAuthority('TIMETABLE_EDIT')")
    @GetMapping("/entries/{id}/options")
    public List<TimetableService.SlotOption> options(@PathVariable Long id) {
        return timetables.options(id);
    }

    public record Move(int day, int period, Long roomId) {}

    @PreAuthorize("hasAuthority('TIMETABLE_EDIT')")
    @PostMapping("/entries/{id}/move")
    public EntryView move(@PathVariable Long id, @RequestBody Move m) {
        return timetables.move(id, m.day(), m.period(), m.roomId());
    }

    public record GenerateRequest(String name) {}

    @PreAuthorize("hasAuthority('TIMETABLE_GENERATE')")
    @PostMapping("/generate")
    public GeneratorService.Report generate(@RequestBody GenerateRequest r) {
        if (r.name() == null || r.name().isBlank() || r.name().length() > 80) throw new IllegalArgumentException("Give the draft a name (80 characters at most)");
        return generator.generate(r.name().trim(), access.user().getUsername());
    }

    @PreAuthorize("hasAuthority('TIMETABLE_PUBLISH')")
    @PostMapping("/drafts/{id}/publish")
    public void publish(@PathVariable Long id) {
        timetables.publish(id);
    }

    @PreAuthorize("hasAuthority('TIMETABLE_GENERATE')")
    @DeleteMapping("/drafts/{id}")
    public void delete(@PathVariable Long id) {
        timetables.delete(id);
    }

    // ------------------------------------------------------------------ floor plan

    @GetMapping("/floors/{id}/rooms")
    public List<FloorService.RoomView> rooms(@PathVariable Long id) {
        return floors.rooms(id);
    }

    @GetMapping("/floors/free")
    public List<FloorService.RoomView> free(@RequestParam(required = false) Long tt, @RequestParam int day, @RequestParam int period,
                                            @RequestParam(defaultValue = "0") int capacity, @RequestParam(required = false) RoomType type) {
        return floors.free(tt, day, period, capacity, type);
    }

    @GetMapping("/floors/rooms/{id}/schedule")
    public List<EntryView> roomSchedule(@PathVariable Long id, @RequestParam(required = false) Long tt) {
        return timetables.all(tt).stream().filter(e -> e.roomId().equals(id)).toList();
    }

    @PreAuthorize("hasAuthority('FLOORPLAN_EDIT')")
    @PutMapping("/floors/{id}/layout")
    public void layout(@PathVariable Long id, @RequestBody List<FloorService.Box> boxes) {
        floors.saveLayout(id, boxes);
    }

    @PreAuthorize("hasAuthority('FLOORPLAN_EDIT')")
    @PostMapping("/floors/{id}/rooms")
    public FloorService.RoomView addRoom(@PathVariable Long id, @RequestBody FloorService.NewRoom room) {
        return floors.addRoom(id, room);
    }

    @PreAuthorize("hasAuthority('FLOORPLAN_EDIT')")
    @DeleteMapping("/floors/rooms/{id}")
    public void deleteRoom(@PathVariable Long id) {
        floors.deleteRoom(id);
    }

    // ------------------------------------------------------------------ availability

    @GetMapping("/availability/{facultyId}")
    public List<AvailabilityService.Slot> availability(@PathVariable Long facultyId) {
        return availability.get(facultyId);
    }

    @PutMapping("/availability/{facultyId}")
    public void saveAvailability(@PathVariable Long facultyId, @RequestBody List<AvailabilityService.Slot> blocked) {
        availability.set(facultyId, blocked);
    }

    // ------------------------------------------------------------------ academic data

    @PreAuthorize("hasAuthority('MASTER_MANAGE')")
    @GetMapping("/master/{type}")
    public List<Map<String, Object>> list(@PathVariable String type) {
        return master.list(type);
    }

    @PreAuthorize("hasAuthority('MASTER_MANAGE')")
    @PostMapping("/master/{type}")
    public void create(@PathVariable String type, @RequestBody Map<String, Object> in) {
        master.save(type, null, in);
    }

    @PreAuthorize("hasAuthority('MASTER_MANAGE')")
    @PutMapping("/master/{type}/{id}")
    public void update(@PathVariable String type, @PathVariable Long id, @RequestBody Map<String, Object> in) {
        master.save(type, id, in);
    }

    @PreAuthorize("hasAuthority('MASTER_MANAGE')")
    @DeleteMapping("/master/{type}/{id}")
    public void remove(@PathVariable String type, @PathVariable Long id) {
        master.delete(type, id);
    }

    // ------------------------------------------------------------------ users and roles

    @PreAuthorize("hasAuthority('USER_MANAGE')")
    @GetMapping("/users")
    public List<UserService.UserView> users() {
        return users.list();
    }

    @PreAuthorize("hasAuthority('USER_MANAGE')")
    @PostMapping("/users")
    public void createUser(@RequestBody UserService.UserForm f) {
        users.save(null, f);
    }

    @PreAuthorize("hasAuthority('USER_MANAGE')")
    @PutMapping("/users/{id}")
    public void updateUser(@PathVariable Long id, @RequestBody UserService.UserForm f) {
        users.save(id, f);
    }

    @PreAuthorize("hasAuthority('ROLE_MANAGE')")
    @PutMapping("/roles/{id}")
    public void permissions(@PathVariable Long id, @RequestBody Set<Permission> permissions) {
        users.setPermissions(id, permissions);
    }

    public record PasswordChange(String current, String next) {}

    @PostMapping("/profile/password")
    public void password(@RequestBody PasswordChange p) {
        users.changeOwnPassword(p.current() == null ? "" : p.current(), p.next());
    }
}
