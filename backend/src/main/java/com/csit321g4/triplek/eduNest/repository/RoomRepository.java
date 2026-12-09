package com.csit321g4.triplek.eduNest.repository;

import com.csit321g4.triplek.eduNest.entity.Room;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RoomRepository extends JpaRepository<Room, Integer> {
    List<Room> findByDorm_DormIdOrderByRoomNumberAsc(Integer dormId);
}
