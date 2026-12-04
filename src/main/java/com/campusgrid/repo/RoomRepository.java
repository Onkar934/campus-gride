package com.campusgrid.repo;

import com.campusgrid.model.Room;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoomRepository extends JpaRepository<Room, Long> {
    @Query("select r from Room r join fetch r.floor f join fetch f.building order by r.code")
    List<Room> findAllFull();

    List<Room> findByFloor_IdOrderByCode(Long floorId);
}
