package ru.coursepr.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.coursepr.domain.Booking;
import ru.coursepr.domain.BookingStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    @Query("""
            select b from Booking b
            join fetch b.room
            where (:roomIdPresent = false or b.room.id = :roomId)
              and (:statusPresent = false or b.status = :status)
              and (:fromPresent = false or b.endTime > :from)
              and (:toPresent = false or b.startTime < :to)
            order by b.startTime asc
            """)
    List<Booking> search(
            @Param("roomIdPresent") boolean roomIdPresent,
            @Param("roomId") Long roomId,
            @Param("statusPresent") boolean statusPresent,
            @Param("status") BookingStatus status,
            @Param("fromPresent") boolean fromPresent,
            @Param("from") LocalDateTime from,
            @Param("toPresent") boolean toPresent,
            @Param("to") LocalDateTime to
    );

    @Query("""
            select count(b) > 0 from Booking b
            where b.room.id = :roomId
              and b.status = ru.coursepr.domain.BookingStatus.CONFIRMED
              and b.startTime < :endTime
              and b.endTime > :startTime
              and (:excludePresent = false or b.id <> :excludeId)
            """)
    boolean existsOverlap(
            @Param("roomId") Long roomId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime,
            @Param("excludePresent") boolean excludePresent,
            @Param("excludeId") Long excludeId
    );

    boolean existsByRoomIdAndStatusAndEndTimeAfter(Long roomId, BookingStatus status, LocalDateTime time);

    @Query("select b from Booking b join fetch b.room where b.id = :id")
    Optional<Booking> findByIdWithRoom(@Param("id") Long id);
}
