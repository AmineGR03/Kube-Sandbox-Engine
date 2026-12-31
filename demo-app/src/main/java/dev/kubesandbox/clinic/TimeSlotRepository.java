package dev.kubesandbox.clinic;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface TimeSlotRepository extends JpaRepository<TimeSlot, Long> {

    @Query("""
            select new dev.kubesandbox.clinic.SlotView(
                s.id, s.doctor, s.specialty, s.startsAt,
                case when a.reference is null then false else true end)
            from TimeSlot s left join Appointment a on a.slot = s
            where s.startsAt > :after
            order by s.startsAt, s.doctor
            """)
    List<SlotView> findUpcoming(LocalDateTime after);
}
