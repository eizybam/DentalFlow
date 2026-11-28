package mx.edu.utez.dentalflow.service;

import mx.edu.utez.dentalflow.controller.Dtos.AppointmentDTO;
import mx.edu.utez.dentalflow.controller.Dtos.RescheduleDTO;
import mx.edu.utez.dentalflow.exception.BadRequestException;
import mx.edu.utez.dentalflow.exception.InvalidStateException;
import mx.edu.utez.dentalflow.exception.ResourceNotFoundException;
import mx.edu.utez.dentalflow.exception.ScheduleConflictException;
import mx.edu.utez.dentalflow.model.appointment.Appointment;
import mx.edu.utez.dentalflow.model.appointment.AppointmentStatus;
import mx.edu.utez.dentalflow.model.dentist.Dentist;
import mx.edu.utez.dentalflow.model.office.Office;
import mx.edu.utez.dentalflow.model.patient.Patient;
import mx.edu.utez.dentalflow.model.planstage.PlanStage;
import mx.edu.utez.dentalflow.model.planstage.StageStatus;
import mx.edu.utez.dentalflow.model.treatment.Treatment;
import mx.edu.utez.dentalflow.model.treatmentplan.PlanStatus;
import mx.edu.utez.dentalflow.repository.AppointmentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class AppointmentService {
    // Statuses that keep the dentist busy in that time range.
    private static final List<AppointmentStatus> BUSY_STATUSES = List.of(
            AppointmentStatus.SCHEDULED,
            AppointmentStatus.IN_CARE,
            AppointmentStatus.PENDING_PAYMENT,
            AppointmentStatus.CLOSED
    );

    // Statuses of an appointment that has not been attended yet.
    private static final List<AppointmentStatus> OPEN_STATUSES = List.of(
            AppointmentStatus.SCHEDULED,
            AppointmentStatus.IN_CARE
    );

    // Statuses shown as pending for a patient.
    private static final List<AppointmentStatus> PENDING_STATUSES = List.of(
            AppointmentStatus.SCHEDULED,
            AppointmentStatus.IN_CARE,
            AppointmentStatus.PENDING_PAYMENT
    );

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private PatientService patientService;

    @Autowired
    private DentistService dentistService;

    @Autowired
    private OfficeService officeService;

    @Autowired
    private TreatmentService treatmentService;

    @Autowired
    private TreatmentPlanService treatmentPlanService;

    public List<Appointment> getAll(){
        return appointmentRepository.findAll();
    }

    public Appointment findById(Long id){
        return appointmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment with ID " + id + " does not exist."));
    }

    /**
     * Schedules the current stage of a plan or a single treatment.
     * The end time is calculated with the estimated minutes of the stage or treatment.
     */
    @Transactional
    public Appointment schedule(AppointmentDTO appointmentDTO){
        boolean hasStage = appointmentDTO.getPlanStageId() != null;
        boolean hasTreatment = appointmentDTO.getTreatmentId() != null;
        if (hasStage == hasTreatment) {
            throw new BadRequestException("Send either planStageId or treatmentId, not both.");
        }

        Patient patient = patientService.findById(appointmentDTO.getPatientId());
        Dentist dentist = dentistService.findActiveById(appointmentDTO.getDentistId());
        Office office = officeService.findActiveById(appointmentDTO.getOfficeId());

        Appointment appointment = new Appointment();
        appointment.setPatient(patient);
        appointment.setDentist(dentist);
        appointment.setOffice(office);

        short minutes;
        if (hasStage) {
            PlanStage stage = validateStage(appointmentDTO.getPlanStageId(), patient);
            appointment.setPlanStage(stage);
            minutes = stage.getEstimatedMinutes();
        } else {
            Treatment treatment = treatmentService.findActiveById(appointmentDTO.getTreatmentId());
            appointment.setTreatment(treatment);
            minutes = treatment.getEstimatedMinutes();
        }

        LocalDateTime startsAt = appointmentDTO.getStartsAt();
        LocalDateTime endsAt = startsAt.plusMinutes(minutes);
        validateTimeRange(dentist.getId(), startsAt, endsAt, null);

        appointment.setStartsAt(startsAt);
        appointment.setEndsAt(endsAt);
        appointment.setStatus(AppointmentStatus.SCHEDULED);
        return appointmentRepository.save(appointment);
    }

    @Transactional
    public Appointment reschedule(Long id, RescheduleDTO rescheduleDTO){
        Appointment appointment = findById(id);
        requireStatus(appointment, AppointmentStatus.SCHEDULED, "rescheduled");
        dentistService.findActiveById(appointment.getDentist().getId());

        long minutes = Duration.between(appointment.getStartsAt(), appointment.getEndsAt()).toMinutes();
        LocalDateTime startsAt = rescheduleDTO.getStartsAt();
        LocalDateTime endsAt = startsAt.plusMinutes(minutes);
        validateTimeRange(appointment.getDentist().getId(), startsAt, endsAt, appointment.getId());

        appointment.setStartsAt(startsAt);
        appointment.setEndsAt(endsAt);
        return appointmentRepository.save(appointment);
    }

    @Transactional
    public Appointment startCare(Long id){
        Appointment appointment = findById(id);
        requireStatus(appointment, AppointmentStatus.SCHEDULED, "started");
        appointment.setStatus(AppointmentStatus.IN_CARE);
        return appointmentRepository.save(appointment);
    }

    @Transactional
    public Appointment cancel(Long id){
        Appointment appointment = findById(id);
        requireStatus(appointment, AppointmentStatus.SCHEDULED, "cancelled");
        appointment.setStatus(AppointmentStatus.CANCELLED);
        return appointmentRepository.save(appointment);
    }

    @Transactional
    public Appointment markNoShow(Long id){
        Appointment appointment = findById(id);
        requireStatus(appointment, AppointmentStatus.SCHEDULED, "marked as no show");
        appointment.setStatus(AppointmentStatus.NO_SHOW);
        return appointmentRepository.save(appointment);
    }

    /**
     * Agenda of one day ordered by hour. If dentistId is null the agenda of all dentists is returned.
     */
    public List<Appointment> getDayAgenda(LocalDate date, Integer dentistId){
        LocalDateTime from = date.atStartOfDay();
        LocalDateTime to = date.plusDays(1).atStartOfDay();
        if (dentistId == null) {
            return appointmentRepository.findByStartsAtGreaterThanEqualAndStartsAtLessThanOrderByStartsAt(from, to);
        }
        dentistService.findById(dentistId);
        return appointmentRepository.findByDentistIdAndStartsAtGreaterThanEqualAndStartsAtLessThanOrderByStartsAt(dentistId, from, to);
    }

    /**
     * What is still pending for the patient: appointments not attended yet and the ones waiting for payment.
     */
    public List<Appointment> getPendingByPatient(Long patientId){
        patientService.findById(patientId);
        return appointmentRepository.findByPatientIdAndStatusInOrderByStartsAt(patientId, PENDING_STATUSES);
    }

    private void requireStatus(Appointment appointment, AppointmentStatus expected, String action){
        if (appointment.getStatus() != expected) {
            throw new InvalidStateException("Appointment with ID " + appointment.getId() + " can not be " + action
                    + " because its status is " + appointment.getStatus() + ".");
        }
    }

    private PlanStage validateStage(Long stageId, Patient patient){
        PlanStage stage = treatmentPlanService.findStageById(stageId);
        if (!stage.getPlan().getPatient().getId().equals(patient.getId())) {
            throw new BadRequestException("Plan stage with ID " + stageId + " does not belong to patient with ID " + patient.getId() + ".");
        }
        if (stage.getPlan().getStatus() != PlanStatus.IN_PROGRESS) {
            throw new InvalidStateException("The plan of stage with ID " + stageId + " is " + stage.getPlan().getStatus() + ".");
        }
        if (stage.getStatus() != StageStatus.CURRENT) {
            throw new InvalidStateException("Only the current stage of a plan can be scheduled. Stage with ID " + stageId + " is " + stage.getStatus() + ".");
        }
        if (appointmentRepository.existsByPlanStageIdAndStatusIn(stageId, OPEN_STATUSES)) {
            throw new InvalidStateException("Stage with ID " + stageId + " already has an appointment scheduled.");
        }
        return stage;
    }

    private void validateTimeRange(Integer dentistId, LocalDateTime startsAt, LocalDateTime endsAt, Long excludeId){
        if (!dentistService.isWithinSchedule(dentistId, startsAt, endsAt)) {
            throw new ScheduleConflictException("The appointment is outside the usual schedule of dentist with ID " + dentistId + ".");
        }
        boolean overlaps = appointmentRepository
                .findByDentistIdAndStatusInAndStartsAtLessThanAndEndsAtGreaterThan(dentistId, BUSY_STATUSES, endsAt, startsAt)
                .stream()
                .anyMatch(other -> !other.getId().equals(excludeId));
        if (overlaps) {
            throw new ScheduleConflictException("Dentist with ID " + dentistId + " already has an appointment between " + startsAt + " and " + endsAt + ".");
        }
    }
}
