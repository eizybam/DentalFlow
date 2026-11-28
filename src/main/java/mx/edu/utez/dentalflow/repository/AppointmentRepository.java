package mx.edu.utez.dentalflow.repository;

import mx.edu.utez.dentalflow.model.appointment.Appointment;
import mx.edu.utez.dentalflow.model.appointment.AppointmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AppointmentRepository extends JpaRepository<Appointment, Long> {
    List<Appointment> findByDentistId(Integer dentistId);
    List<Appointment> findByPatientId(Long patientId);

    List<Appointment> findByPlanStagePlanIdAndStatus(Long planId, AppointmentStatus status);

    boolean existsByPlanStagePlanIdAndStatus(Long planId, AppointmentStatus status);

    boolean existsByPlanStageIdAndStatusIn(Long planStageId, List<AppointmentStatus> statuses);

    List<Appointment> findByDentistIdAndStatusInAndStartsAtLessThanAndEndsAtGreaterThan(
            Integer dentistId, List<AppointmentStatus> statuses, LocalDateTime endsAt, LocalDateTime startsAt);

    List<Appointment> findByStartsAtGreaterThanEqualAndStartsAtLessThanOrderByStartsAt(LocalDateTime from, LocalDateTime to);

    List<Appointment> findByDentistIdAndStartsAtGreaterThanEqualAndStartsAtLessThanOrderByStartsAt(
            Integer dentistId, LocalDateTime from, LocalDateTime to);

    List<Appointment> findByPatientIdAndStatusInOrderByStartsAt(Long patientId, List<AppointmentStatus> statuses);
}
